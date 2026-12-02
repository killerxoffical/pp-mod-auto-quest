package com.ppq.region;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class MainActivity extends Activity {

    private WebView uiWebView;
    private WebView googleWebView;
    private LinearLayout googleOverlay;

    // Strictly in-memory ephemeral session (NEVER saved to disk, SharedPreferences, or DB)
    public volatile String ephemeralOauthToken = "";
    public volatile String ephemeralEmail = "";
    public volatile String activeAddressJson = "{}";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(Color.parseColor("#0F172A"));
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));

        uiWebView = new WebView(this);
        configureWebView(uiWebView, false);
        uiWebView.addJavascriptInterface(new RegionBridge(this), "RegionBridge");
        uiWebView.loadUrl("file:///android_asset/index.html");
        root.addView(uiWebView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        googleOverlay = new LinearLayout(this);
        googleOverlay.setOrientation(LinearLayout.VERTICAL);
        googleOverlay.setVisibility(View.GONE);
        googleOverlay.setBackgroundColor(Color.WHITE);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.parseColor("#0F172A"));
        bar.setPadding(16, 12, 16, 12);

        TextView titleTxt = new TextView(this);
        titleTxt.setText("Google Setup");
        titleTxt.setTextColor(Color.WHITE);
        titleTxt.setTextSize(14);
        bar.addView(titleTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button btnFill = new Button(this);
        btnFill.setText("Auto-Fill");
        btnFill.setAllCaps(false);
        btnFill.setTextColor(Color.WHITE);
        btnFill.setBackgroundColor(Color.parseColor("#2563EB"));
        btnFill.setPadding(18, 6, 18, 6);
        btnFill.setOnClickListener(new FillClickListener(this));
        bar.addView(btnFill);

        Button btnClose = new Button(this);
        btnClose.setText("Done");
        btnClose.setAllCaps(false);
        btnClose.setTextColor(Color.WHITE);
        btnClose.setBackgroundColor(Color.parseColor("#059669"));
        btnClose.setPadding(18, 6, 18, 6);
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        closeLp.leftMargin = 12;
        btnClose.setOnClickListener(new CloseClickListener(this));
        bar.addView(btnClose, closeLp);

        googleOverlay.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        googleWebView = new WebView(this);
        configureWebView(googleWebView, true);
        googleOverlay.addView(googleWebView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(googleOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        wipeEphemeralData(false);
    }

    private void configureWebView(WebView wv, boolean isGoogleBrowser) {
        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setSaveFormData(false);
        ws.setSavePassword(false);
        ws.setCacheMode(WebSettings.LOAD_NO_CACHE);
        ws.setAllowFileAccess(true);
        ws.setAllowContentAccess(false);
        ws.setJavaScriptCanOpenWindowsAutomatically(true);
        ws.setSupportMultipleWindows(false);

        if (!isGoogleBrowser) {
            wv.setWebViewClient(new WebViewClient());
            wv.setWebChromeClient(new WebChromeClient());
            return;
        }

        CookieManager.getInstance().setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= 21) {
            CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true);
        }

        wv.setWebChromeClient(new WebChromeClient());
        wv.addJavascriptInterface(new GoogleDomBridge(this), "RegionDom");
        wv.setWebViewClient(new GoogleWebClient(this));
    }

    public void notifyUiSessionUpdated() {
        runOnUiThread(new NotifyUiRunnable(this));
    }

    public void injectAddrNow(final String jsonAddr) {
        if (googleWebView == null || Build.VERSION.SDK_INT < 19) return;
        String js = "(function(raw){try{var a=JSON.parse(raw);"
            + "function setVal(sels,val){if(!val)return;for(var i=0;i<sels.length;i++){var els=document.querySelectorAll(sels[i]);for(var j=0;j<els.length;j++){var e=els[j];if(e&&e.offsetParent!==null){var d=Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value');if(d&&d.set){d.set.call(e,val);}else{e.value=val;}e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}));}}}}"
            + "setVal(['input[name*=\"addressLine1\" i]','input[aria-label*=\"Street\" i]','input[aria-label*=\"Address line 1\" i]','input[autocomplete=\"address-line1\"]'],a.street);"
            + "setVal(['input[name*=\"locality\" i]','input[aria-label*=\"City\" i]','input[autocomplete=\"address-level2\"]'],a.city);"
            + "setVal(['input[name*=\"administrativeArea\" i]','input[aria-label*=\"State\" i]','input[autocomplete=\"address-level1\"]'],a.state);"
            + "setVal(['input[name*=\"postalCode\" i]','input[aria-label*=\"ZIP\" i]','input[aria-label*=\"Postal\" i]','input[autocomplete=\"postal-code\"]'],a.zip);"
            + "}catch(e){}})(" + JSONObject.quote(jsonAddr) + ");";
        googleWebView.evaluateJavascript(js, null);
        Toast.makeText(this, "Auto-filled matching address fields!", Toast.LENGTH_SHORT).show();
    }

    public void openGoogleUrl(String url) {
        if (googleOverlay != null && googleWebView != null) {
            googleOverlay.setVisibility(View.VISIBLE);
            googleWebView.loadUrl(url);
        }
    }

    public void closeGoogleOverlay() {
        if (googleOverlay != null) {
            googleOverlay.setVisibility(View.GONE);
        }
    }

    public void wipeEphemeralData(boolean showToast) {
        ephemeralOauthToken = "";
        ephemeralEmail = "";
        try {
            CookieManager cm = CookieManager.getInstance();
            if (Build.VERSION.SDK_INT >= 21) {
                cm.removeAllCookies(null);
                cm.flush();
            } else {
                cm.removeAllCookie();
            }
            WebStorage.getInstance().deleteAllData();
            if (googleWebView != null) {
                googleWebView.clearCache(true);
                googleWebView.clearHistory();
                googleWebView.clearFormData();
                googleWebView.loadUrl("about:blank");
            }
        } catch (Throwable ignored) {}
        if (showToast) {
            Toast.makeText(this, "Session wiped — zero data saved", Toast.LENGTH_SHORT).show();
        }
    }

    public static class RegionBridge {
        private final MainActivity act;
        public RegionBridge(MainActivity act) { this.act = act; }

        @JavascriptInterface
        public void setSelectedAddress(final String jsonAddr) {
            act.activeAddressJson = (jsonAddr != null && !jsonAddr.isEmpty()) ? jsonAddr : "{}";
        }

        @JavascriptInterface
        public void openGoogleBrowser(final String url) {
            act.runOnUiThread(new OpenBrowserRunnable(act, url));
        }

        @JavascriptInterface
        public void closeGoogleBrowser() {
            act.runOnUiThread(new CloseClickListener(act));
        }

        @JavascriptInterface
        public void injectAddressAutofill(final String jsonAddr) {
            act.runOnUiThread(new InjectAddrRunnable(act, jsonAddr));
        }

        @JavascriptInterface
        public String getEphemeralSession() {
            try {
                JSONObject o = new JSONObject();
                o.put("hasToken", act.ephemeralOauthToken != null && !act.ephemeralOauthToken.isEmpty());
                o.put("oauthToken", act.ephemeralOauthToken != null ? act.ephemeralOauthToken : "");
                o.put("email", act.ephemeralEmail != null ? act.ephemeralEmail : "");
                return o.toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void copyText(final String label, final String val) {
            act.runOnUiThread(new CopyTextRunnable(act, label, val));
        }

        @JavascriptInterface
        public void wipeSession() {
            act.runOnUiThread(new WipeRunnable(act));
        }
    }

    private static class FillClickListener implements View.OnClickListener {
        private final MainActivity act;
        FillClickListener(MainActivity act) { this.act = act; }
        @Override
        public void onClick(View v) { act.injectAddrNow(act.activeAddressJson); }
    }

    private static class CloseClickListener implements View.OnClickListener, Runnable {
        private final MainActivity act;
        CloseClickListener(MainActivity act) { this.act = act; }
        @Override
        public void onClick(View v) { act.closeGoogleOverlay(); }
        @Override
        public void run() { act.closeGoogleOverlay(); }
    }

    private static class OpenBrowserRunnable implements Runnable {
        private final MainActivity act;
        private final String url;
        OpenBrowserRunnable(MainActivity act, String url) { this.act = act; this.url = url; }
        @Override
        public void run() { act.openGoogleUrl(url); }
    }

    private static class InjectAddrRunnable implements Runnable {
        private final MainActivity act;
        private final String json;
        InjectAddrRunnable(MainActivity act, String json) { this.act = act; this.json = json; }
        @Override
        public void run() { act.injectAddrNow(json); }
    }

    private static class CopyTextRunnable implements Runnable {
        private final MainActivity act;
        private final String label;
        private final String val;
        CopyTextRunnable(MainActivity act, String label, String val) {
            this.act = act; this.label = label; this.val = val;
        }
        @Override
        public void run() {
            try {
                ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText(label, val));
                    Toast.makeText(act, label + " copied!", Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable ignored) {}
        }
    }

    private static class WipeRunnable implements Runnable {
        private final MainActivity act;
        WipeRunnable(MainActivity act) { this.act = act; }
        @Override
        public void run() {
            act.closeGoogleOverlay();
            act.wipeEphemeralData(true);
            act.notifyUiSessionUpdated();
        }
    }

    private static class NotifyUiRunnable implements Runnable {
        private final MainActivity act;
        NotifyUiRunnable(MainActivity act) { this.act = act; }
        @Override
        public void run() {
            if (act.uiWebView != null && Build.VERSION.SDK_INT >= 19) {
                act.uiWebView.evaluateJavascript("if(window.onEphemeralSessionUpdate)window.onEphemeralSessionUpdate();", null);
            }
        }
    }

    public static class GoogleDomBridge {
        private final MainActivity act;
        GoogleDomBridge(MainActivity act) { this.act = act; }
        @JavascriptInterface
        public void onEmail(String val) {
            if (val != null) {
                String clean = val.replace("\"", "").trim();
                if (clean.contains("@")) {
                    act.ephemeralEmail = clean.toLowerCase();
                    act.notifyUiSessionUpdated();
                }
            }
        }
    }

    private static class GoogleWebClient extends WebViewClient {
        private final MainActivity act;
        GoogleWebClient(MainActivity act) { this.act = act; }
        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            try {
                String cookies = CookieManager.getInstance().getCookie("https://accounts.google.com");
                if (cookies != null && cookies.contains("oauth_token=")) {
                    for (String part : cookies.split(";")) {
                        String p = part.trim();
                        if (p.startsWith("oauth_token=")) {
                            String tok = p.substring("oauth_token=".length()).trim();
                            if (!tok.isEmpty()) {
                                act.ephemeralOauthToken = tok;
                                act.notifyUiSessionUpdated();
                            }
                        }
                    }
                }
                if (url != null && url.contains("pay.google.com")) {
                    view.loadUrl("javascript:(function(){try{var el=document.querySelector('[data-email]');var em=el?el.getAttribute('data-email'):'';if(!em){var m=document.body.innerText.match(/[A-Za-z0-9._%+-]+@gmail\\.com/i);em=m?m[0]:'';}if(em&&window.RegionDom)RegionDom.onEmail(em);}catch(e){}})();");
                }
            } catch (Throwable ignored) {}
        }
    }

    @Override
    public void onBackPressed() {
        if (googleOverlay != null && googleOverlay.getVisibility() == View.VISIBLE) {
            if (googleWebView != null && googleWebView.canGoBack()) {
                googleWebView.goBack();
            } else {
                googleOverlay.setVisibility(View.GONE);
            }
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        wipeEphemeralData(false);
        super.onDestroy();
    }
}
