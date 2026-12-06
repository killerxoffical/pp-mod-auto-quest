package com.pp.gossiphub;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Proxy;
import android.os.Build;
import android.os.Debug;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.zip.GZIPInputStream;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class Guard {

    private static final int VAULT_MAGIC = 0x50505156; // "PPQV"

    // Injected at build time with fresh random XOR_MASK — never commit plaintext secrets.
    private static final byte XOR_MASK = (byte) 0;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{0};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{0};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{0};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{0};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{0};

    private static volatile boolean sVerifiedOk = false;
    private static volatile JSONObject sVaultConfig = null;
    private static volatile byte[] sLiveManifestSha = null;
    private static volatile byte[] sLiveArscSha = null;
    private static volatile byte[] sLiveCertSha = null;

    public static final class LicenseResult {
        public boolean ok;
        public String code = "";
        public String error = "";
        public String licenseKey = "";
        public int maxDevices = 1;
        public int devicesUsed = 0;
        public String allowedGamesCsv = "";
        public String[] allowedGames = new String[0];
        public long expiresAt = 0L;
        public String note = "";
        public String gamesJson = "";
    }

    public static String d(byte[] b, int k) {
        if (b == null) return "";
        byte[] out = new byte[b.length];
        for (int i = 0; i < b.length; i++) {
            out[i] = (byte) (b[i] ^ ((k + i * 31) & 0xff));
        }
        try {
            return new String(out, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return "";
        }
    }

    private static byte[] unmask(byte[] enc) {
        byte[] out = new byte[enc.length];
        int m = XOR_MASK & 0xff;
        for (int i = 0; i < enc.length; i++) {
            out[i] = (byte) (enc[i] ^ ((m + i * 7) & 0xff));
        }
        return out;
    }

    private static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = is.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    private static byte[] sha256(byte[] raw) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry("AndroidManifest.xml");
            JarEntry arsc = jf.getJarEntry("resources.arsc");
            if (manifest == null || arsc == null) return false;

            byte[] manifestBytes;
            try (InputStream is = jf.getInputStream(manifest)) {
                manifestBytes = readAll(is);
            }
            byte[] liveManifest = sha256(manifestBytes);
            if (!Arrays.equals(liveManifest, unmask(ENC_MANIFEST_SHA256))) return false;

            Certificate[] certs = manifest.getCertificates();
            if (certs == null || certs.length == 0) return false;
            byte[] liveCert = sha256(certs[0].getEncoded());
            if (!Arrays.equals(liveCert, unmask(ENC_CERT_SHA256))) return false;

            byte[] arscBytes;
            try (InputStream is = jf.getInputStream(arsc)) {
                arscBytes = readAll(is);
            }
            byte[] liveArsc = sha256(arscBytes);
            if (!Arrays.equals(liveArsc, unmask(ENC_ARSC_SHA256))) return false;

            sLiveCertSha = liveCert;
            sLiveManifestSha = liveManifest;
            sLiveArscSha = liveArsc;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private static boolean verifyPmSignature(Context ctx, String pkg) {
        try {
            PackageManager pm = ctx.getPackageManager();
            byte[] expectedCert = unmask(ENC_CERT_SHA256);
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES);
                if (pi == null || pi.signingInfo == null) return false;
                Signature[] sigs = pi.signingInfo.hasMultipleSigners()
                        ? pi.signingInfo.getApkContentsSigners()
                        : pi.signingInfo.getSigningCertificateHistory();
                if (sigs == null || sigs.length == 0) return false;
                for (Signature sig : sigs) {
                    if (Arrays.equals(sha256(sig.toByteArray()), expectedCert)) {
                        return true;
                    }
                }
                return false;
            } else {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES);
                if (pi == null || pi.signatures == null || pi.signatures.length == 0) return false;
                for (Signature sig : pi.signatures) {
                    if (Arrays.equals(sha256(sig.toByteArray()), expectedCert)) {
                        return true;
                    }
                }
                return false;
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean hasActiveMitmProxy(Context ctx) {
        try {
            String p1 = System.getProperty("http.proxyHost");
            String p2 = System.getProperty("https.proxyHost");
            String p3 = System.getenv("HTTP_PROXY");
            String p4 = System.getenv("HTTPS_PROXY");
            if ((p1 != null && !p1.trim().isEmpty())
                    || (p2 != null && !p2.trim().isEmpty())
                    || (p3 != null && !p3.trim().isEmpty())
                    || (p4 != null && !p4.trim().isEmpty())) {
                return true;
            }
            @SuppressWarnings("deprecation")
            String sysProxy = Proxy.getDefaultHost();
            if (sysProxy != null && !sysProxy.trim().isEmpty()) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    private static boolean isFridaPortOpen(int port) {
        Socket s = null;
        try {
            s = new Socket();
            s.connect(new InetSocketAddress("127.0.0.1", port), 65);
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (s != null) {
                try { s.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private static boolean detectHookFrameworks(Context ctx) {
        String[] badClasses = {
                "de.robv.android.xposed.XposedBridge",
                "de.robv.android.xposed.XposedHelpers",
                "com.saurik.substrate.MS",
                "io.github.lsposed.lspd.core.Main",
                "com.swift.sandhook.SandHook",
                "top.canyie.pine.Pine"
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        // Known APK tamper/hooker packages (keeps Virtual Mobile / Root apps allowed)
        if (ctx != null) {
            String[] badPkgs = {
                    "re.frida.server",
                    "bin.mt.plus",
                    "bin.mt.plus.canary",
                    "np.manager",
                    "com.chelpus.lackypatch",
                    "com.dimonvideo.luckypatcher",
                    "com.forpda.lp",
                    "org.meowcat.edxposed.manager",
                    "io.github.lsposed.manager",
                    "de.robv.android.xposed.installer",
                    "com.guoshi.httpcanary",
                    "app.greyshirts.sslcapture",
                    "tech.httptoolkit.android.v1",
                    "com.reqable.android"
            };
            PackageManager pm = ctx.getPackageManager();
            for (String p : badPkgs) {
                try {
                    pm.getPackageInfo(p, 0);
                    return true;
                } catch (Throwable ignored) {}
            }
        }

        try (BufferedReader br = new BufferedReader(new FileReader("/proc/self/maps"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains("frida")
                        || low.contains("xposed")
                        || low.contains("lsposed")
                        || low.contains("edxposed")
                        || low.contains("libsubstrate")
                        || low.contains("libsandhook")
                        || low.contains("libpine")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        if (isFridaPortOpen(27042) || isFridaPortOpen(27043)) {
            return true;
        }
        return false;
    }

    public static synchronized boolean verify(Context ctx) {
        if (ctx == null) return false;
        try {
            // Layer 7: Strict Application class & package lock (blocks PMSHookApplication / wrappers)
            Context appCtx = ctx.getApplicationContext();
            if (appCtx == null) return false;
            if (!"android.app.Application".equals(appCtx.getClass().getName())) {
                return false;
            }
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), "UTF-8");
            if (!expectedPkg.equals(ctx.getPackageName())) {
                return false;
            }

            // Layer 8: Anti-Debug & Runtime Shield
            ApplicationInfo ai = ctx.getApplicationInfo();
            if (ai == null || (ai.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                return false;
            }
            if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) {
                return false;
            }
            if (hasActiveMitmProxy(ctx) || detectHookFrameworks(ctx)) {
                return false;
            }

            // Layer 5: Dual-layer signature + Manifest + ARSC integrity
            if (!verifyPmSignature(ctx, expectedPkg)) {
                return false;
            }
            if (!verifyApkJarStructure(ai.sourceDir)) {
                return false;
            }

            // Layer 1 & 6: Triple-bound AES-256-CBC + HMAC-SHA256 vault decryption check
            if (!ensureVaultLoaded(ctx)) {
                return false;
            }

            sVerifiedOk = true;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean verifyCli(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try {
            if (!verifyApkJarStructure(apkPath)) return false;
            if (detectHookFrameworks(null)) return false;
            try (JarFile jf = new JarFile(apkPath, true)) {
                JarEntry ve = jf.getJarEntry("assets/v.dat");
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), "UTF-8"));
                return entries != null && entries.containsKey("config.json");
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes("UTF-8"));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update("MAC|".getBytes("UTF-8"));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static Map<String, byte[]> decryptVaultBlob(byte[] blob, String pkg) {
        try {
            if (blob == null || blob.length < 64 || sLiveCertSha == null || sLiveManifestSha == null || sLiveArscSha == null) {
                return null;
            }
            byte[] iv = Arrays.copyOfRange(blob, 0, 16);
            byte[] storedMac = Arrays.copyOfRange(blob, 16, 48);
            byte[] cipherBytes = Arrays.copyOfRange(blob, 48, blob.length);
            byte[] pepper = unmask(ENC_VAULT_PEPPER);

            byte[] aesKey = deriveVaultAesKey(pkg, pepper);
            byte[] hmacKey = deriveVaultHmacKey(pepper);

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, "AES"), new IvParameterSpec(iv));
            byte[] plainBundle = cipher.doFinal(cipherBytes);

            DataInputStream dis = new DataInputStream(new ByteArrayInputStream(plainBundle));
            if (dis.readInt() != VAULT_MAGIC) return null;
            int count = dis.readInt();
            if (count <= 0 || count > 64) return null;

            Map<String, byte[]> out = new HashMap<>();
            for (int i = 0; i < count; i++) {
                int nLen = dis.readUnsignedShort();
                byte[] nBytes = new byte[nLen];
                dis.readFully(nBytes);
                String name = new String(nBytes, "UTF-8");
                byte isGz = dis.readByte();
                int pLen = dis.readInt();
                if (pLen < 0 || pLen > 8 * 1024 * 1024) return null;
                byte[] payload = new byte[pLen];
                dis.readFully(payload);
                if (isGz == 1) {
                    try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(payload))) {
                        payload = readAll(gis);
                    }
                }
                out.put(name, payload);
            }
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static synchronized boolean ensureVaultLoaded(Context ctx) {
        if (sVaultConfig != null) return true;
        try {
            byte[] blob;
            try (InputStream is = ctx.getAssets().open("v.dat")) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), "UTF-8");
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get("config.json");
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, "UTF-8"));
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static JSONObject getVaultConfig(Context ctx) {
        if (!sVerifiedOk && !verify(ctx)) return null;
        if (!ensureVaultLoaded(ctx)) return null;
        return sVaultConfig;
    }

    public static String getLocalBuildId(Context ctx) {
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) return "";
        return cfg.optString("build_id", "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = "unknown";
            String raw = "PPLHP|" + aid + "|" + Build.BOARD + "|" + Build.BRAND + "|"
                    + Build.DEVICE + "|" + Build.MODEL + "|" + Build.HARDWARE;
            byte[] dig = sha256(raw.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder("LHP-");
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, "%02X", dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return "LHP-0000000000000000";
        }
    }

    private static String httpRequestDirect(String targetUrl, String method, String jsonBody) throws Exception {
        URL url = new URL(targetUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection(java.net.Proxy.NO_PROXY);
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(7000);
        conn.setReadTimeout(9000);
        conn.setRequestMethod(method);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "PPLHP-Client/1.0");
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes("UTF-8"));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return "{\"ok\":false,\"error\":\"HTTP " + code + "\"}";
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        return new String(resp, "UTF-8");
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        if (!verify(ctx)) {
            out.code = "SEC_FAIL";
            out.error = "Integrity protection triggered. Reinstall official APK.";
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = "VAULT_FAIL";
            out.error = "Security vault locked.";
            return out;
        }
        String u1 = cfg.optString("u1", "");
        String u2 = cfg.optString("u2", "");
        String path = cfg.optString("p_v", "");
        if (path.isEmpty() || (u1.isEmpty() && u2.isEmpty())) {
            out.code = "CFG_ERR";
            out.error = "Configuration unavailable.";
            return out;
        }

        String appVer = "1.0";
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (pi != null && pi.versionName != null) appVer = pi.versionName;
        } catch (Throwable ignored) {}

        JSONObject body = new JSONObject();
        try {
            body.put("license_key", licenseKey == null ? "" : licenseKey.trim().toUpperCase(Locale.US));
            body.put("device_id", getDeviceId(ctx));
            body.put("game_id", gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put("device_model", (Build.MANUFACTURER + " " + Build.MODEL).trim());
            body.put("app_version", appVer);
        } catch (Throwable ignored) {}

        String rawResp = null;
        String lastErr = "";
        String[] bases = {u1, u2};
        for (String base : bases) {
            if (base == null || base.isEmpty()) continue;
            try {
                rawResp = httpRequestDirect(base + path, "POST", body.toString());
                if (rawResp != null && rawResp.trim().startsWith("{")) break;
            } catch (Throwable e) {
                lastErr = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
        }

        if (rawResp == null || rawResp.trim().isEmpty()) {
            out.code = "NET_ERR";
            out.error = "Unable to connect to license server. Check internet connection.";
            return out;
        }

        try {
            JSONObject obj = new JSONObject(rawResp);
            out.ok = obj.optBoolean("ok", false) && obj.optBoolean("valid", false);
            out.code = obj.optString("code", out.ok ? "OK" : "DENIED");
            out.error = obj.optString("error", "");
            out.licenseKey = obj.optString("license_key", licenseKey == null ? "" : licenseKey.trim().toUpperCase(Locale.US));
            out.maxDevices = obj.optInt("max_devices", 1);
            out.devicesUsed = obj.optInt("devices_used", 0);
            out.expiresAt = obj.optLong("expires_at", 0L);
            out.note = obj.optString("note", "");
            JSONArray ag = obj.optJSONArray("allowed_games");
            if (ag != null) {
                out.allowedGames = new String[ag.length()];
                StringBuilder csv = new StringBuilder();
                for (int i = 0; i < ag.length(); i++) {
                    String g = ag.optString(i, "");
                    out.allowedGames[i] = g;
                    if (i > 0) csv.append(",");
                    csv.append(g);
                }
                out.allowedGamesCsv = csv.toString();
            }
            JSONArray gamesArr = obj.optJSONArray("games");
            if (gamesArr != null) {
                out.gamesJson = gamesArr.toString();
            }
        } catch (Throwable e) {
            out.ok = false;
            out.code = "PARSE_ERR";
            out.error = "Invalid server response.";
        }
        return out;
    }

    public static String fetchGamesAndConfigFromServer(Context ctx) {
        if (!verify(ctx)) return null;
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) return null;
        String u1 = cfg.optString("u1", "");
        String u2 = cfg.optString("u2", "");
        String path = cfg.optString("p_g", "");
        if (path.isEmpty()) return null;
        for (String base : new String[]{u1, u2}) {
            if (base == null || base.isEmpty()) continue;
            try {
                String raw = httpRequestDirect(base + path, "GET", null);
                JSONObject obj = new JSONObject(raw);
                if (obj.optBoolean("ok", false)) return raw;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray("games");
            if (arr != null && arr.length() > 0) return arr.toString();
        } catch (Throwable ignored) {}
        return null;
    }
}
