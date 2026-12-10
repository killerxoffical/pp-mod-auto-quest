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
    private static final int ADMIN_MODE_FLAG = 0;

    public static boolean isAdminBuild() {
        return ADMIN_MODE_FLAG == 1;
    }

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
        public String appUpdateJson = "";
        public String adminTelegram = "";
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

        try (BufferedReader br = new BufferedReader(new FileReader("/proc/self/status"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("TracerPid:")) {
                    String val = line.substring("TracerPid:".length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader("/proc/self/maps"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains("frida")
                        || low.contains("gum-js-loop")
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

        return false;
    }

    private static volatile long sLastHookScanMs = 0L;
    private static volatile boolean sHookDetected = false;

    public static boolean verify(Context ctx) {
        if (ctx == null) return false;
        try {
            if (sVerifiedOk) {
                ApplicationInfo aiFast = ctx.getApplicationInfo();
                if (aiFast == null || (aiFast.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) return false;
                if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) return false;
                if (sHookDetected) return false;
                long now = System.currentTimeMillis();
                if (now - sLastHookScanMs > 15000L) {
                    sLastHookScanMs = now;
                    final Context c = ctx.getApplicationContext();
                    new Thread(() -> {
                        if (detectHookFrameworks(c)) sHookDetected = true;
                    }).start();
                }
                return true;
            }
            return verifySyncLocked(ctx);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static synchronized boolean verifySyncLocked(Context ctx) {
        try {
            if (sVerifiedOk) return !sHookDetected;
            Context appCtx = ctx.getApplicationContext();
            if (appCtx == null) return false;
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), "UTF-8");
            if (!expectedPkg.equals(ctx.getPackageName())) {
                return false;
            }

            // Layer 8: Anti-Debug & Runtime Shield (no false-positive kill on MT Manager / VPN)
            ApplicationInfo ai = ctx.getApplicationInfo();
            if (ai == null || (ai.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                return false;
            }
            if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) {
                return false;
            }
            if (detectHookFrameworks(ctx)) {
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

    private static volatile String sCachedDeviceId = null;

    private static String normalizeHwVal(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.isEmpty()) return "";
        String tl = t.toLowerCase(Locale.US);
        if ("unknown".equals(tl) || "null".equals(tl) || "none".equals(tl)
                || "0".equals(tl) || "0000000000000000".equals(tl)
                || "0123456789abcdef".equals(tl) || "0000000000".equals(tl)
                || "emulated".equals(tl) || "localhost".equals(tl)) {
            return "";
        }
        return t;
    }

    private static String getSysProp(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method m = sp.getMethod("get", String.class, String.class);
            Object r = m.invoke(null, key, "");
            return r == null ? "" : normalizeHwVal(String.valueOf(r));
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String readFirstLineSafe(String path) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(path));
            String line = br.readLine();
            return line == null ? "" : normalizeHwVal(line);
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (br != null) {
                try { br.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private static String readCpuSerialSafe() {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader("/proc/cpuinfo"));
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.startsWith("serial")) {
                    int idx = line.indexOf(':');
                    if (idx >= 0) {
                        String val = normalizeHwVal(line.substring(idx + 1));
                        if (!val.isEmpty()) return val;
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (br != null) {
                try { br.close(); } catch (Throwable ignored) {}
            }
        }
        return "";
    }

    private static String getWidevineIdHex() {
        android.media.MediaDrm drm = null;
        try {
            java.util.UUID wvUuid = new java.util.UUID(-0x121074568629b532L, -0x5c37d8232ae2de13L);
            drm = new android.media.MediaDrm(wvUuid);
            byte[] raw = drm.getPropertyByteArray(android.media.MediaDrm.PROPERTY_DEVICE_UNIQUE_ID);
            if (raw != null && raw.length >= 4) {
                StringBuilder sb = new StringBuilder(raw.length * 2);
                boolean anyNonZero = false;
                for (byte b : raw) {
                    if (b != 0) anyNonZero = true;
                    sb.append(String.format(Locale.US, "%02x", b & 0xff));
                }
                if (anyNonZero) return sb.toString();
            }
        } catch (Throwable ignored) {
        } finally {
            if (drm != null) {
                try {
                    if (Build.VERSION.SDK_INT >= 28) drm.close();
                    else drm.release();
                } catch (Throwable ignored) {}
            }
        }
        return "";
    }

    private static String collectRootHwSignals() {
        Process p = null;
        try {
            String cmd = "getprop ro.boot.serialno; echo '---'; "
                    + "getprop ro.serialno; echo '---'; "
                    + "cat /sys/devices/soc0/serial_number 2>/dev/null; echo '---'; "
                    + "cat /sys/block/mmcblk0/device/cid 2>/dev/null; echo '---'; "
                    + "grep -o 'name=\"userkey\" value=\"[^\"]*\"' /data/system/users/0/settings_ssaid.xml 2>/dev/null | head -n 1; echo '---'; "
                    + "cat /data/local/tmp/.pp_lhp_hw_anchor 2>/dev/null";
            p = Runtime.getRuntime().exec(new String[] { "su", "-c", cmd });
            final Process proc = p;
            final StringBuilder sb = new StringBuilder();
            Thread t = new Thread(() -> {
                BufferedReader br = null;
                try {
                    br = new BufferedReader(new java.io.InputStreamReader(proc.getInputStream()));
                    String ln;
                    while ((ln = br.readLine()) != null) {
                        sb.append(ln).append('\n');
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (br != null) { try { br.close(); } catch (Throwable ignored) {} }
                }
            });
            t.start();
            t.join(1500L);
            if (t.isAlive()) {
                try { proc.destroy(); } catch (Throwable ignored) {}
                return "";
            }
            String out = sb.toString();
            String[] parts = out.split("---", -1);
            String s0 = parts.length > 0 ? normalizeHwVal(parts[0]) : "";
            String s1 = parts.length > 1 ? normalizeHwVal(parts[1]) : "";
            String soc = parts.length > 2 ? normalizeHwVal(parts[2]) : "";
            String cid = parts.length > 3 ? normalizeHwVal(parts[3]) : "";
            String ukeyRaw = parts.length > 4 ? parts[4].trim() : "";
            String ukey = "";
            if (ukeyRaw.contains("value=\"")) {
                int a = ukeyRaw.indexOf("value=\"") + 7;
                int b = ukeyRaw.indexOf('"', a);
                if (b > a) ukey = normalizeHwVal(ukeyRaw.substring(a, b));
            }
            String anchor = parts.length > 5 ? normalizeHwVal(parts[5]) : "";
            String combined = s0 + "|" + s1 + "|" + soc + "|" + cid + "|" + ukey;
            if (!s0.isEmpty() || !s1.isEmpty() || !soc.isEmpty() || !cid.isEmpty() || !ukey.isEmpty()) {
                return combined;
            }
            if (!anchor.isEmpty()) {
                return "ANC:" + anchor;
            }
            String newAnchor = java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.US);
            try {
                Process pW = Runtime.getRuntime().exec(new String[] {
                        "su", "-c", "printf '%s' '" + newAnchor + "' > /data/local/tmp/.pp_lhp_hw_anchor && chmod 644 /data/local/tmp/.pp_lhp_hw_anchor"
                });
                pW.waitFor();
            } catch (Throwable ignored) {}
            return "ANC:" + newAnchor;
        } catch (Throwable ignored) {
            return "";
        } finally {
            if (p != null) {
                try { p.destroy(); } catch (Throwable ignored) {}
            }
        }
    }

    public static boolean needsAsyncDeviceResolve(Context ctx) {
        if (sCachedDeviceId != null) return false;
        String wv = getWidevineIdHex();
        String sBoot = getSysProp("ro.boot.serialno");
        String sNo = getSysProp("ro.serialno");
        String soc = readFirstLineSafe("/sys/devices/soc0/serial_number");
        String cid = readFirstLineSafe("/sys/block/mmcblk0/device/cid");
        String cpuS = readCpuSerialSafe();
        String anc = readFirstLineSafe("/data/local/tmp/.pp_lhp_hw_anchor");
        return wv.isEmpty() && sBoot.isEmpty() && sNo.isEmpty() && soc.isEmpty() && cid.isEmpty() && cpuS.isEmpty() && anc.isEmpty();
    }

    @SuppressLint("HardwareIds")
    public static String getLegacyDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = "unknown";
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = "PPLHP2|" + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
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

    public static String getDeviceId(Context ctx) {
        if (sCachedDeviceId != null) return sCachedDeviceId;
        try {
            String wv = getWidevineIdHex();
            String sBoot = getSysProp("ro.boot.serialno");
            String sNo = getSysProp("ro.serialno");
            String vb = getSysProp("ro.boot.vbmeta.digest");
            String soc = readFirstLineSafe("/sys/devices/soc0/serial_number");
            String cid = readFirstLineSafe("/sys/block/mmcblk0/device/cid");
            String ufs = readFirstLineSafe("/sys/block/sda/device/unit_serial_number");
            String cpuS = readCpuSerialSafe();
            String anc = readFirstLineSafe("/data/local/tmp/.pp_lhp_hw_anchor");

            boolean hasPermUnpriv = !wv.isEmpty() || !sBoot.isEmpty() || !sNo.isEmpty()
                    || !soc.isEmpty() || !cid.isEmpty() || !ufs.isEmpty() || !cpuS.isEmpty() || !anc.isEmpty();

            String rootHw = "";
            if (!hasPermUnpriv && android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
                rootHw = collectRootHwSignals();
            }

            boolean hasPermAny = hasPermUnpriv || !rootHw.isEmpty();
            if (!hasPermAny) {
                String fallback = getLegacyDeviceId(ctx);
                if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
                    sCachedDeviceId = fallback;
                }
                return fallback;
            }

            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = "PPLHP3|" + wv + "|" + sBoot + "|" + sNo + "|" + vb + "|"
                    + soc + "|" + cid + "|" + ufs + "|" + cpuS + "|" + anc + "|" + rootHw + "|"
                    + Build.BOOTLOADER + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|"
                    + Build.BOARD + "|" + Build.HARDWARE + "|" + Build.BRAND + "|"
                    + Build.DEVICE + "|" + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder("LHP-");
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, "%02X", dig[i] & 0xff));
            }
            String outId = sb.toString();
            sCachedDeviceId = outId;
            return outId;
        } catch (Throwable t) {
            return getLegacyDeviceId(ctx);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance("SHA-256");
            kd.update("SEAL_V2|".getBytes("UTF-8"));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes("UTF-8"));
            byte[] keyBytes = kd.digest();

            String payload = "LHP|" + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
            byte[] tag = mac.doFinal(payload.getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, "%02x", b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE);
        String em = sp.getString("acc_email", "");
        String uid = sp.getString("acc_uid", "");
        String cleanGl = glJson == null ? "{}" : glJson;
        boolean allowReset = sp.getBoolean("acc_allow_reset", false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString("acc_game_licenses_json", cleanGl)
                .putString("acc_seal", seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? "{}" : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE).edit()
                .putString("acc_email", cleanEm)
                .putString("acc_uid", cleanUid)
                .putString("acc_game_licenses_json", cleanGl)
                .putBoolean("acc_allow_reset", allowReset)
                .putString("acc_seal", seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE);
        String em = sp.getString("acc_email", "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString("acc_uid", "");
        String glJson = sp.getString("acc_game_licenses_json", "");
        boolean allowReset = sp.getBoolean("acc_allow_reset", false);
        String storedSeal = sp.getString("acc_seal", "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes("UTF-8");
            byte[] b = expectedSeal.getBytes("UTF-8");
            if (!MessageDigest.isEqual(a, b)) {
                wipeTamperedAccountPrefs(sp);
                return false;
            }
            return true;
        } catch (Throwable ignored) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
    }

    private static void wipeTamperedAccountPrefs(android.content.SharedPreferences sp) {
        if (sp == null) return;
        sp.edit()
                .remove("acc_email")
                .remove("acc_uid")
                .remove("acc_name")
                .remove("acc_id_token")
                .remove("acc_refresh_token")
                .remove("acc_token_exp")
                .remove("acc_game_licenses_json")
                .remove("acc_allow_reset")
                .remove("acc_seal")
                .remove("license_key")
                .remove("verified_at")
                .apply();
    }

    public static boolean isDeviceResetAllowed(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verifySignedAccountPrefs(ctx)) return false;
        return hasAnySignedActiveLicense(ctx);
    }

    public static boolean hasAnySignedActiveLicense(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verifySignedAccountPrefs(ctx)) return false;
        try {
            String rawGl = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE)
                    .getString("acc_game_licenses_json", "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean("active", false)) {
                    long expAt = item.optLong("expires_at", 0L);
                    if (expAt == 0L || nowSec <= expAt) return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static boolean isSignedGameLicensed(Context ctx, String gameId) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verifySignedAccountPrefs(ctx) || gameId == null || gameId.trim().isEmpty()) return false;
        try {
            String rawGl = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE)
                    .getString("acc_game_licenses_json", "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean("active", false)) return false;
            long expAt = item.optLong("expires_at", 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + "/banned_devices/" + devId + ".json", tok), "GET", null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains("\"_http\"")) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean("banned", true)) {
                    String r = bObj.optString("reason", "").trim();
                    return r.isEmpty() ? "This device is permanently banned by Admin." : ("Device Banned: " + r);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static String httpRequestDirect(String targetUrl, String method, String jsonBody) throws Exception {
        URL url = new URL(targetUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection(java.net.Proxy.NO_PROXY);
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(7000);
        conn.setReadTimeout(9000);
        if ("PATCH".equalsIgnoreCase(method)) {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
        } else {
            conn.setRequestMethod(method);
        }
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
        if (is == null) return "{\"_http\":" + code + ",\"error\":\"HTTP " + code + "\"}";
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, "UTF-8").trim();
        if (code >= 400 && s.startsWith("{") && !s.contains("\"_http\"")) {
            s = "{\"_http\":" + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || "null".equals(t)) return out;
        try {
            if (t.startsWith("[")) {
                return new JSONArray(t);
            }
            if (t.startsWith("{")) {
                JSONObject obj = new JSONObject(t);
                java.util.Iterator<String> keys = obj.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    JSONObject g = obj.optJSONObject(k);
                    if (g != null) {
                        if (!g.has("id")) g.put("id", k);
                        out.put(g);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String appendAuth(String baseUrl, String idToken) {
        if (idToken == null || idToken.trim().isEmpty()) return baseUrl;
        try {
            String sep = baseUrl.contains("?") ? "&" : "?";
            return baseUrl + sep + "auth=" + java.net.URLEncoder.encode(idToken.trim(), "UTF-8");
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has("error")) {
                Object errObj = obj.get("error");
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString("message", "");
                    if (m.contains("EMAIL_EXISTS")) return "Email already exists. Switch to Sign In.";
                    if (m.contains("EMAIL_NOT_FOUND") || m.contains("INVALID_LOGIN_CREDENTIALS") || m.contains("INVALID_PASSWORD")) {
                        return "Invalid email or password.";
                    }
                    if (m.contains("WEAK_PASSWORD")) return "Password must be at least 6 characters.";
                    if (m.contains("INVALID_EMAIL")) return "Please enter a valid email address.";
                    if (m.contains("TOO_MANY_ATTEMPTS")) return "Too many attempts. Wait a minute and try again.";
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains("permission denied")) {
                        return "Firebase RTDB permission denied. Publish PP LHP RTDB rules in Firebase Console.";
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = "DEPRECATED";
        out.error = "Use account login & redeem.";
        return out;
    }

    public static int getAppVersionCodeSafe(Context ctx) {
        if (ctx == null) return 1;
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return (int) pi.getLongVersionCode();
            return pi.versionCode;
        } catch (Throwable ignored) {}
        return 1;
    }

    /**
     * Evaluates app_update & games JSON against the running build.
     * Returns null when allowed, or:
     *   [0] = "MAINT" | "UPDATE"
     *   [1] = message / version summary
     *   [2] = release notes (for UPDATE)
     *   [3] = download url (for UPDATE)
     */
    public static String[] checkRealtimeOtaEnforcement(Context ctx, String appUpdateJson, String gamesJson) {
        if (ctx == null || isAdminBuild()) return null;
        int myVer = getAppVersionCodeSafe(ctx);
        String localBid = getLocalBuildId(ctx);
        if (appUpdateJson != null && appUpdateJson.trim().startsWith("{")) {
            try {
                JSONObject au = new JSONObject(appUpdateJson);
                if (au.optBoolean("maintenance_mode", false)) {
                    String msg = au.optString("maintenance_message", "").trim();
                    if (msg.isEmpty()) msg = "App is currently under maintenance. Please try again shortly.";
                    return new String[] { "MAINT", msg, "", "" };
                }
                int latestVer = au.optInt("latest_version_code", 1);
                int minReq = au.optInt("min_required_version_code", 1);
                boolean forceUpd = au.optBoolean("is_force_update", true);
                String latestBid = au.optString("latest_build_id", "").trim();
                String verName = au.optString("latest_version_name", "2.0").trim();
                String notes = au.optString("release_notes", "").trim();
                String dlUrl = au.optString("download_url", "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { "UPDATE", "v" + verName + " (Build " + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean("enabled", true);
                    int minV = g.optInt("min_version_code", 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString("title", "Game");
                        return new String[] { "UPDATE", title + " requires Build " + minV + "+", "", "" };
                    }
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }

    public static String fetchGamesAndConfigFromServer(Context ctx) {
        if (!verify(ctx)) return null;
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) return null;
        String fbDb = cfg.optString("fb_db", "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + "/games.json", tok), "GET", null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + "/app_update.json", tok), "GET", null);
            JSONObject wrap = new JSONObject();
            wrap.put("ok", true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put("games", arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains("\"_http\"")) {
                wrap.put("app_update", new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has("app_update")) return wrap.toString();
        } catch (Throwable ignored) {}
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

    public static final class GameLicInfo {
        public String gameId = "";
        public String key = "";
        public long expiresAt = 0L;
        public int durationDays = 0;
        public boolean active = false;
        public boolean isExpired = false;
    }

    public static final class AccountResult {
        public boolean ok = false;
        public String code = "";
        public String error = "";
        public String email = "";
        public String uid = "";
        public String displayName = "";
        public String idToken = "";
        public String refreshToken = "";
        public long tokenExpiresAt = 0L;
        public String boundDeviceId = "";
        public String gamesJson = "";
        public String appUpdateJson = "";
        public String adminTelegram = "";
        public String redeemedGame = "";
        public String redeemedTitle = "";
        public int redeemedDays = 0;
        public long redeemedExpiresAt = 0L;
        public long serverTime = 0L;
        public boolean allowReset = false;
        public HashMap<String, GameLicInfo> gameLicenses = new HashMap<>();
    }

    private static String ensureFreshIdToken(Context ctx) {
        try {
            android.content.SharedPreferences sp = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE);
            String tok = sp.getString("acc_id_token", "");
            String ref = sp.getString("acc_refresh_token", "");
            long expAt = sp.getLong("acc_token_exp", 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString("fb_tok", "");
            String fbKey = cfg.optString("fb_key", "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put("grant_type", "refresh_token");
            body.put("refresh_token", ref);
            String raw = httpRequestDirect(fbTok + "?key=" + fbKey, "POST", body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString("id_token", "");
            String newRef = r.optString("refresh_token", ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString("expires_in", "3600")); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString("acc_id_token", newId)
                        .putString("acc_refresh_token", newRef)
                        .putLong("acc_token_exp", now + expIn)
                        .apply();
                return newId;
            }
            return tok == null ? "" : tok;
        } catch (Throwable ignored) {}
        return "";
    }

    private static String getAppVerSafe(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (pi != null && pi.versionName != null) return pi.versionName;
        } catch (Throwable ignored) {}
        return "2.0";
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString("email", out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString("uid", out.uid);
        out.displayName = userObj.optString("display_name", out.displayName);
        out.boundDeviceId = userObj.optString("bound_device_id", out.boundDeviceId);
        out.allowReset = userObj.optBoolean("allow_reset", false);
        JSONObject gl = userObj.optJSONObject("game_licenses");
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString("game_id", gid).toLowerCase(Locale.US);
                info.key = item.optString("key", "");
                info.expiresAt = item.optLong("expires_at", 0L);
                info.durationDays = item.optInt("duration_days", 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean("active", true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + "/games.json", tok), "GET", null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + "/app_update.json", tok), "GET", null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains("\"_http\"")) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString("admin_telegram", "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = "SEC_FAIL";
            out.error = "Integrity protection triggered.";
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = "VAULT_FAIL";
            out.error = "Security vault locked.";
            return out;
        }
        String fbAuth = cfg.optString("fb_auth", "");
        String fbKey = cfg.optString("fb_key", "");
        String fbDb = cfg.optString("fb_db", "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = "CFG_ERR";
            out.error = "Firebase configuration missing.";
            return out;
        }

        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty() && cleanEmail.contains("@")) {
            cleanName = cleanEmail.substring(0, cleanEmail.indexOf('@'));
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        String devModel = (Build.MANUFACTURER + " " + Build.MODEL).trim();
        String appVer = getAppVerSafe(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String ep = "signup".equals(mode) ? "/accounts:signUp?key=" : "/accounts:signInWithPassword?key=";
            JSONObject authBody = new JSONObject();
            authBody.put("email", cleanEmail);
            authBody.put("password", password == null ? "" : password);
            authBody.put("returnSecureToken", true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, "POST", authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString("localId", "");
            String idTok = authRes.optString("idToken", "");
            String refTok = authRes.optString("refreshToken", "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString("expiresIn", "3600")); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = "AUTH_ERR";
                out.error = extractFirebaseError(authRaw, "Authentication failed.");
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString("email", cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, idTok);
            }
            if (devBanErr != null) {
                out.code = "DEVICE_BANNED";
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + "/users/" + uid + ".json", idTok);
            String curRaw = httpRequestDirect(userUrl, "GET", null);
            if (curRaw != null && curRaw.contains("\"_http\"")) {
                out.code = "RTDB_ERR";
                out.error = extractFirebaseError(curRaw, "Unable to access user database.");
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || "null".equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put("uid", uid);
                newUser.put("email", out.email);
                newUser.put("display_name", cleanName);
                newUser.put("bound_device_id", devId);
                newUser.put("device_model", devModel);
                newUser.put("app_version", appVer);
                newUser.put("active", true);
                newUser.put("banned", false);
                newUser.put("ban_reason", "");
                newUser.put("allow_reset", false);
                newUser.put("created_at", nowSec);
                newUser.put("last_login", nowSec);
                newUser.put("game_licenses", new JSONObject());
                String putRaw = httpRequestDirect(userUrl, "PUT", newUser.toString());
                if (putRaw != null && putRaw.contains("\"_http\"")) {
                    out.code = "RTDB_WRITE_ERR";
                    out.error = extractFirebaseError(putRaw, "Failed to save device binding.");
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean("active", true) || uObj.optBoolean("banned", false)) {
                    String br = uObj.optString("ban_reason", "").trim();
                    out.code = "ACCOUNT_BANNED";
                    out.error = br.isEmpty() ? "This account has been banned/disabled by Admin." : ("Account Banned: " + br);
                    return out;
                }
                String boundId = uObj.optString("bound_device_id", "").trim();
                boolean matchesPerm = !boundId.isEmpty() && boundId.equals(devId);
                boolean matchesLegacy = !boundId.isEmpty() && !legacyDevId.isEmpty() && boundId.equals(legacyDevId);
                if (!boundId.isEmpty() && !matchesPerm && !matchesLegacy) {
                    String prevModel = uObj.optString("device_model", boundId);
                    out.code = "ACCOUNT_DEVICE_LOCKED";
                    out.boundDeviceId = boundId;
                    out.error = "Account locked to another device (" + prevModel + "). Multi-device login is not allowed. Contact admin to unbind.";
                    return out;
                }
                if (boundId.isEmpty() || matchesLegacy) {
                    httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/bound_device_id.json", idTok), "PUT", "\"" + devId + "\"");
                    if (matchesLegacy && !legacyDevId.equals(devId)) {
                        httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/legacy_device_id.json", idTok), "PUT", JSONObject.quote(legacyDevId));
                    }
                }
                httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/device_model.json", idTok), "PUT", JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/app_version.json", idTok), "PUT", JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/last_login.json", idTok), "PUT", String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/email.json", idTok), "PUT", JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = "OK";
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = "NET_ERR";
            out.error = "Unable to connect to Firebase. Check internet connection.";
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, "login", "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, "signup", name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = "SEC_FAIL";
            out.error = "Integrity protection triggered.";
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = "VAULT_FAIL";
            out.error = "Security vault locked.";
            return out;
        }
        String fbDb = cfg.optString("fb_db", "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE);
        String uid = sp.getString("acc_uid", "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = "NOT_LOGGED_IN";
            out.error = "Please sign in again.";
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + "/users/" + uid + ".json", tok), "GET", null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = "NET_ERR";
                out.error = "Network unavailable.";
                return out;
            }
            if (raw.contains("\"_http\"")) {
                if (raw.contains("\"_http\":401")) {
                    out.code = "AUTH_EXPIRED";
                    out.error = "Session expired or database rules denied.";
                } else {
                    out.code = "NET_ERR";
                    out.error = extractFirebaseError(raw, "Server check failed.");
                }
                return out;
            }
            if ("null".equals(raw.trim())) {
                out.code = "ACCOUNT_NOT_FOUND";
                out.error = "Account record removed by Admin.";
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = "DEVICE_BANNED";
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean("active", true) || uObj.optBoolean("banned", false)) {
                String br = uObj.optString("ban_reason", "").trim();
                out.code = "ACCOUNT_BANNED";
                out.error = br.isEmpty() ? "This account is banned/disabled by Admin." : ("Account Banned: " + br);
                return out;
            }
            String bound = uObj.optString("bound_device_id", "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/bound_device_id.json", tok), "PUT", "\"" + devId + "\"");
                httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/legacy_device_id.json", tok), "PUT", JSONObject.quote(legacyDevId));
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = "ACCOUNT_DEVICE_LOCKED";
                out.error = bound.isEmpty() ? "Device unbound. Please sign in again." : "Account is bound to another device. Contact Admin to unbind.";
                return out;
            }
            out.uid = uid;
            out.email = sp.getString("acc_email", "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = "OK";
            return out;
        } catch (Throwable t) {
            out.code = "NET_ERR";
            out.error = "Unable to sync with Firebase.";
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = "SEC_FAIL";
            out.error = "Integrity protection triggered.";
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = "VAULT_FAIL";
            out.error = "Security vault locked.";
            return out;
        }
        String fbDb = cfg.optString("fb_db", "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll("[^A-Z0-9_-]", "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = "KEY_REQUIRED";
            out.error = "Please enter a valid redeem key.";
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE);
        String uid = sp.getString("acc_uid", "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = "NOT_LOGGED_IN";
            out.error = "Please sign in first.";
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + "/users/" + uid + ".json", tok), "GET", null);
            if (uRaw == null || "null".equals(uRaw.trim()) || uRaw.contains("\"_http\"")) {
                out.code = "ACCOUNT_INVALID";
                out.error = extractFirebaseError(uRaw, "Account check failed. Sign in again.");
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = "DEVICE_BANNED";
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean("active", true) || uObj.optBoolean("banned", false)) {
                String br = uObj.optString("ban_reason", "").trim();
                out.code = "ACCOUNT_BANNED";
                out.error = br.isEmpty() ? "This account is banned/disabled." : ("Account Banned: " + br);
                return out;
            }
            String bound = uObj.optString("bound_device_id", "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/bound_device_id.json", tok), "PUT", "\"" + devId + "\"");
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = "ACCOUNT_DEVICE_LOCKED";
                out.error = "Account is locked to another device.";
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + "/licenses/" + cleanKey + ".json", tok), "GET", null);
            if (kRaw == null || "null".equals(kRaw.trim())) {
                out.code = "KEY_NOT_FOUND";
                out.error = "Redeem code not found. Check code or contact Admin.";
                return out;
            }
            if (kRaw.contains("\"_http\"")) {
                out.code = "RTDB_ERR";
                out.error = extractFirebaseError(kRaw, "Failed to verify code.");
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean("active", true)) {
                out.code = "KEY_REVOKED";
                out.error = "This redeem code has been disabled.";
                return out;
            }
            int maxDev = Math.max(1, lic.optInt("max_devices", 1));
            JSONObject usedMap = lic.optJSONObject("used_devices");
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString("redeemed_device", "").trim();
            if (usedMap.length() == 0 && lic.optBoolean("redeemed", false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put("device_id", legacyDev);
                leg.put("uid", lic.optString("redeemed_by", ""));
                leg.put("email", lic.optString("redeemed_email", ""));
                leg.put("redeemed_at", lic.optLong("redeemed_at", 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId) || (!legacyDevId.isEmpty() && usedMap.has(legacyDevId))) {
                out.code = "KEY_ALREADY_USED_DEVICE";
                out.error = "This license key is already activated on this device.";
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt("used_count", 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean("redeemed", false))) {
                out.code = "KEY_ALREADY_REDEEMED";
                out.error = "This key has reached its maximum device limit (" + curUsedCnt + "/" + maxDev + " devices).";
                return out;
            }
            String licGame = lic.optString("game_id", "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray("allowed_games");
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || "all".equals(licGame) || "*".equals(licGame)) {
                out.code = "MULTI_GAME_DISABLED";
                out.error = "Global 'All Games' keys are disabled. Only per-product keys are valid.";
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = "GAME_MISMATCH";
                out.error = "This key is for '" + licGame + "', not '" + targetGid + "'.";
                return out;
            }

            int durDays = lic.optInt("duration_days", 0);
            long licExpiresAt = lic.optLong("expires_at", 0L);
            long firstRedeemedAt = lic.optLong("first_redeemed_at", 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = "KEY_EXPIRED";
                out.error = "This license key has already expired.";
                return out;
            }
            JSONObject curGl = uObj.optJSONObject("game_licenses");
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong("expires_at", 0L);
            }
            long newExp = 0L;
            if (durDays > 0) {
                if (licExpiresAt > 0L) {
                    // Key was previously activated & reset: keep remaining validity intact (do not extend)
                    newExp = licExpiresAt;
                } else {
                    long baseTs = (curExp > nowSec) ? curExp : nowSec;
                    newExp = baseTs + ((long) durDays * 86400L);
                }
            }

            JSONObject entry = new JSONObject();
            entry.put("game_id", licGame);
            entry.put("expires_at", newExp);
            entry.put("duration_days", durDays);
            entry.put("key", cleanKey);
            entry.put("redeemed_at", nowSec);
            entry.put("active", true);
            String pUser = httpRequestDirect(appendAuth(fbDb + "/users/" + uid + "/game_licenses/" + licGame + ".json", tok), "PUT", entry.toString());
            if (pUser != null && pUser.contains("\"_http\"")) {
                out.code = "REDEEM_FAIL";
                out.error = extractFirebaseError(pUser, "Failed to activate game on account.");
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put("device_id", devId);
            devRec.put("uid", uid);
            devRec.put("email", uObj.optString("email", email));
            devRec.put("redeemed_at", nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put("used_devices", usedMap);
            licPatch.put("used_count", newUsedCnt);
            licPatch.put("max_devices", maxDev);
            licPatch.put("redeemed", newUsedCnt >= maxDev);
            licPatch.put("redeemed_by", uid);
            licPatch.put("redeemed_email", uObj.optString("email", email));
            licPatch.put("redeemed_device", devId);
            licPatch.put("redeemed_at", nowSec);
            if (firstRedeemedAt == 0L) licPatch.put("first_redeemed_at", nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put("expires_at", newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + "/licenses/" + cleanKey + ".json", tok), "PATCH", licPatch.toString());
            if (pLic != null && pLic.contains("\"_http\"")) {
                out.code = "REDEEM_FAIL";
                out.error = extractFirebaseError(pLic, "Failed to mark key redeemed.");
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + "/users/" + uid + ".json", tok), "GET", null);
            out.uid = uid;
            out.email = uObj.optString("email", email);
            out.idToken = tok;
            out.serverTime = nowSec;
            out.redeemedGame = licGame;
            out.redeemedTitle = licGame;
            out.redeemedDays = durDays;
            out.redeemedExpiresAt = newExp;
            if (freshU != null && freshU.trim().startsWith("{")) {
                populateUserLicenses(out, new JSONObject(freshU));
            }
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = "OK";
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = "NET_ERR";
            out.error = "Unable to redeem key. Check internet connection.";
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put("bkash", "01647712206");
            out.put("nagad", "01647712206");
            out.put("rocket", "01647712206");
            String raw = httpRequestDirect("https://firestore.googleapis.com/v1/projects/ppmod1/databases/(default)/documents/config/app", "GET", null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject("fields");
                if (fields != null) {
                    for (String k : new String[]{"bkash", "nagad", "rocket"}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString("stringValue", "").trim();
                            if (!v.isEmpty()) out.put(k, v);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    public static JSONObject purchaseKeyWithGateway(Context ctx, String email, String gameId, int durationDays, String method, String trxId) {
        JSONObject out = new JSONObject();
        try {
            if (!verify(ctx)) {
                out.put("ok", false);
                out.put("error", "Integrity verification failed.");
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences("pp_lhp_lic", Context.MODE_PRIVATE);
            String uid = sp.getString("acc_uid", "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put("email", email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put("uid", uid);
            body.put("device_id", getDeviceId(ctx));
            body.put("game_id", gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put("duration_days", durationDays);
            body.put("method", method == null ? "bKash" : method.trim());
            body.put("trx_id", trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect("https://pp-mod-auto-quest.onrender.com/api/lhp/buy-key", "POST", body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put("ok", false);
            out.put("error", "Invalid server response.");
        } catch (Throwable t) {
            try {
                out.put("ok", false);
                out.put("error", "Unable to reach payment gateway server. Please try again.");
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
