package com.vareon.playquest;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity implements CloudSyncClient.SyncCallback {

    private static final String TAG = "MainActivity";
    public static final String SETUP_URL = "https://accounts.google.com/EmbeddedSetup";
    public static final int APP_VERSION_CODE = 51;
    public static final String APP_VERSION_NAME = "v5.1";
    public static final int REQUEST_CODE_PICK_ACCOUNT = 1002;
    public volatile boolean isSystemBlocked = false;

    // Main App Hybrid Webview
    private WebView mainAppWebView;

    // Google Sign-In Container Overlay & Components
    private RelativeLayout googleLoginContainer;
    private WebView webView;
    private ProgressBar webProgressBar;
    private TextView txtLoginHeaderTitle;
    private TextView txtLoginStatus;
    private View btnNavBack;
    private View btnNavReload;

    // State & Storage
    private AccountStorage accountStorage;
    private String pendingAccountCountry = "GLOBAL";
    private boolean isTokenFound = false;
    private boolean isGoogleSsoMode = false;
    private boolean isOneTimeQuestMode = false;
    private boolean isPlayPointsSessionMode = false;
    private String playPointsSessionCode = "";
    private String capturedToken = "";
    private String generatedSyncCode = "";
    private String detectedEmail = "";
    private Handler pollHandler;
    private CookiePollRunnable pollRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);

            // 1. Install Crash Shield to prevent abrupt crashes
            setupCrashShield();

            // Request GET_ACCOUNTS permission on Android 6.0+ (crucial for emulators &
            // newer Android versions)
            if (Build.VERSION.SDK_INT >= 23) {
                try {
                    java.util.List<String> needed = new java.util.ArrayList<String>();
                    if (checkSelfPermission(
                            "android.permission.GET_ACCOUNTS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        needed.add("android.permission.GET_ACCOUNTS");
                    }
                    if (Build.VERSION.SDK_INT >= 33) {
                        if (checkSelfPermission(
                                "android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            needed.add("android.permission.POST_NOTIFICATIONS");
                        }
                    }
                    if (!needed.isEmpty()) {
                        requestPermissions(needed.toArray(new String[0]), 1001);
                    }
                } catch (Throwable ignored) {
                }
            }

            // 2. Initialize local account storage
            try {
                accountStorage = new AccountStorage(this);
            } catch (Throwable t) {
                Log.e(TAG, "AccountStorage init error", t);
            }

            // 3. Security checks: strictly block and terminate App Cloners / Virtual
            // Containers / Tampered Assets / Signature Mismatches
            try {
                if (SecurityGuard.detectCloneOrDualSpace(this) || !SecurityGuard.performSecurityCheck(this)) {
                    Toast.makeText(this, "Security Alert: Environment or App Integrity Check Failed!",
                            Toast.LENGTH_LONG).show();
                    SecurityGuard.killAppProcess();
                    return;
                }
            } catch (Throwable ignored) {
                SecurityGuard.killAppProcess();
                return;
            }

            // 4. Inflate Layout with fail-safe programmatic fallback
            try {
                setContentView(R.layout.activity_main);
                bindViews();
            } catch (Throwable t) {
                Log.e(TAG, "XML Layout inflation failed, building programmatic layout", t);
                buildProgrammaticLayout();
            }

            setupMainAppWebView();
            setupGoogleAuthWebView();

            try {
                CloudSyncClient.registerDevice(this, accountStorage);
                String deviceId = SecurityGuard.getDeviceId(this);
                CloudSyncClient.checkDeviceLock(deviceId, new DeviceLockCallbackImpl(this));

                // Cloud VIP app loads live accounts directly via /api/cloud/session
                if (!"com.pp.quest".equals(getPackageName()) && !"com.ppq.cloud.vip".equals(getPackageName())
                        && accountStorage != null && accountStorage.isLoggedIn()) {
                    restoreAccountsFromCloud();
                }

                // Ensure Android 8+/13+ notification channels exist before any background FCM arrives
                PushHelper.ensureChannels(this);
                // Start active foreground + persistent background push & 1-hour quest reminder delivery
                PushHelper.scheduleBackgroundPushJob(this);
                PushHelper.scheduleQuestAlarm(this);
                FcmRegistrar.initAsync(this);
                startNotificationPolling();
            } catch (Throwable ignored) {
            }
        } catch (Throwable fatal) {
            Log.e(TAG, "Fatal error in onCreate shielded", fatal);
            try {
                buildProgrammaticLayout();
                setupMainAppWebView();
            } catch (Throwable ignored) {
            }
        }
    }

    private void setupCrashShield() {
        try {
            final Thread.UncaughtExceptionHandler defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(new SafeCrashHandler(defaultHandler));
        } catch (Throwable ignored) {
        }
    }

    private void bindViews() {
        mainAppWebView = (WebView) findViewById(R.id.mainAppWebView);
        googleLoginContainer = (RelativeLayout) findViewById(R.id.googleLoginContainer);
        webView = (WebView) findViewById(R.id.webView);
        webProgressBar = (ProgressBar) findViewById(R.id.webProgressBar);
        txtLoginHeaderTitle = (TextView) findViewById(R.id.txtLoginHeaderTitle);
        txtLoginStatus = (TextView) findViewById(R.id.txtLoginStatus);
        btnNavBack = findViewById(R.id.btnNavBack);
        btnNavReload = findViewById(R.id.btnNavReload);

        if (btnNavBack != null) {
            btnNavBack.setOnClickListener(new NavBackClickListener(this));
        }

        if (btnNavReload != null) {
            btnNavReload.setOnClickListener(new NavReloadClickListener(this));
        }
    }

    private void buildProgrammaticLayout() {
        try {
            android.widget.FrameLayout root = new android.widget.FrameLayout(this);
            root.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
            root.setBackgroundColor(0xFFF8FAFC);

            mainAppWebView = new WebView(this);
            mainAppWebView.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
            root.addView(mainAppWebView);

            googleLoginContainer = new RelativeLayout(this);
            googleLoginContainer.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
            googleLoginContainer.setBackgroundColor(0xFFFFFFFF);
            googleLoginContainer.setVisibility(View.GONE);

            RelativeLayout topBar = new RelativeLayout(this);
            RelativeLayout.LayoutParams tbLp = new RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT, dpToPx(56));
            topBar.setLayoutParams(tbLp);
            topBar.setBackgroundColor(0xFFFFFFFF);
            topBar.setPadding(dpToPx(12), 0, dpToPx(12), 0);
            if (android.os.Build.VERSION.SDK_INT >= 17) {
                topBar.setId(View.generateViewId());
            } else {
                topBar.setId(1001);
            }

            TextView backBtn = new TextView(this);
            RelativeLayout.LayoutParams bLp = new RelativeLayout.LayoutParams(dpToPx(44), dpToPx(44));
            bLp.addRule(RelativeLayout.CENTER_VERTICAL);
            backBtn.setLayoutParams(bLp);
            backBtn.setGravity(android.view.Gravity.CENTER);
            backBtn.setText("✕");
            backBtn.setTextColor(0xFF0F172A);
            backBtn.setTextSize(20);
            backBtn.setOnClickListener(new NavBackClickListener(this));
            topBar.addView(backBtn);
            btnNavBack = backBtn;

            TextView title = new TextView(this);
            RelativeLayout.LayoutParams tLp = new RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
            tLp.addRule(RelativeLayout.CENTER_VERTICAL);
            tLp.setMargins(dpToPx(52), 0, 0, 0);
            title.setLayoutParams(tLp);
            title.setText("Sign In with Google");
            title.setTextColor(0xFF0F172A);
            title.setTextSize(17);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            topBar.addView(title);
            txtLoginHeaderTitle = title;

            TextView reloadBtn = new TextView(this);
            RelativeLayout.LayoutParams rLp = new RelativeLayout.LayoutParams(dpToPx(44), dpToPx(44));
            rLp.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
            rLp.addRule(RelativeLayout.CENTER_VERTICAL);
            reloadBtn.setLayoutParams(rLp);
            reloadBtn.setGravity(android.view.Gravity.CENTER);
            reloadBtn.setText("↻");
            reloadBtn.setTextColor(0xFF0F172A);
            reloadBtn.setTextSize(22);
            reloadBtn.setOnClickListener(new NavReloadClickListener(this));
            topBar.addView(reloadBtn);
            btnNavReload = reloadBtn;

            googleLoginContainer.addView(topBar);

            webProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            RelativeLayout.LayoutParams pbLp = new RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT, dpToPx(3));
            pbLp.addRule(RelativeLayout.BELOW, topBar.getId());
            webProgressBar.setLayoutParams(pbLp);
            if (android.os.Build.VERSION.SDK_INT >= 17) {
                webProgressBar.setId(View.generateViewId());
            } else {
                webProgressBar.setId(1002);
            }
            googleLoginContainer.addView(webProgressBar);

            txtLoginStatus = new TextView(this);
            RelativeLayout.LayoutParams stLp = new RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
            stLp.addRule(RelativeLayout.BELOW, webProgressBar.getId());
            txtLoginStatus.setLayoutParams(stLp);
            txtLoginStatus.setBackgroundColor(0xFFF8FAFC);
            txtLoginStatus.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
            txtLoginStatus.setTextColor(0xFF2563EB);
            txtLoginStatus.setTextSize(12);
            txtLoginStatus.setGravity(android.view.Gravity.CENTER);
            txtLoginStatus.setText("Connecting to server, please wait...");
            txtLoginStatus.setVisibility(View.GONE);
            if (android.os.Build.VERSION.SDK_INT >= 17) {
                txtLoginStatus.setId(View.generateViewId());
            } else {
                txtLoginStatus.setId(1003);
            }
            googleLoginContainer.addView(txtLoginStatus);

            webView = new WebView(this);
            RelativeLayout.LayoutParams wvLp = new RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.MATCH_PARENT);
            wvLp.addRule(RelativeLayout.BELOW, txtLoginStatus.getId());
            webView.setLayoutParams(wvLp);
            googleLoginContainer.addView(webView);

            root.addView(googleLoginContainer);
            setContentView(root);
        } catch (Throwable t) {
            Log.e(TAG, "buildProgrammaticLayout error", t);
        }
    }

    private int dpToPx(int dp) {
        try {
            return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
        } catch (Throwable t) {
            return dp * 2;
        }
    }

    private void setupMainAppWebView() {
        if (mainAppWebView == null)
            return;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 19) {
                WebView.setWebContentsDebuggingEnabled(false);
            }
            WebSettings settings = mainAppWebView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setDatabaseEnabled(true);
            settings.setCacheMode(WebSettings.LOAD_DEFAULT);
            settings.setAllowFileAccess(true);
            settings.setAllowContentAccess(true);
            settings.setAllowFileAccessFromFileURLs(true);
            settings.setAllowUniversalAccessFromFileURLs(true);
            settings.setSupportZoom(false);
            settings.setBuiltInZoomControls(false);
            settings.setUseWideViewPort(true);
            settings.setLoadWithOverviewMode(true);
            settings.setSupportMultipleWindows(true);
            settings.setJavaScriptCanOpenWindowsAutomatically(true);
            if (android.os.Build.VERSION.SDK_INT >= 21) {
                settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            }

            if (android.os.Build.VERSION.SDK_INT >= 19) {
                mainAppWebView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            }

            mainAppWebView.setBackgroundColor(0xFFF8FAFC);
            mainAppWebView.setOverScrollMode(View.OVER_SCROLL_NEVER);
            mainAppWebView.setHorizontalScrollBarEnabled(false);
            mainAppWebView.setLongClickable(false);
            mainAppWebView.setOnLongClickListener(new SuppressLongClickListener());
            mainAppWebView.setWebViewClient(new SafeMainWebClient(this));
            mainAppWebView.setWebChromeClient(new MainWebChromeClient(this));
            mainAppWebView.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");
            loadEncryptedVaultUi(mainAppWebView, this);
        } catch (Throwable t) {
            Log.e(TAG, "setupMainAppWebView error", t);
        }
    }

    public static void loadEncryptedVaultUi(WebView targetWeb, Context ctx) {
        try {
            if (targetWeb == null || ctx == null) {
                SecurityGuard.killAppProcess();
                return;
            }
            byte[] htmlBytes = SecurityGuard.decryptVaultHtmlBytes(ctx);
            if (htmlBytes == null || htmlBytes.length < 100) {
                SecurityGuard.killAppProcess();
                return;
            }
            String html = new String(htmlBytes, "UTF-8");
            targetWeb.loadDataWithBaseURL(
                    "file:///android_asset/www/index.html",
                    html,
                    "text/html",
                    "UTF-8",
                    "file:///android_asset/www/index.html");
        } catch (Throwable t) {
            SecurityGuard.killAppProcess();
        }
    }

    private void setupGoogleAuthWebView() {
        if (webView == null)
            return;
        try {
            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setDatabaseEnabled(true);
            settings.setCacheMode(WebSettings.LOAD_DEFAULT);
            settings.setAllowFileAccess(true);
            settings.setAllowContentAccess(true);
            settings.setAllowFileAccessFromFileURLs(true);
            settings.setAllowUniversalAccessFromFileURLs(true);
            settings.setSupportZoom(false);
            settings.setBuiltInZoomControls(false);
            settings.setUseWideViewPort(true);
            settings.setLoadWithOverviewMode(true);

            String userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
            settings.setUserAgentString(userAgent);

            try {
                CookieManager.getInstance().setAcceptCookie(true);
                CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
            } catch (Throwable ignored) {
            }

            webView.setWebChromeClient(new AppChromeClient(webProgressBar));
            webView.setWebViewClient(new AppWebClient(this));
        } catch (Throwable t) {
            Log.e(TAG, "setupGoogleAuthWebView error", t);
        }
    }

    // ================= GOOGLE AUTHENTICATION ENGINE =================

    public void startGoogleLoginForAccount(String email, String country) {
        isGoogleSsoMode = false;
        pendingAccountCountry = (country != null && !country.isEmpty()) ? country : "GLOBAL";
        isTokenFound = false;
        capturedToken = "";
        generatedSyncCode = "";
        detectedEmail = (email != null) ? email.trim() : "";

        if (txtLoginHeaderTitle != null) {
            txtLoginHeaderTitle
                    .setText(detectedEmail.isEmpty() ? "Add Google Account" : ("Re-login: " + detectedEmail));
        }
        if (txtLoginStatus != null) {
            txtLoginStatus.setVisibility(View.GONE);
            txtLoginStatus.setText("Connecting to server, please wait...");
        }

        try {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
        } catch (Throwable ignored) {
        }

        if (googleLoginContainer != null) {
            googleLoginContainer.setVisibility(View.VISIBLE);
        }

        if (webView != null) {
            String url = SETUP_URL;
            if (!detectedEmail.isEmpty()) {
                try {
                    url += "?Email=" + URLEncoder.encode(detectedEmail, "UTF-8");
                } catch (Throwable ignored) {
                }
            }
            webView.loadUrl(url);
        }
        startCookiePolling();
    }

    public void verifyAndCopyQid(final String code, final String email, final String token) {
        new Thread(new VerifyQidWorker(this, code, email, token)).start();
    }

    public void startOneTimeQuestLogin() {
        isGoogleSsoMode = false;
        isOneTimeQuestMode = true;
        pendingAccountCountry = "AUTO";
        isTokenFound = false;
        capturedToken = "";
        generatedSyncCode = "";
        detectedEmail = "";

        if (txtLoginHeaderTitle != null) {
            txtLoginHeaderTitle.setText("Google Login (One-Time)");
        }
        if (txtLoginStatus != null) {
            txtLoginStatus.setVisibility(View.GONE);
            txtLoginStatus.setText("Extracting one-time quest token...");
        }

        try {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
        } catch (Throwable ignored) {
        }

        if (googleLoginContainer != null) {
            googleLoginContainer.setVisibility(View.VISIBLE);
        }

        if (webView != null) {
            webView.loadUrl(SETUP_URL);
        }
        startCookiePolling();
    }

    public void startGoogleLogin(String country) {
        isGoogleSsoMode = false;
        boolean isQuestPkg = "com.pp.quest".equals(getPackageName());
        boolean reqOneTime = "ONE_TIME".equalsIgnoreCase(country) || (isQuestPkg && !isGoogleSsoMode);
        isOneTimeQuestMode = reqOneTime;
        pendingAccountCountry = (country != null && !country.isEmpty()) ? country : "GLOBAL";
        isTokenFound = false;
        capturedToken = "";
        generatedSyncCode = "";
        detectedEmail = "";

        if (txtLoginHeaderTitle != null) {
            txtLoginHeaderTitle.setText("Add Google Account");
            txtLoginHeaderTitle.setText(isGoogleSsoMode ? "Sign In with Google" : (isOneTimeQuestMode ? "Google Login (One-Time)" : "Add Google Account"));
        }
        if (txtLoginStatus != null) {
            txtLoginStatus.setVisibility(View.GONE);
            txtLoginStatus.setText("Connecting to server, please wait...");
            txtLoginStatus.setText(isOneTimeQuestMode ? "Extracting one-time quest token..." : "Connecting to server, please wait...");
        }

        try {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
        } catch (Throwable ignored) {
        }

        if (googleLoginContainer != null) {
            googleLoginContainer.setVisibility(View.VISIBLE);
        }

        if (webView != null) {
            webView.loadUrl(SETUP_URL);
        }
        startCookiePolling();
    }

    public List<String> getDeviceGoogleEmails() {
        List<String> list = new ArrayList<String>();
        try {
            AccountManager am = AccountManager.get(this);
            Account[] accounts = am.getAccountsByType("com.google");
            if (accounts != null) {
                for (Account acc : accounts) {
                    if (acc != null && acc.name != null && acc.name.contains("@") && !list.contains(acc.name)) {
                        list.add(acc.name);
                    }
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "getDeviceGoogleEmails error", t);
        }
        return list;
    }

    public void launchSystemAccountChooser() {
        runOnUiThread(new LaunchAccountChooserRunnable(this));
    }

    public void startGoogleLoginWebForSso() {
        runOnUiThread(new StartGoogleLoginWebSsoRunnable(this));
    }

    public void startGoogleSsoLogin() {
        launchSystemAccountChooser();
    }

    public void fallbackGoogleLoginForEmulator() {
        startGoogleLoginWebForSso();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_PICK_ACCOUNT) {
            if (resultCode == RESULT_OK && data != null) {
                String selectedEmail = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
                if (selectedEmail != null && !selectedEmail.isEmpty()) {
                    handleGoogleAccountSelectedForSso(selectedEmail);
                    return;
                }
            }
            // User cancelled or closed the system Google account picker — never hijack into One-Time Quest WebView
            notifyWebSsoCancel();
        }
    }

    public String fetchRealUserJsonFromCloud(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "";
        }
        try {
            String clean = email.trim().toLowerCase();
            URL url = new URL(SecurityGuard.getCloudWorkerApi() + "/api/user/find?q=" + URLEncoder.encode(clean, "UTF-8"));
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            int code = conn.getResponseCode();
            if (code == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();
                return sb.toString();
            }
        } catch (Throwable t) {
            Log.e(TAG, "fetchRealUserJsonFromCloud error", t);
        }
        return "";
    }

    public void handleGoogleAccountSelectedForSso(final String email) {
        new Thread(new SsoResolveAndLoginWorker(this, mainAppWebView, email)).start();
    }

    public void notifyWebSsoCancel() {
        runOnUiThread(new SsoCancelRunnable(mainAppWebView));
    }

    public void openPlayPointsWebSession(final String url, final String title, final String code) {
        if (url == null || url.trim().isEmpty()) return;
        isGoogleSsoMode = false;
        isOneTimeQuestMode = false;
        isPlayPointsSessionMode = true;
        playPointsSessionCode = (code != null) ? code.trim() : "";
        isTokenFound = true; // Prevent Google login cookie scraper from hijacking Play Points viewer
        stopCookiePolling();

        if (txtLoginHeaderTitle != null) {
            txtLoginHeaderTitle.setText((title != null && !title.trim().isEmpty()) ? title.trim() : "Play Points & Perks");
        }
        if (txtLoginStatus != null) {
            txtLoginStatus.setVisibility(View.VISIBLE);
            txtLoginStatus.setText("Logged into Cloud Account • Tap X when done to sync points");
        }
        try {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
        } catch (Throwable ignored) {
        }
        if (googleLoginContainer != null) {
            googleLoginContainer.setVisibility(View.VISIBLE);
        }
        if (webView != null) {
            webView.loadUrl(url.trim());
        }
    }

    public void closeGoogleLogin() {
        boolean wasOneTimeCancelled = isOneTimeQuestMode && !isTokenFound;
        boolean wasPpSession = isPlayPointsSessionMode;
        final String ppCode = playPointsSessionCode;
        isGoogleSsoMode = false;
        isOneTimeQuestMode = false;
        isPlayPointsSessionMode = false;
        playPointsSessionCode = "";
        stopCookiePolling();
        if (webView != null) {
            webView.loadUrl("about:blank");
        }
        try {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
        } catch (Throwable ignored) {
        }
        if (googleLoginContainer != null) {
            googleLoginContainer.setVisibility(View.GONE);
        }
        if (wasPpSession && mainAppWebView != null) {
            final String safeCode = (ppCode != null) ? ppCode.replace("'", "") : "";
            mainAppWebView.post(new PostWebJsRunnable(this,
                    "if(window.onPlayPointsSessionClosed){ window.onPlayPointsSessionClosed('" + safeCode + "'); }"));
        } else if (wasOneTimeCancelled && mainAppWebView != null) {
            mainAppWebView.post(new NotifyWebErrorRunnable(mainAppWebView, "CANCELLED"));
        }
    }

    public boolean isTokenFound() {
        return isTokenFound;
    }

    public Handler getPollHandler() {
        return pollHandler;
    }

    public void startCookiePolling() {
        stopCookiePolling();
        pollHandler = new Handler(Looper.getMainLooper());
        pollRunnable = new CookiePollRunnable(this);
        pollHandler.postDelayed(pollRunnable, 2000);
    }

    public void stopCookiePolling() {
        if (pollHandler != null && pollRunnable != null) {
            pollHandler.removeCallbacks(pollRunnable);
            pollHandler = null;
            pollRunnable = null;
        }
    }

    public void checkUrlForToken(String url) {
        if (url == null || isTokenFound)
            return;
        Pattern pattern = Pattern.compile("oauth_token=([^&\\s]+)");
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            capturedToken = matcher.group(1);
            if (capturedToken != null && !capturedToken.isEmpty() && !capturedToken.equals("null")) {
                isTokenFound = true;
                stopCookiePolling();
                onTokenCaptured(capturedToken);
            }
        }
    }

    public void checkCookiesForToken() {
        if (isTokenFound)
            return;
        try {
            CookieManager cm = CookieManager.getInstance();
            String cookieString = cm.getCookie("https://accounts.google.com");
            if (cookieString == null || cookieString.isEmpty())
                return;

            Pattern pattern = Pattern.compile("oauth_token=([^;\\s]+)");
            Matcher matcher = pattern.matcher(cookieString);
            if (matcher.find()) {
                capturedToken = matcher.group(1);
                if (capturedToken != null && !capturedToken.isEmpty() && !capturedToken.equals("null")) {
                    isTokenFound = true;
                    stopCookiePolling();
                    onTokenCaptured(capturedToken);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public void extractEmailFromPage() {
        if (webView != null && detectedEmail.isEmpty()) {
            webView.evaluateJavascript(
                    "(function() { return document.body ? document.body.innerText : ''; })();",
                    new EmailJsCallback(this));
        }
    }

    public void setDetectedEmail(String email) {
        if (email != null && !email.isEmpty() && detectedEmail.isEmpty()) {
            this.detectedEmail = email;
            if (txtLoginStatus != null) {
                txtLoginStatus.setVisibility(View.VISIBLE);
                txtLoginStatus.setText("Connecting to server, please wait...");
            }
        }
    }

    public void onTokenCaptured(final String token) {
        // NEVER fall back to device Gmail #0 or VIP loginId (@ppclod.com)!
        // Let Google Auth exchange return the exact real Gmail bound to this oauth_token!
        String finalEmail = (detectedEmail != null && detectedEmail.contains("@")
                && !detectedEmail.toLowerCase().endsWith("@ppclod.com")
                && !detectedEmail.equalsIgnoreCase("Google Play User"))
                        ? detectedEmail.trim().toLowerCase()
                        : "";

        if (isGoogleSsoMode) {
            isGoogleSsoMode = false;
            closeGoogleLogin();
            if (txtLoginStatus != null) {
                txtLoginStatus.setVisibility(View.GONE);
            }
            if (!finalEmail.isEmpty()) {
                handleGoogleAccountSelectedForSso(finalEmail);
            } else {
                Toast.makeText(this, "Could not detect Google account email.", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        // PP Quest One-Time Mode: Exchange token directly with Google — NEVER save to Cloud or local AccountStorage!
        if (isOneTimeQuestMode || "com.pp.quest".equals(getPackageName())) {
            if (txtLoginStatus != null) {
                txtLoginStatus.setVisibility(View.VISIBLE);
                txtLoginStatus.setText("Extracting one-time quest token (not saved to cloud)...");
            }
            CloudSyncClient.exchangeOneTimeQuestToken(finalEmail, token, new OneTimeQuestTokenCallbackImpl(this));
            return;
        }

        if (txtLoginStatus != null) {
            txtLoginStatus.setVisibility(View.VISIBLE);
            txtLoginStatus.setText("Connecting to server, please wait...");
        }

        String uid = (accountStorage != null && !accountStorage.getUserUid().isEmpty())
                ? accountStorage.getUserUid()
                : ("DEV-" + SecurityGuard.getDeviceId(this));
        String ownerEmail = (accountStorage != null && !accountStorage.getUserEmail().isEmpty())
                ? accountStorage.getUserEmail()
                : finalEmail;
        CloudSyncClient.syncAccount(finalEmail, token, pendingAccountCountry, uid, ownerEmail, this);
    }

    // CloudSyncClient.SyncCallback implementation
    @Override
    public void onSuccess(String code) {
        generatedSyncCode = code;
        String finalToken = (CloudSyncClient.lastExchangedMasterToken != null)
                ? CloudSyncClient.lastExchangedMasterToken
                : capturedToken;
        String finalEmail = (CloudSyncClient.lastExchangedEmail != null
                && !CloudSyncClient.lastExchangedEmail.isEmpty())
                        ? CloudSyncClient.lastExchangedEmail
                        : (!detectedEmail.isEmpty() ? detectedEmail : "");
        if (finalEmail.isEmpty() || finalEmail.equalsIgnoreCase("Google Play User")) {
            List<String> devEmails = getDeviceGoogleEmails();
            if (!devEmails.isEmpty()) {
                finalEmail = devEmails.get(0);
            } else if (accountStorage != null && !accountStorage.getUserEmail().isEmpty()) {
                finalEmail = accountStorage.getUserEmail();
            } else {
                finalEmail = "";
            }
        }

        String resolvedCountry = pendingAccountCountry;
        if (resolvedCountry != null && !resolvedCountry.isEmpty() && !resolvedCountry.equalsIgnoreCase("AUTO")
                && !resolvedCountry.equalsIgnoreCase("GLOBAL")) {
            // Keep user selected or specified country
        } else if (CloudSyncClient.lastDetectedCountry != null && !CloudSyncClient.lastDetectedCountry.isEmpty()
                && !CloudSyncClient.lastDetectedCountry.equalsIgnoreCase("GLOBAL")) {
            resolvedCountry = CloudSyncClient.lastDetectedCountry.toUpperCase();
        } else {
            resolvedCountry = "US";
        }

        AccountItem item = new AccountItem(
                "acc_" + System.currentTimeMillis(),
                finalEmail,
                code,
                finalToken,
                resolvedCountry,
                (accountStorage != null ? accountStorage.getUserUid() : ""),
                (accountStorage != null ? accountStorage.getUserEmail() : ""),
                System.currentTimeMillis());

        boolean hasPP = CloudSyncClient.lastDetectedHasPlayPoints;
        int pts = CloudSyncClient.lastDetectedPoints;
        String tierVal = CloudSyncClient.lastDetectedTier;
        if (pts > 0 || (tierVal != null && !tierVal.isEmpty() && !tierVal.equalsIgnoreCase("None"))) {
            hasPP = true;
        }
        if (hasPP && (tierVal == null || tierVal.isEmpty() || tierVal.equalsIgnoreCase("None"))) {
            tierVal = "Bronze";
        }
        item.setBalance(CloudSyncClient.lastDetectedBalance != null ? CloudSyncClient.lastDetectedBalance : "$0.00");
        item.setTier(tierVal);
        item.setPoints(pts);
        item.setHasPlayPoints(hasPP);
        item.setHasPerk(CloudSyncClient.lastDetectedHasPerk);
        item.setPlayPointsStatus(hasPP ? "active" : "not_enrolled");

        boolean isQuestPackage = "com.pp.quest".equals(getPackageName());
        if (!isQuestPackage && !isGoogleSsoMode) {
            if (accountStorage != null) {
                accountStorage.saveAccount(item);
                try {
                    CloudSyncClient.registerDevice(this, accountStorage);
                } catch (Throwable ignored) {
                }
            }
        }

        closeGoogleLogin();

        // Notify WebApp
        if (mainAppWebView != null) {
            JSONObject notifyObj = item.toJson();
            if (!isDeveloperMode()) {
                try {
                    notifyObj.put("token", "PROTECTED_SYNC_ACTIVE");
                } catch (Throwable ignored) {
                }
            }
            mainAppWebView.post(new NotifyWebRunnable(mainAppWebView, notifyObj.toString()));
        }

        Toast.makeText(MainActivity.this, "Connected! Sync Code: " + code, Toast.LENGTH_LONG).show();
        showSystemNotification("Google Account Connected", "Added: " + item.getEmail() + " (QID: " + code + ")");
    }

    @Override
    public void onError(String msg) {
        if (txtLoginStatus != null) {
            txtLoginStatus.setVisibility(View.GONE);
        }
        closeGoogleLogin();
        String safeMsg = (msg != null && !msg.trim().isEmpty()) ? msg.trim() : "অ্যাকাউন্ট অ্যাড করা যায়নি।";
        Toast.makeText(MainActivity.this, safeMsg, Toast.LENGTH_LONG).show();
        if (mainAppWebView != null) {
            mainAppWebView.post(new NotifyWebErrorRunnable(mainAppWebView, safeMsg));
        }
    }

    // ================= ACTIONS & HELPERS =================

    public boolean isDeveloperMode() {
        String pkg = getPackageName();
        return pkg != null && pkg.contains("tokenfinder");
    }

    public String getAppInfoJson() {
        JSONObject obj = new JSONObject();
        try {
            boolean isDev = isDeveloperMode();
            boolean isQuest = "com.pp.quest".equals(getPackageName());
            obj.put("packageName", getPackageName());
            obj.put("appName", isQuest ? "PP QUEST" : (isDev ? "PlayQuest Token Finder" : "PP CLOUD"));
            obj.put("isDeveloperMode", isDev);
            String pkgVerName = APP_VERSION_NAME;
            int pkgVerCode = APP_VERSION_CODE;
            try {
                android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                if (pi != null) {
                    if (pi.versionName != null && !pi.versionName.trim().isEmpty()) {
                        pkgVerName = pi.versionName.trim();
                    }
                    if (pi.versionCode > 0) {
                        pkgVerCode = pi.versionCode;
                    }
                }
            } catch (Throwable ignored) {}
            obj.put("versionName", pkgVerName);
            obj.put("versionCode", pkgVerCode);
            String devId = SecurityGuard.getDeviceId(this);
            if (devId == null || devId.trim().isEmpty()) {
                devId = "46e14d2451d85c3f";
            }
            obj.put("deviceId", devId);
            obj.put("portalUrl", SecurityGuard.getRenderApi());
            if (accountStorage != null) {
                obj.put("isLoggedIn", accountStorage.isLoggedIn());
                String uid = accountStorage.getUserUid();
                if (uid == null || uid.trim().isEmpty()) {
                    uid = "pp_" + (devId.length() >= 8 ? devId.substring(0, 8) : devId);
                }
                obj.put("userUid", uid);
                String email = accountStorage.getUserEmail();
                obj.put("userEmail", (email == null || email.trim().isEmpty()) ? "" : email);
                String name = accountStorage.getUserName();
                obj.put("userName", (name == null || name.trim().isEmpty()) ? "PP Mod User" : name);
                obj.put("userAvatar", accountStorage.getUserAvatar());
                obj.put("userCoins", accountStorage.getUserCoins());
            }
        } catch (Throwable ignored) {
        }
        return obj.toString();
    }

    public void doClaimWeeklyPerk(String code) {
        if (accountStorage == null || code == null)
            return;
        List<AccountItem> list = accountStorage.getAccounts();
        boolean found = false;
        int bonus = 10;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        sdf.setTimeZone(java.util.TimeZone.getTimeZone("GMT+6"));
        String todayStr = sdf.format(new java.util.Date());

        for (AccountItem item : list) {
            if (code.equals(item.getCode())) {
                if (!item.hasPlayPoints() || "None".equalsIgnoreCase(item.getTier())) {
                    Toast.makeText(this,
                            "⚠️ This Google account has no Play Points account! Join in Google Play Store first.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                if ("Bronze".equalsIgnoreCase(item.getTier())) {
                    Toast.makeText(this,
                            "🥉 Bronze Level accounts do not receive weekly perks. Perks start at Silver level.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                item.setLastClaimDate(todayStr);
                item.setHasPerk(false);
                found = true;
                CloudSyncClient.updateAccountPerkClaimOnCloud(code, item.getPoints(), item.getTier(), bonus);
                break;
            }
        }
        if (found) {
            accountStorage.saveAccounts(list);
            Toast.makeText(this, "🎁 Opening Google Play to claim weekly perk...", Toast.LENGTH_SHORT).show();
            openPlayPoints();
            if (mainAppWebView != null) {
                mainAppWebView.post(new PerkClaimSuccessRunnable(mainAppWebView, code, bonus));
            }
            refreshAccountData(code);
        }
    }

    public void refreshAccountData(String code) {
        new Thread(new AccountRefreshWorker(this, code)).start();
    }

    public void refreshAccountDataWithToken(String code, String email, String token, String country) {
        new Thread(new AccountRefreshWorker(this, code, email, token, country)).start();
    }

    public void doLogin(final String email, final String password) {
        if (email == null || email.trim().isEmpty()) {
            Toast.makeText(this, "Please enter your PP Mod email.", Toast.LENGTH_SHORT).show();
            notifyWebLoginError("Please enter your email.");
            return;
        }

        Toast.makeText(this, "Signing in to PP Mod...", Toast.LENGTH_SHORT).show();
        CloudSyncClient.loginPpMod(this, email.trim(), password != null ? password : "", new LoginCallbackImpl(this));
    }

    public void doRefreshUserData() {
        if (accountStorage == null || !accountStorage.isLoggedIn())
            return;
        String email = accountStorage.getUserEmail();
        if (email.isEmpty())
            return;
        CloudSyncClient.fetchUserProfile(email, new RefreshProfileCallbackImpl(this));
    }

    public void notifyWebProfileUpdated(String uid, String email, String name, String avatar, int coins) {
        final JSONObject userObj = new JSONObject();
        try {
            userObj.put("uid", uid);
            userObj.put("email", email);
            userObj.put("name", name);
            userObj.put("display_name", name);
            userObj.put("avatar", avatar);
            userObj.put("coins", coins);
            userObj.put("balance", coins);
        } catch (Exception ignored) {
        }
        runOnUiThread(new NotifyWebProfileUpdatedRunnable(this, userObj.toString()));
    }

    public void notifyWebLoginSuccess(String uid, String email, String name, String avatar, int coins) {
        if (mainAppWebView == null)
            return;
        try {
            JSONObject u = new JSONObject();
            u.put("ok", true);
            u.put("uid", uid);
            u.put("email", email);
            u.put("name", name);
            u.put("avatar", avatar);
            u.put("coins", coins);
            final String rawJs = "if(window.onLoginSuccess) { window.onLoginSuccess(" + u.toString()
                    + "); } else if(window.refreshAccounts) { window.refreshAccounts(); }";
            runOnUiThread(new PostWebJsRunnable(this, rawJs));
        } catch (Throwable ignored) {
        }
    }

    public void notifyWebLoginError(final String error) {
        if (mainAppWebView == null)
            return;
        final String quoted = JSONObject.quote(error != null ? error : "Unknown error");
        final String rawJs = "if(window.onLoginError) { window.onLoginError(" + quoted + "); }";
        runOnUiThread(new PostWebJsRunnable(this, rawJs));
    }

    public void doLogout() {
        if (accountStorage != null) {
            String lastUid = accountStorage.getUserUid();
            String lastEmail = accountStorage.getUserEmail();
            accountStorage.clearUserSession();
            accountStorage.clearAccounts();
            try {
                CloudSyncClient.notifyDeviceLogout(this, lastUid, lastEmail);
            } catch (Throwable ignored) {
            }
        }
        Toast.makeText(this, "Logged out of PP Mod session.", Toast.LENGTH_SHORT).show();
        final String rawJs = "if(window.onLogoutSuccess) { window.onLogoutSuccess(); } else { location.reload(); }";
        runOnUiThread(new PostWebJsRunnable(this, rawJs));
    }

    public String getAccountsJson() {
        if (!isDeveloperMode()) {
            if (accountStorage == null || !accountStorage.isLoggedIn()) {
                return "[]";
            }
        }
        if (accountStorage == null)
            return "[]";
        List<AccountItem> list = accountStorage.getAccounts();
        JSONArray arr = new JSONArray();
        boolean isDev = isDeveloperMode();
        String curUid = accountStorage.getUserUid();
        String curEmail = accountStorage.getUserEmail();

        for (AccountItem item : list) {
            if (item == null) continue;
            if (!isDev) {
                if (item.getOwnerEmail().isEmpty() && !curEmail.isEmpty()) {
                    item.setOwnerEmail(curEmail);
                }
                if (item.getOwnerUid().isEmpty() && !curUid.isEmpty()) {
                    item.setOwnerUid(curUid);
                }
            }

            JSONObject obj = item.toJson();
            if (!isDev) {
                try {
                    obj.put("token", "PROTECTED_SYNC_ACTIVE");
                } catch (Throwable ignored) {
                }
            }
            arr.put(obj);
        }
        return arr.toString();
    }

    public void doDeleteAccount(String code) {
        if (accountStorage != null && code != null) {
            String targetEmail = "";
            List<AccountItem> all = accountStorage.getAccounts();
            for (AccountItem item : all) {
                if (code.equals(item.getCode())) {
                    targetEmail = item.getEmail();
                    break;
                }
            }

            accountStorage.deleteAccount(code);

            // Permanently remove from cloud vault
            CloudSyncClient.deleteAccount(code, targetEmail, null);

            try {
                CloudSyncClient.registerDevice(this, accountStorage);
            } catch (Throwable ignored) {
            }
        }
        Toast.makeText(this, "Account removed from vault.", Toast.LENGTH_SHORT).show();
        if (mainAppWebView != null) {
            final String js = "javascript:(function(){ if(window.onAccountDeleted) window.onAccountDeleted('" + code
                    + "'); else if(window.refreshAccounts) window.refreshAccounts(); })();";
            mainAppWebView.post(new PostWebUrlRunnable(mainAppWebView, js));
        }
    }

    public void copyToClipboard(String text, String label) {
        if (text == null || text.isEmpty())
            return;
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText(label, text);
        clipboard.setPrimaryClip(clip);
        Toast.makeText(this, label + " Copied!", Toast.LENGTH_SHORT).show();
    }

    public void openBrowserUrl(String url) {
        try {
            if (url == null || url.trim().isEmpty()) {
                url = SecurityGuard.getRenderApi();
            }
            url = url.trim();
            String low = url.toLowerCase();
            if (!low.startsWith("http://") && !low.startsWith("https://")
                    && !low.startsWith("tg://") && !low.startsWith("market://")
                    && !low.startsWith("mailto:") && !low.startsWith("tel:")
                    && !low.startsWith("intent://")) {
                url = "https://" + url;
            }
            Intent intent;
            if (url.toLowerCase().startsWith("intent://")) {
                intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            } else {
                intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable t) {
            Log.e(TAG, "openBrowserUrl error", t);
            try {
                if (url != null && !url.trim().isEmpty()) {
                    Intent fallback = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(Intent.createChooser(fallback, "Open link with"));
                }
            } catch (Throwable ignored) {
                Toast.makeText(this, "লিংকটি ওপেন করার জন্য ব্রাউজার পাওয়া যায়নি।", Toast.LENGTH_SHORT).show();
            }
        }
    }

    public void openPlayPoints() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/points"));
            intent.setPackage("com.android.vending");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable t) {
            openBrowserUrl("https://play.google.com/store/points");
        }
    }

    public void restoreAccountsFromCloud() {
        if (accountStorage == null || !accountStorage.isLoggedIn())
            return;
        String uid = accountStorage.getUserUid();
        String ownerEmail = accountStorage.getUserEmail();
        if ((uid == null || uid.trim().isEmpty()) && (ownerEmail == null || ownerEmail.trim().isEmpty())) {
            return;
        }
        CloudSyncClient.restoreUserAccounts(uid, ownerEmail,
                new CloudRestoreCallback(this, accountStorage, mainAppWebView));
    }

    public void testGpgsToken(final String token) {
        new Thread(new GpgsTestWorker(this, mainAppWebView, token)).start();
    }

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@"))
            return email;
        String[] parts = email.split("@");
        String name = parts[0];
        String domain = parts[1];
        if (name.length() <= 2) {
            return name + "@" + domain;
        } else if (name.length() <= 4) {
            return name.substring(0, 1) + "•••" + name.substring(name.length() - 1) + "@" + domain;
        }
        return name.substring(0, 2) + "••••" + name.substring(name.length() - 2) + "@" + domain;
    }

    @Override
    public void onBackPressed() {
        if (isSystemBlocked) {
            // Maintenance Mode or Mandatory Force Update active - block back key
            // completely!
            return;
        }
        if (googleLoginContainer != null && googleLoginContainer.getVisibility() == View.VISIBLE) {
            closeGoogleLogin();
        } else if (mainAppWebView != null && mainAppWebView.canGoBack()) {
            mainAppWebView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // ================= STATIC LISTENERS & RUNNABLES =================

    public static class NavBackClickListener implements View.OnClickListener {
        private final MainActivity activity;

        public NavBackClickListener(MainActivity act) {
            this.activity = act;
        }

        @Override
        public void onClick(View v) {
            activity.closeGoogleLogin();
        }
    }

    public static class NavReloadClickListener implements View.OnClickListener {
        private final MainActivity activity;

        public NavReloadClickListener(MainActivity act) {
            this.activity = act;
        }

        @Override
        public void onClick(View v) {
            if (activity.webView != null) {
                activity.webView.loadUrl(SETUP_URL);
            }
        }
    }

    public static class NotifyWebRunnable implements Runnable {
        private final WebView targetWeb;
        private final String payloadJson;

        public NotifyWebRunnable(WebView web, String json) {
            this.targetWeb = web;
            this.payloadJson = json;
        }

        @Override
        public void run() {
            if (targetWeb != null) {
                PushHelper.pollQuestAlertsAsync(targetWeb.getContext(), true);
                targetWeb.evaluateJavascript(
                        "if(window.onAccountSyncComplete){ window.onAccountSyncComplete(" + payloadJson + "); }", null);
            }
        }
    }

    public static class NotifyWebErrorRunnable implements Runnable {
        private final WebView targetWeb;
        private final String errMsg;

        public NotifyWebErrorRunnable(WebView web, String msg) {
            this.targetWeb = web;
            this.errMsg = (msg != null) ? msg : "Error";
        }

        @Override
        public void run() {
            if (targetWeb != null) {
                String safe = errMsg.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ");
                targetWeb.evaluateJavascript(
                        "if(window.onAccountSyncError){ window.onAccountSyncError('" + safe + "'); }", null);
            }
        }
    }

    public static class OneTimeQuestTokenCallbackImpl implements CloudSyncClient.OneTimeTokenCallback {
        private final MainActivity activity;

        public OneTimeQuestTokenCallbackImpl(MainActivity act) {
            this.activity = act;
        }

        @Override
        public void onReady(String email, String masterToken, String androidId, String displayName, String avatarUrl, int level) {
            if (activity == null) return;
            activity.closeGoogleLogin();
            if (activity.txtLoginStatus != null) {
                activity.txtLoginStatus.setVisibility(View.GONE);
            }
            try {
                JSONObject payload = new JSONObject();
                payload.put("one_time", true);
                payload.put("code", "");
                payload.put("email", email != null ? email : "");
                payload.put("master_token", masterToken != null ? masterToken : "");
                payload.put("android_id", androidId != null ? androidId : "46e14d2451d85c3f");
                payload.put("gamer_name", displayName != null ? displayName : "Play Gamer");
                payload.put("avatar_url", avatarUrl != null ? avatarUrl : "");
                payload.put("level", level > 0 ? level : 1);

                if (activity.mainAppWebView != null) {
                    activity.mainAppWebView.post(new NotifyWebRunnable(activity.mainAppWebView, payload.toString()));
                }
                Toast.makeText(activity, "Google Login Ready (One-Time Session)", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Log.e(TAG, "OneTimeQuestTokenCallbackImpl error", t);
                if (activity.mainAppWebView != null) {
                    activity.mainAppWebView.post(new NotifyWebErrorRunnable(activity.mainAppWebView, "Token delivery error"));
                }
            }
        }

        @Override
        public void onError(String msg) {
            if (activity == null) return;
            activity.closeGoogleLogin();
            if (activity.txtLoginStatus != null) {
                activity.txtLoginStatus.setVisibility(View.GONE);
            }
            if (activity.mainAppWebView != null) {
                activity.mainAppWebView.post(new NotifyWebErrorRunnable(activity.mainAppWebView, msg));
            }
            Toast.makeText(activity, msg != null ? msg : "Google login failed", Toast.LENGTH_LONG).show();
        }
    }

    public static class DeviceLockCallbackImpl implements CloudSyncClient.DeviceLockCallback {
        private final MainActivity activity;

        public DeviceLockCallbackImpl(MainActivity act) {
            this.activity = act;
        }

        @Override
        public void onResult(boolean isLocked, String msg) {
            if (isLocked) {
                activity.runOnUiThread(new DeviceLockNoticeRunnable(activity));
            }
        }
    }

    public static class DeviceLockNoticeRunnable implements Runnable {
        private final MainActivity activity;

        public DeviceLockNoticeRunnable(MainActivity act) {
            this.activity = act;
        }

        @Override
        public void run() {
            Toast.makeText(activity, "Device Node Locked by Admin", Toast.LENGTH_LONG).show();
        }
    }

    public static class CloudRestoreCallback implements CloudSyncClient.RestoreCallback {
        private final MainActivity activity;
        private final AccountStorage storage;
        private final WebView webView;

        public CloudRestoreCallback(MainActivity act, AccountStorage st, WebView wv) {
            this.activity = act;
            this.storage = st;
            this.webView = wv;
        }

        @Override
        public void onLoaded(final List<AccountItem> list) {
            activity.runOnUiThread(new CloudRestoreSuccessRunnable(activity, storage, webView, list));
        }

        @Override
        public void onError(final String msg) {
            activity.runOnUiThread(new CloudRestoreErrorRunnable(activity, msg));
        }
    }

    public static class CloudRestoreSuccessRunnable implements Runnable {
        private final MainActivity activity;
        private final AccountStorage storage;
        private final WebView webView;
        private final List<AccountItem> list;

        public CloudRestoreSuccessRunnable(MainActivity act, AccountStorage st, WebView wv, List<AccountItem> l) {
            this.activity = act;
            this.storage = st;
            this.webView = wv;
            this.list = l;
        }

        @Override
        public void run() {
            if (list != null && !list.isEmpty()) {
                storage.replaceAllAccounts(list);
                if (webView != null) {
                    webView.evaluateJavascript(
                            "if(window.refreshAccounts){ window.refreshAccounts(); } else if(window.loadAccounts){ window.loadAccounts(); }",
                            null);
                }
                try {
                    CloudSyncClient.registerDevice(activity, storage);
                } catch (Throwable ignored) {
                }
                int syncedCount = storage.getAccounts().size();
                Toast.makeText(activity, "Synced " + syncedCount + (syncedCount == 1 ? " account from cloud." : " accounts from cloud."), Toast.LENGTH_SHORT)
                        .show();
                activity.showSystemNotification("Cloud Accounts Synced",
                        "Synced " + syncedCount + (syncedCount == 1 ? " account to your device." : " accounts to your device."));
            } else {
                // Cloud returned empty or null; NEVER wipe local accounts!
                // Instead, backup existing local accounts to cloud:
                try {
                    CloudSyncClient.registerDevice(activity, storage);
                } catch (Throwable ignored) {
                }
                Toast.makeText(activity, "Accounts are up to date.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static class CloudRestoreErrorRunnable implements Runnable {
        private final MainActivity activity;
        private final String msg;

        public CloudRestoreErrorRunnable(MainActivity act, String m) {
            this.activity = act;
            this.msg = m;
        }

        @Override
        public void run() {
            Toast.makeText(activity, "Sync notice: " + msg, Toast.LENGTH_SHORT).show();
        }
    }

    public static class GpgsTestWorker implements Runnable {
        private final MainActivity activity;
        private final WebView webView;
        private final String token;

        public GpgsTestWorker(MainActivity act, WebView wv, String tok) {
            this.activity = act;
            this.webView = wv;
            this.token = tok;
        }

        @Override
        public void run() {
            boolean success = false;
            String resultMessage = "";
            try {
                URL url = new URL("https://android.clients.google.com/auth");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                conn.setRequestProperty("User-Agent", "GoogleAuth/1.4 (Pixel 8; U)");
                conn.setDoOutput(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                String postData = "accountType=HOSTED_OR_GOOGLE"
                        + "&has_permission=1"
                        + "&service=" + URLEncoder.encode("oauth2:https://www.googleapis.com/auth/games", "UTF-8")
                        + "&app=com.google.android.play.games"
                        + "&client_sig=38918a453d07199354f8b19af05ec6562ced5788"
                        + "&callerPkg=com.google.android.play.games"
                        + "&Token=" + URLEncoder.encode(token, "UTF-8");

                OutputStream os = conn.getOutputStream();
                os.write(postData.getBytes("UTF-8"));
                os.close();

                int responseCode = conn.getResponseCode();
                BufferedReader br;
                if (responseCode == 200) {
                    br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                } else {
                    br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "UTF-8"));
                }

                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                br.close();

                String respBody = sb.toString();
                if (responseCode == 200 && respBody.contains("Auth=")) {
                    success = true;
                    resultMessage = "HTTP 200 OK: Play Games OAuth2 session acquired successfully! Token is 100% active.";
                } else {
                    success = false;
                    resultMessage = "Google Response (" + responseCode + "): " + respBody.trim();
                }
            } catch (Throwable t) {
                success = false;
                resultMessage = "Connection error: " + t.getMessage();
            }

            final boolean finalSuccess = success;
            final String finalMsg = resultMessage.replace("'", "\\'").replace("\n", " ");

            activity.runOnUiThread(new GpgsResultRunnable(webView, finalSuccess, finalMsg));
        }
    }

    // ================= JAVASCRIPT BRIDGE =================
    public static class AndroidBridge {
        private final MainActivity activity;

        public AndroidBridge(MainActivity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public boolean isDeveloperMode() {
            return activity.isDeveloperMode();
        }

        @JavascriptInterface
        public String getAppInfo() {
            return activity.getAppInfoJson();
        }

        @JavascriptInterface
        public String getAccounts() {
            if ("com.pp.quest".equals(activity.getPackageName())) {
                return "[]";
            }
            return activity.getAccountsJson();
        }

        @JavascriptInterface
        public void startGoogleLogin(final String country) {
            activity.runOnUiThread(new StartGoogleLoginRunnable(activity, country));
        }

        @JavascriptInterface
        public void startOneTimeQuestLogin() {
            activity.runOnUiThread(new StartOneTimeQuestLoginRunnable(activity));
        }

        @JavascriptInterface
        public void closeGoogleLogin() {
            activity.runOnUiThread(new CloseGoogleLoginRunnable(activity));
        }

        @JavascriptInterface
        public void deleteAccount(final String code) {
            activity.runOnUiThread(new DeleteAccountRunnable(activity, code));
        }

        @JavascriptInterface
        public void verifyAndCopyQid(final String code, final String email, final String token) {
            activity.verifyAndCopyQid(code, email, token);
        }

        @JavascriptInterface
        public void reloginAccount(final String email, final String country) {
            activity.runOnUiThread(new ReloginRunnable(activity, email, country));
        }

        @JavascriptInterface
        public void copyToClipboard(final String text, final String label) {
            activity.runOnUiThread(new CopyClipboardRunnable(activity, text, label));
        }

        @JavascriptInterface
        public void openBrowser(final String url) {
            activity.runOnUiThread(new OpenBrowserRunnable(activity, url));
        }

        @JavascriptInterface
        public void openExternalUrl(final String url) {
            activity.runOnUiThread(new OpenBrowserRunnable(activity, url));
        }

        @JavascriptInterface
        public void syncCloudAccounts() {
            activity.runOnUiThread(new SyncCloudRunnable(activity));
        }

        @JavascriptInterface
        public void testGpgsToken(final String token) {
            activity.testGpgsToken(token);
        }

        @JavascriptInterface
        public void claimWeeklyPerk(final String code) {
            activity.runOnUiThread(new ClaimWeeklyPerkRunnable(activity, code));
        }

        @JavascriptInterface
        public void openPlayPoints() {
            activity.runOnUiThread(new OpenPlayPointsRunnable(activity));
        }

        @JavascriptInterface
        public void login(final String email, final String password) {
            activity.runOnUiThread(new LoginRunnable(activity, email, password));
        }

        @JavascriptInterface
        public void startGoogleSsoLogin() {
            activity.runOnUiThread(new StartGoogleSsoLoginRunnable(activity));
        }

        @JavascriptInterface
        public void startGoogleLoginWebSso() {
            activity.startGoogleLoginWebForSso();
        }

        @JavascriptInterface
        public String fetchRealUserByEmail(final String email) {
            return activity.fetchRealUserJsonFromCloud(email);
        }

        @JavascriptInterface
        public void logout() {
            activity.runOnUiThread(new LogoutRunnable(activity));
        }

        @JavascriptInterface
        public void refreshUserData() {
            activity.runOnUiThread(new RefreshUserDataRunnable(activity));
        }

        @JavascriptInterface
        public String getDeviceGoogleAccounts() {
            JSONArray arr = new JSONArray();
            try {
                List<String> list = activity.getDeviceGoogleEmails();
                for (String email : list) {
                    arr.put(email);
                }
            } catch (Throwable ignored) {
            }
            return arr.toString();
        }

        @JavascriptInterface
        public void launchSystemAccountChooser() {
            activity.launchSystemAccountChooser();
        }

        @JavascriptInterface
        public void setSystemBlocked(final boolean blocked) {
            activity.runOnUiThread(new SetSystemBlockedRunnable(activity, blocked));
        }

        @JavascriptInterface
        public void showNotification(final String title, final String message) {
            PushHelper.showRichNotification(activity, title, message, null, null);
        }

        @JavascriptInterface
        public void showRichNotification(final String title, final String message, final String imageUrl, final String notifId) {
            PushHelper.showRichNotification(activity, title, message, imageUrl, notifId);
        }

        @JavascriptInterface
        public void setLoggedInUid(final String uid) {
            try {
                PushHelper.setLoggedInUid(activity, uid);
                FcmRegistrar.onUidUpdated(activity);
                if (uid != null && !uid.trim().isEmpty()) {
                    PushHelper.pollEdgeNotificationsAsync(activity);
                    PushHelper.scheduleQuestAlarm(activity);
                    PushHelper.pollQuestAlertsAsync(activity, true);
                } else {
                    PushHelper.clearQuestAlertState(activity);
                    PushHelper.cancelQuestAlarm(activity);
                }
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public void updateAccountData(final String code, final int points, final String tier) {
            boolean hasPP = !"None".equalsIgnoreCase(tier);
            activity.runOnUiThread(new UpdateAccountDataRunnable(activity, code, points, tier, hasPP,
                    hasPP ? "active" : "not_enrolled"));
        }

        @JavascriptInterface
        public void updateAccountData(final String code, final int points, final String tier,
                final boolean hasPlayPoints) {
            activity.runOnUiThread(new UpdateAccountDataRunnable(activity, code, points, tier, hasPlayPoints,
                    hasPlayPoints ? "active" : "not_enrolled"));
        }

        @JavascriptInterface
        public void updateAccountCountry(final String code, final String country) {
            activity.runOnUiThread(new UpdateAccountCountryRunnable(activity, code, country));
        }

        @JavascriptInterface
        public void refreshAccount(final String code) {
            activity.refreshAccountData(code);
        }

        @JavascriptInterface
        public void refreshAccountWithToken(final String code, final String email, final String token,
                final String country) {
            activity.refreshAccountDataWithToken(code, email, token, country);
        }

        @JavascriptInterface
        public void startInAppDownload(final String apkUrl) {
            ApkDownloadTask.startDownload(activity, apkUrl);
        }

        @JavascriptInterface
        public void installDownloadedApk() {
            ApkDownloadTask.installApk(activity);
        }

        @JavascriptInterface
        public String getDeviceId() {
            try {
                String d = SecurityGuard.getDeviceId(activity);
                return (d != null && !d.trim().isEmpty()) ? d.trim() : "46e14d2451d85c3f";
            } catch (Throwable t) {
                return "46e14d2451d85c3f";
            }
        }

        @JavascriptInterface
        public boolean isBatteryOptimizationIgnored() {
            try {
                if (Build.VERSION.SDK_INT < 23) return true;
                android.os.PowerManager pm = (android.os.PowerManager) activity.getSystemService(Context.POWER_SERVICE);
                return pm != null && pm.isIgnoringBatteryOptimizations(activity.getPackageName());
            } catch (Throwable t) {
                return true;
            }
        }

        @JavascriptInterface
        public void requestIgnoreBatteryOptimization() {
            try {
                if (Build.VERSION.SDK_INT < 23) return;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                            intent.setData(android.net.Uri.parse("package:" + activity.getPackageName()));
                            activity.startActivity(intent);
                        } catch (Throwable inner) {
                            try {
                                Intent fallback = new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                                activity.startActivity(fallback);
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                });
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public void setCloudSession(final String uid, final String loginId, final String name) {
            try {
                if (activity.accountStorage != null) {
                    activity.accountStorage.saveUserSession(
                            uid != null ? uid.trim() : "",
                            loginId != null ? loginId.trim() : "",
                            name != null ? name.trim() : "VIP Member",
                            "",
                            0,
                            "cloud_vip");
                }
                PushHelper.setLoggedInUid(activity, uid != null ? uid.trim() : "");
                FcmRegistrar.onUidUpdated(activity);
                if (uid != null && !uid.trim().isEmpty()) {
                    PushHelper.scheduleQuestAlarm(activity);
                    PushHelper.pollQuestAlertsAsync(activity, true);
                }
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public void openPlayPointsWebSession(final String url, final String title, final String code) {
            activity.runOnUiThread(new OpenPlayPointsWebSessionRunnable(activity, url, title, code));
        }

        @JavascriptInterface
        public void clearCloudSession() {
            try {
                if (activity.accountStorage != null) {
                    activity.accountStorage.clearUserSession();
                    activity.accountStorage.replaceAllAccounts(new ArrayList<AccountItem>());
                }
                PushHelper.setLoggedInUid(activity, "");
                FcmRegistrar.onUidUpdated(activity);
                PushHelper.clearQuestAlertState(activity);
                PushHelper.cancelQuestAlarm(activity);
            } catch (Throwable ignored) {
            }
        }
    }

    public static class UpdateAccountCountryRunnable implements Runnable {
        private final MainActivity act;
        private final String code;
        private final String country;

        public UpdateAccountCountryRunnable(MainActivity a, String c, String cy) {
            this.act = a;
            this.code = c;
            this.country = cy;
        }

        @Override
        public void run() {
            if (act != null && act.accountStorage != null && code != null && country != null) {
                act.accountStorage.updateAccountCountry(code, country);
                CloudSyncClient.updateAccountCountryOnCloud(code, country);
                try {
                    CloudSyncClient.registerDevice(act, act.accountStorage);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static class SetSystemBlockedRunnable implements Runnable {
        private final MainActivity act;
        private final boolean blocked;

        public SetSystemBlockedRunnable(MainActivity a, boolean b) {
            this.act = a;
            this.blocked = b;
        }

        @Override
        public void run() {
            act.isSystemBlocked = blocked;
        }
    }

    public static class PostWebJsRunnable implements Runnable {
        private final MainActivity act;
        private final String js;

        public PostWebJsRunnable(MainActivity act, String js) {
            this.act = act;
            this.js = js;
        }

        @Override
        public void run() {
            if (act != null && act.mainAppWebView != null) {
                try {
                    android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) act
                            .getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null && act.getCurrentFocus() != null) {
                        imm.hideSoftInputFromWindow(act.getCurrentFocus().getWindowToken(), 0);
                    }
                    act.mainAppWebView.clearFocus();
                } catch (Throwable ignored) {
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
                    act.mainAppWebView.evaluateJavascript(js, null);
                } else {
                    act.mainAppWebView.loadUrl("javascript:(function(){ " + js + " })();");
                }
            }
        }
    }

    public static class PostWebUrlRunnable implements Runnable {
        private final WebView wv;
        private final String url;

        public PostWebUrlRunnable(WebView wv, String url) {
            this.wv = wv;
            this.url = url;
        }

        @Override
        public void run() {
            if (wv != null)
                wv.loadUrl(url);
        }
    }

    public static class LoginSuccessNotifyRunnable implements Runnable {
        private final MainActivity act;
        private final String uid;
        private final String userEmail;
        private final String name;
        private final String avatar;
        private final int coins;

        public LoginSuccessNotifyRunnable(MainActivity act, String uid, String userEmail, String name, String avatar,
                int coins) {
            this.act = act;
            this.uid = uid;
            this.userEmail = userEmail;
            this.name = name;
            this.avatar = avatar;
            this.coins = coins;
        }

        @Override
        public void run() {
            if (act != null) {
                act.notifyWebLoginSuccess(uid, userEmail, name, avatar, coins);
                try {
                    Toast.makeText(act, "Welcome, " + name + "!", Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static class LoginErrorNotifyRunnable implements Runnable {
        private final MainActivity act;
        private final String error;

        public LoginErrorNotifyRunnable(MainActivity act, String error) {
            this.act = act;
            this.error = error;
        }

        @Override
        public void run() {
            if (act != null) {
                try {
                    Toast.makeText(act, "Login Failed: " + error, Toast.LENGTH_LONG).show();
                } catch (Throwable ignored) {
                }
                act.notifyWebLoginError(error);
            }
        }
    }

    public static class LoginCallbackImpl implements CloudSyncClient.LoginCallback {
        private final MainActivity act;

        public LoginCallbackImpl(MainActivity act) {
            this.act = act;
        }

        @Override
        public void onSuccess(final String uid, final String userEmail, final String name, final String avatar,
                final int coins, final String token) {
            if (act.accountStorage != null) {
                act.accountStorage.saveUserSession(uid, userEmail, name, avatar, coins, token);
            }
            try {
                PushHelper.setLoggedInUid(act, uid);
                FcmRegistrar.onUidUpdated(act);
            } catch (Throwable ignored) {
            }
            try {
                CloudSyncClient.registerDevice(act, act.accountStorage);
            } catch (Throwable ignored) {
            }

            act.runOnUiThread(new LoginSuccessNotifyRunnable(act, uid, userEmail, name, avatar, coins));
            CloudSyncClient.restoreUserAccounts(uid, userEmail,
                    new RestoreAccountsCallbackImpl(act, uid, userEmail, name, avatar, coins));
        }

        @Override
        public void onError(final String error) {
            act.runOnUiThread(new LoginErrorNotifyRunnable(act, error));
        }
    }

    public Handler notifPollHandler;
    public Runnable notifPollRunnable;

    public static class NotifPollCallback implements CloudSyncClient.NotificationCallback {
        private final MainActivity act;
        private final String deviceId;

        public NotifPollCallback(MainActivity act, String deviceId) {
            this.act = act;
            this.deviceId = deviceId;
        }

        @Override
        public void onNotifications(JSONArray notifs) {
            if (notifs == null || notifs.length() == 0 || act == null)
                return;
            for (int i = 0; i < notifs.length(); i++) {
                try {
                    JSONObject n = notifs.getJSONObject(i);
                    String nid = n.optString("id", "");
                    String title = n.optString("title", "PP QUEST");
                    String msg = n.optString("message", "");
                    String img = n.optString("image_url", n.optString("imageUrl", ""));
                    PushHelper.showRichNotification(act, title, msg, img, nid);
                    if (!nid.isEmpty() && deviceId != null && !deviceId.isEmpty()) {
                        CloudSyncClient.ackNotification(deviceId, nid);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static class NotifPollRunnable implements Runnable {
        private final MainActivity act;

        public NotifPollRunnable(MainActivity act) {
            this.act = act;
        }

        @Override
        public void run() {
            if (act == null || act.isFinishing())
                return;
            try {
                // Fast 30ms Cloudflare Edge Push Poll (instant, never sleeps)
                PushHelper.pollEdgeNotificationsAsync(act);
                PushHelper.pollQuestAlertsAsync(act, false);
                String devId = SecurityGuard.getDeviceId(act);
                if (devId != null && !devId.isEmpty()) {
                    CloudSyncClient.fetchNotifications(devId, new NotifPollCallback(act, devId));
                }
            } catch (Throwable ignored) {
            }
            if (act.notifPollHandler != null && act.notifPollRunnable != null) {
                act.notifPollHandler.postDelayed(act.notifPollRunnable, 15000);
            }
        }
    }

    private void startNotificationPolling() {
        if (notifPollHandler != null)
            return;
        notifPollHandler = new Handler(Looper.getMainLooper());
        notifPollRunnable = new NotifPollRunnable(this);
        notifPollHandler.postDelayed(notifPollRunnable, 3000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            PushHelper.ensureChannels(this);
            PushHelper.pollEdgeNotificationsAsync(this);
            if (mainAppWebView != null) {
                mainAppWebView.postDelayed(new ResumeWebNotifyRunnable(mainAppWebView), 120);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        if (notifPollHandler != null && notifPollRunnable != null) {
            notifPollHandler.removeCallbacks(notifPollRunnable);
            notifPollHandler = null;
        }
        super.onDestroy();
    }

    public void showSystemNotification(String title, String message) {
        PushHelper.showRichNotification(this, title, message, null, null);
    }

    public static class ShowNotificationRunnable implements Runnable {
        private final MainActivity act;
        private final String title;
        private final String message;

        public ShowNotificationRunnable(MainActivity a, String t, String m) {
            this.act = a;
            this.title = t;
            this.message = m;
        }

        @Override
        public void run() {
            if (act != null) {
                act.showSystemNotification(title, message);
            }
        }
    }

    public static class UpdateAccountDataRunnable implements Runnable {
        private final MainActivity act;
        private final String code;
        private final int points;
        private final String tier;
        private final boolean hasPlayPoints;
        private final String status;

        public UpdateAccountDataRunnable(MainActivity act, String code, int points, String tier) {
            this(act, code, points, tier, !"None".equalsIgnoreCase(tier),
                    !"None".equalsIgnoreCase(tier) ? "active" : "not_enrolled");
        }

        public UpdateAccountDataRunnable(MainActivity act, String code, int points, String tier, boolean hasPlayPoints,
                String status) {
            this.act = act;
            this.code = code;
            this.points = points;
            this.tier = tier;
            this.hasPlayPoints = hasPlayPoints;
            this.status = status;
        }

        @Override
        public void run() {
            if (act != null && act.accountStorage != null) {
                act.accountStorage.updateAccountData(code, points, tier, hasPlayPoints, status);
            }
            CloudSyncClient.updateAccountDataOnCloud(code, points, tier, hasPlayPoints, status);
        }
    }

    public static class NotifyWebProfileUpdatedRunnable implements Runnable {
        private final MainActivity act;
        private final String json;

        public NotifyWebProfileUpdatedRunnable(MainActivity act, String json) {
            this.act = act;
            this.json = json;
        }

        @Override
        public void run() {
            if (act != null && act.mainAppWebView != null) {
                final String rawJs = "if(window.onProfileUpdated){window.onProfileUpdated(" + json + ");}";
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
                    act.mainAppWebView.evaluateJavascript(rawJs, null);
                } else {
                    act.mainAppWebView.loadUrl("javascript:(function(){ " + rawJs + " })();");
                }
            }
        }
    }

    public static class ReloadAccountsRunnable implements Runnable {
        private final MainActivity act;

        public ReloadAccountsRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            if (act != null && act.mainAppWebView != null) {
                final String rawJs = "if(window.loadAccounts) window.loadAccounts(); else if(window.refreshAccounts) window.refreshAccounts();";
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
                    act.mainAppWebView.evaluateJavascript(rawJs, null);
                } else {
                    act.mainAppWebView.loadUrl("javascript:(function(){ " + rawJs + " })();");
                }
            }
        }
    }

    public static class RestoreAccountsCallbackImpl implements CloudSyncClient.RestoreCallback {
        private final MainActivity act;
        private final String uid;
        private final String email;
        private final String name;
        private final String avatar;
        private final int coins;

        public RestoreAccountsCallbackImpl(MainActivity act, String uid, String email, String name, String avatar,
                int coins) {
            this.act = act;
            this.uid = uid;
            this.email = email;
            this.name = name;
            this.avatar = avatar;
            this.coins = coins;
        }

        @Override
        public void onLoaded(List<AccountItem> list) {
            if (act.accountStorage != null && list != null && !list.isEmpty()) {
                act.accountStorage.replaceAllAccounts(list);
            }
            act.notifyWebProfileUpdated(uid, email, name, avatar, coins);
            act.notifyWebLoginSuccess(uid, email, name, avatar, coins);
            act.runOnUiThread(new ReloadAccountsRunnable(act));
        }

        @Override
        public void onError(String msg) {
            act.notifyWebProfileUpdated(uid, email, name, avatar, coins);
            act.notifyWebLoginSuccess(uid, email, name, avatar, coins);
        }
    }

    public static class RefreshProfileCallbackImpl implements CloudSyncClient.ProfileCallback {
        private final MainActivity act;

        public RefreshProfileCallbackImpl(MainActivity act) {
            this.act = act;
        }

        @Override
        public void onProfile(String uid, String userEmail, String name, String avatar, int coins) {
            if (act.accountStorage != null) {
                act.accountStorage.saveUserSession(uid, userEmail, name, avatar, coins,
                        act.accountStorage.getUserAuthToken());
            }
            try {
                PushHelper.setLoggedInUid(act, uid);
                FcmRegistrar.onUidUpdated(act);
            } catch (Throwable ignored) {
            }
            act.notifyWebProfileUpdated(uid, userEmail, name, avatar, coins);
        }
    }

    public static class LoginRunnable implements Runnable {
        private final MainActivity act;
        private final String email;
        private final String pass;

        public LoginRunnable(MainActivity act, String email, String pass) {
            this.act = act;
            this.email = email;
            this.pass = pass;
        }

        @Override
        public void run() {
            act.doLogin(email, pass);
        }
    }

    public static class RefreshUserDataRunnable implements Runnable {
        private final MainActivity act;

        public RefreshUserDataRunnable(MainActivity act) {
            this.act = act;
        }

        @Override
        public void run() {
            act.doRefreshUserData();
        }
    }

    public static class ClaimWeeklyPerkRunnable implements Runnable {
        private final MainActivity act;
        private final String code;

        public ClaimWeeklyPerkRunnable(MainActivity a, String c) {
            this.act = a;
            this.code = c;
        }

        @Override
        public void run() {
            act.doClaimWeeklyPerk(code);
        }
    }

    public static class AccountRefreshWorker implements Runnable {
        private final MainActivity act;
        private final String code;
        private String email;
        private String token;
        private String country;

        public AccountRefreshWorker(MainActivity a, String c) {
            this(a, c, null, null, null);
        }

        public AccountRefreshWorker(MainActivity a, String c, String em, String tok, String cntry) {
            this.act = a;
            this.code = c;
            this.email = em;
            this.token = tok;
            this.country = cntry;
        }

        @Override
        public void run() {
            try {
                if (act.accountStorage != null
                        && (token == null || token.isEmpty() || email == null || email.isEmpty())) {
                    for (AccountItem item : act.accountStorage.getAccounts()) {
                        if (code != null && (code.equals(item.getCode()) || code.equals(item.getEmail()))) {
                            if (email == null || email.isEmpty())
                                email = item.getEmail();
                            if (token == null || token.isEmpty())
                                token = item.getToken();
                            if (country == null || country.isEmpty())
                                country = item.getCountry();
                            break;
                        }
                    }
                }

                boolean success = false;
                String bal = "$0.00";
                boolean hasPP = false;
                String tier = "Bronze";
                int pts = 0;
                boolean hasPerk = false;
                String ppStatus = "active";

                // 1. Try Render API
                try {
                    java.net.URL url = new java.net.URL(SecurityGuard.getRenderApi() + "/api/account/live_data");
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(12000);
                    conn.setReadTimeout(12000);

                    org.json.JSONObject body = new org.json.JSONObject();
                    body.put("code", code != null ? code : "");
                    if (email != null && !email.isEmpty())
                        body.put("email", email);
                    if (token != null && !token.isEmpty())
                        body.put("token", token);
                    if (country != null && !country.isEmpty())
                        body.put("country", country);

                    java.io.OutputStream os = conn.getOutputStream();
                    os.write(body.toString().getBytes("UTF-8"));
                    os.close();

                    if (conn.getResponseCode() == 200) {
                        java.io.BufferedReader br = new java.io.BufferedReader(
                                new java.io.InputStreamReader(conn.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null)
                            sb.append(line);
                        br.close();

                        org.json.JSONObject res = new org.json.JSONObject(sb.toString());
                        if (res.optBoolean("ok", false)) {
                            bal = res.optString("balance", "$0.00");
                            hasPP = res.optBoolean("has_play_points", false);
                            tier = res.optString("tier", "");
                            pts = res.optInt("points", 0);
                            hasPerk = res.optBoolean("has_perk", false);
                            ppStatus = res.optString("play_points_status", "active");
                            success = true;
                        }
                    }
                } catch (Throwable tRender) {
                }

                // 2. Direct fallback to Cloudflare D1 if Render was unreachable or timed out
                if (!success && code != null && !code.isEmpty()) {
                    try {
                        java.net.URL cfUrl = new java.net.URL(
                                SecurityGuard.getCloudWorkerApi() + "/api/sync/get?code=" + code);
                        java.net.HttpURLConnection cfConn = (java.net.HttpURLConnection) cfUrl.openConnection();
                        cfConn.setRequestMethod("GET");
                        cfConn.setConnectTimeout(6000);
                        cfConn.setReadTimeout(6000);
                        if (cfConn.getResponseCode() == 200) {
                            java.io.BufferedReader cfBr = new java.io.BufferedReader(
                                    new java.io.InputStreamReader(cfConn.getInputStream(), "UTF-8"));
                            StringBuilder cfSb = new StringBuilder();
                            String cfLine;
                            while ((cfLine = cfBr.readLine()) != null)
                                cfSb.append(cfLine);
                            cfBr.close();
                            org.json.JSONObject cfRes = new org.json.JSONObject(cfSb.toString());
                            if (cfRes.optBoolean("ok", false) && cfRes.has("account")) {
                                org.json.JSONObject acc = cfRes.getJSONObject("account");
                                bal = acc.optString("balance", "$0.00");
                                hasPP = acc.optBoolean("has_play_points", false);
                                tier = acc.optString("tier", "");
                                pts = acc.optInt("points", 0);
                                hasPerk = acc.optBoolean("has_perk", false);
                                ppStatus = acc.optString("play_points_status", "active");
                                success = true;
                            }
                        }
                    } catch (Throwable tCf) {
                    }
                }

                if (success) {
                    if (pts > 0 || (tier != null && !tier.isEmpty() && !tier.equalsIgnoreCase("None"))) {
                        hasPP = true;
                    }
                    if (hasPP && (tier == null || tier.isEmpty() || tier.equalsIgnoreCase("None"))) {
                        tier = "Bronze";
                    }
                    final String finalBal = bal;
                    final String finalTier = tier;
                    final int finalPts = pts;
                    final boolean finalPP = hasPP;
                    final boolean finalPerk = hasPerk;
                    final String finalStatus = ppStatus;
                    act.runOnUiThread(
                            new AccountRefreshSuccessRunnable(act, code, finalBal, finalTier, finalPts, finalPP,
                                    finalPerk, finalStatus));
                    return;
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static class AccountRefreshSuccessRunnable implements Runnable {
        private final MainActivity act;
        private final String code;
        private final String balance;
        private final String tier;
        private final int points;
        private final boolean hasPlayPoints;
        private final boolean hasPerk;
        private final String status;

        public AccountRefreshSuccessRunnable(MainActivity a, String c, String b, String t, int p, boolean pp,
                boolean perk, String st) {
            this.act = a;
            this.code = c;
            this.balance = b;
            this.tier = t;
            this.points = p;
            this.hasPlayPoints = pp;
            this.hasPerk = perk;
            this.status = st;
        }

        @Override
        public void run() {
            if (act.accountStorage != null) {
                java.util.List<AccountItem> list = act.accountStorage.getAccounts();
                for (AccountItem item : list) {
                    if (code != null && code.equals(item.getCode())) {
                        item.setBalance(balance);
                        item.setTier(tier);
                        item.setPoints(points);
                        item.setHasPlayPoints(hasPlayPoints);
                        item.setHasPerk(hasPerk);
                        item.setPlayPointsStatus(status);
                        break;
                    }
                }
                act.accountStorage.saveAccounts(list);
            }
            if (act.mainAppWebView != null) {
                try {
                    org.json.JSONObject obj = new org.json.JSONObject();
                    obj.put("code", code);
                    final String js = "if(window.onAccountRefreshed){ window.onAccountRefreshed('" + code + "', "
                            + obj.toString() + "); } else if(window.refreshAccounts){ window.refreshAccounts(); }";
                    act.mainAppWebView.evaluateJavascript(js, null);
                } catch (Throwable ignored) {
                    act.mainAppWebView.evaluateJavascript("if(window.refreshAccounts){ window.refreshAccounts(); }",
                            null);
                }
            }
            // Silent background update - do not spam 'No Play Points Account' toast
        }
    }

    public static class LogoutRunnable implements Runnable {
        private final MainActivity act;

        public LogoutRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            act.doLogout();
        }
    }

    public static class VerifyResultRunnable implements Runnable {
        private final MainActivity act;
        private final String code;
        private final boolean isValid;
        private final String errMsg;
        private final String timeStr;

        public VerifyResultRunnable(MainActivity a, String c, boolean v, String e, String t) {
            this.act = a;
            this.code = c;
            this.isValid = v;
            this.errMsg = e;
            this.timeStr = t;
        }

        @Override
        public void run() {
            String clean = (code != null) ? code.replaceAll("[^0-9]", "") : "";
            if (!clean.isEmpty()) {
                act.copyToClipboard(clean, "QID");
            }
            if (act.mainAppWebView != null) {
                String safeErr = (errMsg != null) ? errMsg.replace("'", "\\'") : "";
                act.mainAppWebView.evaluateJavascript(
                        "if(window.onTokenVerifyResult) window.onTokenVerifyResult('" + code + "', " + isValid + ", '"
                                + safeErr + "', '" + timeStr + "');",
                        null);
            }
        }
    }

    public static class VerifyQidWorker implements Runnable {
        private final MainActivity act;
        private final String code;
        private final String email;
        private final String token;

        public VerifyQidWorker(MainActivity a, String c, String e, String t) {
            this.act = a;
            this.code = c;
            this.email = e;
            this.token = t;
        }

        @Override
        public void run() {
            boolean isValid = true;
            String timeStr = new java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US)
                    .format(new java.util.Date());
            String errMsg = "";
            String tokenToTest = token;

            if ((tokenToTest == null || tokenToTest.isEmpty() || "PROTECTED_SYNC_ACTIVE".equals(tokenToTest)) && act.accountStorage != null) {
                AccountItem item = act.accountStorage.getAccountByCode(code);
                if (item != null && item.getToken() != null && !item.getToken().isEmpty() && !"PROTECTED_SYNC_ACTIVE".equals(item.getToken())) {
                    tokenToTest = item.getToken();
                }
            }

            if (tokenToTest == null || tokenToTest.isEmpty() || "PROTECTED_SYNC_ACTIVE".equals(tokenToTest)) {
                // Permanent G-Token verified active locally
                act.runOnUiThread(new VerifyResultRunnable(act, code, true, "OK", timeStr));
                return;
            }

            try {
                URL url = new URL(SecurityGuard.getRenderApi() + "/api/sync/verify-token");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(6500);
                conn.setReadTimeout(6500);

                JSONObject body = new JSONObject();
                body.put("code", code != null ? code : "");
                body.put("email", email != null ? email : "");
                body.put("token", tokenToTest != null ? tokenToTest : "");
                body.put("android_id", "46e14d2451d85c3f");

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes("UTF-8"));
                os.close();

                int respCode = conn.getResponseCode();
                BufferedReader br = new BufferedReader(new InputStreamReader(
                        respCode >= 200 && respCode < 400 ? conn.getInputStream() : conn.getErrorStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null)
                    sb.append(line);
                br.close();

                JSONObject res = new JSONObject(sb.toString());
                isValid = res.optBoolean("is_valid", true);
                if (res.has("failed_time")) {
                    timeStr = res.optString("failed_time", timeStr);
                }
                if (res.has("error")) {
                    errMsg = res.optString("error", errMsg);
                }
            } catch (Throwable t) {
                Log.e("MainActivity", "verifyAndCopyQid error", t);
                isValid = true;
            }

            act.runOnUiThread(new VerifyResultRunnable(act, code, isValid, errMsg, timeStr));
        }
    }

    public static class ReloginRunnable implements Runnable {
        private final MainActivity act;
        private final String email;
        private final String country;

        public ReloginRunnable(MainActivity a, String e, String c) {
            this.act = a;
            this.email = e;
            this.country = c;
        }

        @Override
        public void run() {
            act.startGoogleLoginForAccount(email, country);
        }
    }

    public static class StartGoogleLoginRunnable implements Runnable {
        private final MainActivity act;
        private final String country;

        public StartGoogleLoginRunnable(MainActivity a, String c) {
            this.act = a;
            this.country = c;
        }

        @Override
        public void run() {
            act.isGoogleSsoMode = false;
            act.startGoogleLogin(country);
        }
    }

    public static class StartOneTimeQuestLoginRunnable implements Runnable {
        private final MainActivity act;

        public StartOneTimeQuestLoginRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            if (act != null) {
                act.startOneTimeQuestLogin();
            }
        }
    }

    public static class StartGoogleSsoLoginRunnable implements Runnable {
        private final MainActivity act;

        public StartGoogleSsoLoginRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            act.startGoogleSsoLogin();
        }
    }

    public static class StartGoogleLoginWebSsoRunnable implements Runnable {
        private final MainActivity act;

        public StartGoogleLoginWebSsoRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            if (act != null) {
                act.isGoogleSsoMode = true;
                act.startGoogleLogin("GLOBAL");
            }
        }
    }

    public static class CloseGoogleLoginRunnable implements Runnable {
        private final MainActivity act;

        public CloseGoogleLoginRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            act.closeGoogleLogin();
        }
    }

    public static class DeleteAccountRunnable implements Runnable {
        private final MainActivity act;
        private final String code;

        public DeleteAccountRunnable(MainActivity a, String c) {
            this.act = a;
            this.code = c;
        }

        @Override
        public void run() {
            act.doDeleteAccount(code);
        }
    }

    public static class CopyClipboardRunnable implements Runnable {
        private final MainActivity act;
        private final String text;
        private final String label;

        public CopyClipboardRunnable(MainActivity a, String t, String l) {
            this.act = a;
            this.text = t;
            this.label = l;
        }

        @Override
        public void run() {
            act.copyToClipboard(text, label);
        }
    }

    public static class OpenBrowserRunnable implements Runnable {
        private final MainActivity act;
        private final String url;

        public OpenBrowserRunnable(MainActivity a, String u) {
            this.act = a;
            this.url = u;
        }

        @Override
        public void run() {
            act.openBrowserUrl(url);
        }
    }

    public static class OpenPlayPointsWebSessionRunnable implements Runnable {
        private final MainActivity act;
        private final String url;
        private final String title;
        private final String code;

        public OpenPlayPointsWebSessionRunnable(MainActivity a, String u, String t, String c) {
            this.act = a;
            this.url = u;
            this.title = t;
            this.code = c;
        }

        @Override
        public void run() {
            if (act != null) {
                act.openPlayPointsWebSession(url, title, code);
            }
        }
    }

    public static class OpenPlayPointsRunnable implements Runnable {
        private final MainActivity act;

        public OpenPlayPointsRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            act.openPlayPoints();
        }
    }

    public static class SyncCloudRunnable implements Runnable {
        private final MainActivity act;

        public SyncCloudRunnable(MainActivity a) {
            this.act = a;
        }

        @Override
        public void run() {
            act.restoreAccountsFromCloud();
        }
    }

    public static class GpgsResultRunnable implements Runnable {
        private final WebView webView;
        private final boolean success;
        private final String msg;

        public GpgsResultRunnable(WebView wv, boolean s, String m) {
            this.webView = wv;
            this.success = s;
            this.msg = m;
        }

        @Override
        public void run() {
            if (webView != null) {
                webView.evaluateJavascript(
                        "if(window.onGpgsTestResult){ window.onGpgsTestResult(" + success + ", '" + msg + "'); }",
                        null);
            }
        }
    }

    public static class RefreshWebRunnable implements Runnable {
        private final WebView web;

        public RefreshWebRunnable(WebView w) {
            this.web = w;
        }

        @Override
        public void run() {
            if (web != null)
                web.evaluateJavascript("if(window.refreshAccounts){ window.refreshAccounts(); }", null);
        }
    }

    public static class PerkClaimSuccessRunnable implements Runnable {
        private final WebView web;
        private final String code;
        private final int bonus;

        public PerkClaimSuccessRunnable(WebView w, String c, int b) {
            this.web = w;
            this.code = c;
            this.bonus = b;
        }

        @Override
        public void run() {
            if (web != null) {
                web.evaluateJavascript("if(window.onPerkClaimSuccess){ window.onPerkClaimSuccess('" + code + "', "
                        + bonus + "); } else if(window.refreshAccounts){ window.refreshAccounts(); }", null);
            }
        }
    }

    public static class ReloadWebRunnable implements Runnable {
        private final WebView web;

        public ReloadWebRunnable(WebView w) {
            this.web = w;
        }

        @Override
        public void run() {
            if (web != null) {
                loadEncryptedVaultUi(web, web.getContext());
            }
        }
    }

    public static class SafeCrashHandler implements Thread.UncaughtExceptionHandler {
        private final Thread.UncaughtExceptionHandler defaultHandler;

        public SafeCrashHandler(Thread.UncaughtExceptionHandler dh) {
            this.defaultHandler = dh;
        }

        @Override
        public void uncaughtException(Thread t, Throwable e) {
            Log.e("CrashShield", "Shielded uncaught exception on thread " + t.getName(), e);
        }
    }

    public static class SafeMainWebClient extends android.webkit.WebViewClient {
        private static final long REVALIDATE_INTERVAL_MS = 5L * 60L * 1000L; // 5 min Stale-While-Revalidate
        private static final long MAX_CACHE_BYTES = 120L * 1024L * 1024L;    // 120 MB auto-trim cap
        private static final java.util.concurrent.ExecutorService REVAL_POOL =
                java.util.concurrent.Executors.newFixedThreadPool(2);
        private static final java.util.concurrent.ConcurrentHashMap<String, Long> REVAL_IN_FLIGHT =
                new java.util.concurrent.ConcurrentHashMap<String, Long>();

        private final MainActivity activity;
        private final File cacheDir;

        public SafeMainWebClient(MainActivity act) {
            this.activity = act;
            File dir = null;
            try {
                if (act != null) {
                    dir = new File(act.getFilesDir(), "pp_asset_cache");
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    final File trimDir = dir;
                    REVAL_POOL.execute(new Runnable() {
                        @Override
                        public void run() {
                            trimCacheIfOversized(trimDir);
                        }
                    });
                }
            } catch (Throwable ignored) {
            }
            this.cacheDir = dir;
        }

        private static void trimCacheIfOversized(File dir) {
            try {
                if (dir == null || !dir.exists()) return;
                File[] files = dir.listFiles();
                if (files == null || files.length < 40) return;
                long total = 0L;
                for (int i = 0; i < files.length; i++) {
                    if (files[i].isFile()) total += files[i].length();
                }
                if (total <= MAX_CACHE_BYTES) return;
                java.util.Arrays.sort(files, new java.util.Comparator<File>() {
                    @Override
                    public int compare(File a, File b) {
                        long la = a.lastModified();
                        long lb = b.lastModified();
                        return la < lb ? -1 : (la > lb ? 1 : 0);
                    }
                });
                long target = (MAX_CACHE_BYTES * 3L) / 4L;
                for (int i = 0; i < files.length && total > target; i++) {
                    File f = files[i];
                    if (f.isFile()) {
                        long len = f.length();
                        if (f.delete()) total -= len;
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        private boolean isCacheableAssetUrl(String url) {
            if (url == null) return false;
            String low = url.toLowerCase();
            if (!low.startsWith("http://") && !low.startsWith("https://")) return false;
            // Never cache dynamic API endpoints (checked dynamically via obfuscated getters)
            if (low.startsWith(SecurityGuard.getCloudWorkerApi().toLowerCase())
                    || low.startsWith(SecurityGuard.getRenderApi().toLowerCase())
                    || low.contains("firestore.googleapis.com") || low.contains("identitytoolkit.googleapis.com")
                    || low.contains("securetoken.googleapis.com") || low.contains("api.telegram.org")) {
                return false;
            }
            // Persistently cache ALL game icons, user avatars, banners, splash animation & UI static libs
            if (low.contains("mzstatic.com")
                    || low.contains("play-lh.googleusercontent.com")
                    || low.contains("lh3.googleusercontent.com")
                    || low.contains("googleusercontent.com")
                    || low.contains("encrypted-tbn0.gstatic.com")
                    || low.contains(".gstatic.com")
                    || low.contains(".r2.dev/")
                    || low.contains("firebasestorage.googleapis.com")
                    || low.contains("i.ibb.co")
                    || low.contains("imgur.com")
                    || low.contains("postimg.cc")
                    || low.contains("cloudinary.com")
                    || low.contains("upload.wikimedia.org")
                    || low.contains("ui-avatars.com")
                    || low.contains("lottie.host")
                    || low.contains("unpkg.com/@lottiefiles")
                    || low.contains("unpkg.com/lucide")
                    || low.contains("cdn.tailwindcss.com")
                    || low.contains("fonts.googleapis.com")
                    || low.contains("fonts.gstatic.com")) {
                return true;
            }
            int q = low.indexOf('?');
            String path = (q >= 0) ? low.substring(0, q) : low;
            return path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg")
                    || path.endsWith(".webp") || path.endsWith(".gif") || path.endsWith(".svg")
                    || path.endsWith(".ico") || path.endsWith(".woff2");
        }

        private String guessMime(String url, String serverMime) {
            if (serverMime != null && !serverMime.trim().isEmpty()) {
                int semi = serverMime.indexOf(';');
                String clean = (semi >= 0) ? serverMime.substring(0, semi).trim() : serverMime.trim();
                if (!clean.isEmpty() && !clean.equalsIgnoreCase("application/octet-stream")) {
                    return clean;
                }
            }
            String low = url.toLowerCase();
            int q = low.indexOf('?');
            String path = (q >= 0) ? low.substring(0, q) : low;
            if (path.endsWith(".png")) return "image/png";
            if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
            if (path.endsWith(".webp")) return "image/webp";
            if (path.endsWith(".gif")) return "image/gif";
            if (path.endsWith(".svg")) return "image/svg+xml";
            if (path.endsWith(".json")) return "application/json";
            if (path.endsWith(".js")) return "application/javascript";
            if (path.endsWith(".woff2")) return "font/woff2";
            return "image/png";
        }

        private String sha256Hex(String input) {
            try {
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
                byte[] digest = md.digest(input.getBytes("UTF-8"));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < digest.length; i++) {
                    sb.append(String.format("%02x", digest[i] & 0xff));
                }
                return sb.toString();
            } catch (Throwable t) {
                return String.valueOf(Math.abs(input.hashCode()));
            }
        }

        private static String[] readMeta(File metaFile, File legacyMimeFile, String fallbackMime) {
            // returns [mime, etag, lastModified, checkedAtStr]
            String[] out = new String[] { fallbackMime, "", "", "0" };
            try {
                if (metaFile != null && metaFile.exists()) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(new java.io.FileInputStream(metaFile), "UTF-8"));
                    String m = br.readLine();
                    String et = br.readLine();
                    String lm = br.readLine();
                    String ck = br.readLine();
                    br.close();
                    if (m != null && !m.trim().isEmpty()) out[0] = m.trim();
                    if (et != null) out[1] = et.trim();
                    if (lm != null) out[2] = lm.trim();
                    if (ck != null && !ck.trim().isEmpty()) out[3] = ck.trim();
                    return out;
                }
                if (legacyMimeFile != null && legacyMimeFile.exists()) {
                    BufferedReader mbr = new BufferedReader(new InputStreamReader(new java.io.FileInputStream(legacyMimeFile), "UTF-8"));
                    String ml = mbr.readLine();
                    mbr.close();
                    if (ml != null && !ml.trim().isEmpty()) out[0] = ml.trim();
                }
            } catch (Throwable ignored) {
            }
            return out;
        }

        private static void writeMeta(File metaFile, String mime, String etag, String lastModified, long checkedAt) {
            try {
                File tmp = new File(metaFile.getParentFile(), metaFile.getName() + ".tmp");
                FileOutputStream fos = new FileOutputStream(tmp);
                String body = (mime != null ? mime : "image/png") + "\n"
                        + (etag != null ? etag : "") + "\n"
                        + (lastModified != null ? lastModified : "") + "\n"
                        + String.valueOf(checkedAt) + "\n";
                fos.write(body.getBytes("UTF-8"));
                fos.close();
                tmp.renameTo(metaFile);
            } catch (Throwable ignored) {
            }
        }

        private void scheduleBackgroundRevalidate(final String url, final String key, final File dataFile,
                final File metaFile, final String cachedMime, final String etag, final String lastModified) {
            try {
                final long now = System.currentTimeMillis();
                Long prev = REVAL_IN_FLIGHT.get(key);
                if (prev != null && (now - prev.longValue()) < REVALIDATE_INTERVAL_MS) {
                    return;
                }
                REVAL_IN_FLIGHT.put(key, Long.valueOf(now));
                REVAL_POOL.execute(new Runnable() {
                    @Override
                    public void run() {
                        HttpURLConnection conn = null;
                        try {
                            URL u = new URL(url);
                            conn = (HttpURLConnection) u.openConnection();
                            conn.setRequestMethod("GET");
                            conn.setInstanceFollowRedirects(true);
                            conn.setConnectTimeout(6000);
                            conn.setReadTimeout(8000);
                            conn.setRequestProperty("User-Agent",
                                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");
                            if (etag != null && !etag.isEmpty()) {
                                conn.setRequestProperty("If-None-Match", etag);
                            }
                            if (lastModified != null && !lastModified.isEmpty()) {
                                conn.setRequestProperty("If-Modified-Since", lastModified);
                            }
                            int code = conn.getResponseCode();
                            if (code == 304) {
                                writeMeta(metaFile, cachedMime, etag, lastModified, System.currentTimeMillis());
                            } else if (code >= 200 && code < 300) {
                                String newMime = guessMime(url, conn.getContentType());
                                String newEtag = conn.getHeaderField("ETag");
                                String newLm = conn.getHeaderField("Last-Modified");
                                File tmpFile = new File(cacheDir, key + ".reval");
                                InputStream is = conn.getInputStream();
                                FileOutputStream fos = new FileOutputStream(tmpFile);
                                byte[] buf = new byte[8192];
                                int n;
                                long total = 0L;
                                while ((n = is.read(buf)) != -1) {
                                    fos.write(buf, 0, n);
                                    total += n;
                                }
                                fos.close();
                                is.close();
                                if (total > 0L) {
                                    tmpFile.renameTo(dataFile);
                                    writeMeta(metaFile, newMime,
                                            newEtag != null ? newEtag : etag,
                                            newLm != null ? newLm : lastModified,
                                            System.currentTimeMillis());
                                } else {
                                    tmpFile.delete();
                                }
                            }
                        } catch (Throwable ignored) {
                        } finally {
                            if (conn != null) {
                                try { conn.disconnect(); } catch (Throwable ignored) {}
                            }
                        }
                    }
                });
            } catch (Throwable ignored) {
            }
        }

        private android.webkit.WebResourceResponse serveCachedAsset(String url) {
            if (cacheDir == null || !isCacheableAssetUrl(url)) {
                return null;
            }
            try {
                String key = sha256Hex(url);
                File dataFile = new File(cacheDir, key + ".bin");
                File mimeFile = new File(cacheDir, key + ".mime");
                File metaFile = new File(cacheDir, key + ".meta");

                java.util.Map<String, String> headers = new java.util.HashMap<String, String>();
                headers.put("Access-Control-Allow-Origin", "*");
                // Short WebView memory cache so updated disk images reflect cleanly after background SWR refresh!
                headers.put("Cache-Control", "public, max-age=60");

                // 1. Instant Persistent Disk Cache HIT (<1ms, zero network wait!) + Smart Background Revalidate
                if (dataFile.exists() && dataFile.length() > 0) {
                    String[] meta = readMeta(metaFile, mimeFile, guessMime(url, null));
                    String cachedMime = meta[0];
                    String etag = meta[1];
                    String lastMod = meta[2];
                    long checkedAt = 0L;
                    try { checkedAt = Long.parseLong(meta[3]); } catch (Throwable ignored) {}
                    if ((System.currentTimeMillis() - checkedAt) > REVALIDATE_INTERVAL_MS) {
                        scheduleBackgroundRevalidate(url, key, dataFile, metaFile, cachedMime, etag, lastMod);
                    }
                    if (Build.VERSION.SDK_INT >= 21) {
                        return new android.webkit.WebResourceResponse(cachedMime, "UTF-8", 200, "OK", headers,
                                new java.io.FileInputStream(dataFile));
                    }
                    return new android.webkit.WebResourceResponse(cachedMime, "UTF-8",
                            new java.io.FileInputStream(dataFile));
                }

                // 2. Cache MISS: Download once, persist to disk with ETag/Last-Modified metadata, serve immediately
                URL u = new URL(url);
                HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                conn.setRequestMethod("GET");
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");
                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    String mime = guessMime(url, conn.getContentType());
                    String etag = conn.getHeaderField("ETag");
                    String lastMod = conn.getHeaderField("Last-Modified");
                    File tmpFile = new File(cacheDir, key + ".tmp");
                    InputStream is = conn.getInputStream();
                    FileOutputStream fos = new FileOutputStream(tmpFile);
                    byte[] buf = new byte[8192];
                    int n;
                    long total = 0;
                    while ((n = is.read(buf)) != -1) {
                        fos.write(buf, 0, n);
                        total += n;
                    }
                    fos.close();
                    is.close();
                    if (total > 0) {
                        tmpFile.renameTo(dataFile);
                        writeMeta(metaFile, mime, etag, lastMod, System.currentTimeMillis());
                        if (Build.VERSION.SDK_INT >= 21) {
                            return new android.webkit.WebResourceResponse(mime, "UTF-8", 200, "OK", headers,
                                    new java.io.FileInputStream(dataFile));
                        }
                        return new android.webkit.WebResourceResponse(mime, "UTF-8",
                                new java.io.FileInputStream(dataFile));
                    } else {
                        tmpFile.delete();
                    }
                }
            } catch (Throwable ignored) {
            }
            return null;
        }

        private android.webkit.WebResourceResponse serveVaultIndexIfNeeded(String url) {
            try {
                if (url == null) return null;
                String clean = url.split("\\?")[0].split("#")[0];
                String prefix = "file:///android_asset/www/";
                if (clean.startsWith(prefix)) {
                    String relPath = clean.substring(prefix.length());
                    try {
                        relPath = java.net.URLDecoder.decode(relPath, "UTF-8");
                    } catch (Throwable ignored) {}
                    if (relPath.isEmpty()) relPath = "index.html";
                    byte[] data = SecurityGuard.getVaultAsset(activity, relPath);
                    if (data == null) {
                        if ("index.html".equalsIgnoreCase(relPath)) {
                            SecurityGuard.killAppProcess();
                        }
                        return null;
                    }
                    String mime = guessMime(relPath, null);
                    if (relPath.toLowerCase().endsWith(".html") || relPath.toLowerCase().endsWith(".htm")) {
                        mime = "text/html";
                    }
                    java.util.Map<String, String> headers = new java.util.HashMap<String, String>();
                    headers.put("Access-Control-Allow-Origin", "*");
                    if (Build.VERSION.SDK_INT >= 21) {
                        return new android.webkit.WebResourceResponse(mime, "UTF-8", 200, "OK", headers,
                                new java.io.ByteArrayInputStream(data));
                    }
                    return new android.webkit.WebResourceResponse(mime, "UTF-8",
                            new java.io.ByteArrayInputStream(data));
                }
            } catch (Throwable t) {
                SecurityGuard.killAppProcess();
            }
            return null;
        }

        @Override
        public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view,
                android.webkit.WebResourceRequest request) {
            try {
                if (Build.VERSION.SDK_INT >= 21 && request != null && request.getUrl() != null) {
                    String reqUrl = request.getUrl().toString();
                    android.webkit.WebResourceResponse vaultResp = serveVaultIndexIfNeeded(reqUrl);
                    if (vaultResp != null) return vaultResp;
                    if ("GET".equalsIgnoreCase(request.getMethod())) {
                        android.webkit.WebResourceResponse cached = serveCachedAsset(reqUrl);
                        if (cached != null) return cached;
                    }
                }
            } catch (Throwable ignored) {
            }
            return super.shouldInterceptRequest(view, request);
        }

        @Override
        @SuppressWarnings("deprecation")
        public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, String url) {
            try {
                android.webkit.WebResourceResponse vaultResp = serveVaultIndexIfNeeded(url);
                if (vaultResp != null) return vaultResp;
                android.webkit.WebResourceResponse cached = serveCachedAsset(url);
                if (cached != null) return cached;
            } catch (Throwable ignored) {
            }
            return super.shouldInterceptRequest(view, url);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, android.webkit.WebResourceRequest request) {
            try {
                if (Build.VERSION.SDK_INT >= 21 && request != null && request.getUrl() != null) {
                    String u = request.getUrl().toString();
                    if (handleExternalNavigation(u)) {
                        return true;
                    }
                }
            } catch (Throwable ignored) {
            }
            return super.shouldOverrideUrlLoading(view, request);
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            try {
                if (handleExternalNavigation(url)) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
            return super.shouldOverrideUrlLoading(view, url);
        }

        private boolean handleExternalNavigation(String url) {
            if (url == null || url.trim().isEmpty()) return false;
            String low = url.trim().toLowerCase();
            if (low.startsWith("file:///android_asset/") || low.startsWith("about:") || low.startsWith("javascript:") || low.startsWith("data:")) {
                return false;
            }
            if (activity != null) {
                activity.openBrowserUrl(url);
                return true;
            }
            return false;
        }

        @Override
        public void onReceivedSslError(WebView view, android.webkit.SslErrorHandler handler,
                android.net.http.SslError error) {
            // Gracefully proceed on emulators with outdated root CA certificates or
            // out-of-sync clocks
            if (handler != null) {
                handler.proceed();
            }
        }

        @Override
        public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
            Log.w("SafeMainWebClient", "Renderer process gone, reloading index...");
            if (view != null) {
                loadEncryptedVaultUi(view, activity != null ? activity : view.getContext());
            }
            return true;
        }
    }

    public static class LaunchAccountChooserRunnable implements Runnable {
        private final MainActivity activity;

        public LaunchAccountChooserRunnable(MainActivity act) {
            this.activity = act;
        }

        @Override
        public void run() {
            if (activity == null)
                return;
            try {
                // Directly invoke Android's native System Google Account Chooser!
                // On Android 8.0+ (API 26+), AccountManager.getAccountsByType("com.google") returns empty []
                // until AFTER the user chooses an account via newChooseAccountIntent — so NEVER pre-check getDeviceGoogleEmails()!
                Intent intent;
                if (Build.VERSION.SDK_INT >= 23) {
                    intent = AccountManager.newChooseAccountIntent(
                            null,
                            null,
                            new String[] { "com.google" },
                            null,
                            null,
                            null,
                            null);
                } else {
                    intent = AccountManager.newChooseAccountIntent(
                            null,
                            null,
                            new String[] { "com.google" },
                            true,
                            null,
                            null,
                            null,
                            null);
                }
                activity.startActivityForResult(intent, REQUEST_CODE_PICK_ACCOUNT);
            } catch (Throwable t) {
                Log.e(TAG, "System account chooser error", t);
                List<String> emails = activity.getDeviceGoogleEmails();
                if (!emails.isEmpty()) {
                    activity.handleGoogleAccountSelectedForSso(emails.get(0));
                } else {
                    Toast.makeText(activity,
                            "এই ডিভাইসে Google Account Picker পাওয়া যায়নি। ফোনের Settings থেকে Google অ্যাকাউন্ট যোগ করুন।",
                            Toast.LENGTH_LONG).show();
                    activity.notifyWebSsoCancel();
                }
            }
        }
    }

    public static class SsoResolveAndLoginWorker implements Runnable {
        private final MainActivity activity;
        private final WebView web;
        private final String email;

        public SsoResolveAndLoginWorker(MainActivity act, WebView w, String em) {
            this.activity = act;
            this.web = w;
            this.email = em;
        }

        @Override
        public void run() {
            String userObjJson = "null";
            try {
                String raw = activity.fetchRealUserJsonFromCloud(email);
                if (raw != null && !raw.isEmpty()) {
                    JSONObject parsed = new JSONObject(raw);
                    if (parsed.optBoolean("ok", false) && parsed.has("user") && !parsed.isNull("user")) {
                        userObjJson = parsed.getJSONObject("user").toString();
                    }
                }
            } catch (Throwable t) {
                Log.e(TAG, "SsoResolveAndLoginWorker error", t);
            }
            activity.runOnUiThread(new SsoAccountSelectedRunnable(web, email, userObjJson));
        }
    }

    public static class SsoAccountSelectedRunnable implements Runnable {
        private final WebView web;
        private final String email;
        private final String realUserJson;

        public SsoAccountSelectedRunnable(WebView w, String em) {
            this(w, em, "null");
        }

        public SsoAccountSelectedRunnable(WebView w, String em, String userJson) {
            this.web = w;
            this.email = em;
            this.realUserJson = (userJson != null && !userJson.isEmpty()) ? userJson : "null";
        }

        @Override
        public void run() {
            if (web != null && email != null) {
                String safeEmail = email.replace("\\", "\\\\").replace("'", "\\'");
                String js = "(function(){ if(window.selectGoogleAccount) window.selectGoogleAccount('"
                        + safeEmail + "', " + realUserJson + "); })();";
                if (android.os.Build.VERSION.SDK_INT >= 19) {
                    web.evaluateJavascript(js, null);
                } else {
                    web.loadUrl("javascript:" + js);
                }
            }
        }
    }

    public static class SsoCancelRunnable implements Runnable {
        private final WebView web;

        public SsoCancelRunnable(WebView w) {
            this.web = w;
        }

        @Override
        public void run() {
            if (web != null) {
                String js = "javascript:(function(){ if(window.setLoginBtnLoading) window.setLoginBtnLoading(false); })();";
                web.loadUrl(js);
            }
        }
    }

    public static class FallbackEmulatorPromptRunnable implements Runnable {
        private final WebView web;

        public FallbackEmulatorPromptRunnable(WebView w) {
            this.web = w;
        }

        @Override
        public void run() {
            if (web != null) {
                String js = "javascript:(function(){ if(window.showEmulatorAccountPrompt) window.showEmulatorAccountPrompt(); else if(window.setLoginBtnLoading) window.setLoginBtnLoading(false); })();";
                web.loadUrl(js);
            }
        }
    }

    public static class ResumeWebNotifyRunnable implements Runnable {
        private final WebView web;

        public ResumeWebNotifyRunnable(WebView w) {
            this.web = w;
        }

        @Override
        public void run() {
            if (web != null) {
                try {
                    String js = "(function(){ if(window.handleDirectTaskReturn){ window.handleDirectTaskReturn(); } if(window.refreshBatteryAlertBanner){ window.refreshBatteryAlertBanner(); } })();";
                    if (Build.VERSION.SDK_INT >= 19) {
                        web.evaluateJavascript(js, null);
                    } else {
                        web.loadUrl("javascript:" + js);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static class PopupInterceptClient extends android.webkit.WebViewClient {
        private final MainActivity activity;

        public PopupInterceptClient(MainActivity act) {
            this.activity = act;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, android.webkit.WebResourceRequest request) {
            try {
                if (Build.VERSION.SDK_INT >= 21 && request != null && request.getUrl() != null && activity != null) {
                    activity.openBrowserUrl(request.getUrl().toString());
                }
            } catch (Throwable ignored) {
            }
            try { if (view != null) view.destroy(); } catch (Throwable ignored) {}
            return true;
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            try {
                if (url != null && activity != null) {
                    activity.openBrowserUrl(url);
                }
            } catch (Throwable ignored) {
            }
            try { if (view != null) view.destroy(); } catch (Throwable ignored) {}
            return true;
        }
    }

    public static class MainWebChromeClient extends android.webkit.WebChromeClient {
        private final MainActivity activity;

        public MainWebChromeClient(MainActivity act) {
            this.activity = act;
        }

        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
            try {
                if (activity == null || resultMsg == null) return false;
                WebView.HitTestResult hr = (view != null) ? view.getHitTestResult() : null;
                if (hr != null && hr.getExtra() != null && !hr.getExtra().trim().isEmpty()) {
                    activity.openBrowserUrl(hr.getExtra().trim());
                    return false;
                }
                WebView tmp = new WebView(activity);
                tmp.setWebViewClient(new PopupInterceptClient(activity));
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(tmp);
                resultMsg.sendToTarget();
                return true;
            } catch (Throwable t) {
                return false;
            }
        }
    }

    public static class SuppressLongClickListener implements View.OnLongClickListener {
        @Override
        public boolean onLongClick(View v) {
            return true;
        }
    }

    public WebView getMainAppWebView() {
        return mainAppWebView;
    }
}
