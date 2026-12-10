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
    private static final byte XOR_MASK = (byte) -103;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{87,115,-57,113,-8,-41,118,102,-62,-114,-127,62,113,11,-128,50,50,-71,68,99,-105,-100,94,99,18,-53,-123,10,-27,25,125,90};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{-86,-53,-10,3,72,83,-77,84,71,93,12,-56,-1,32,117,-13,-127,45,71,-8,119,-121,69,-4,23,43,44,103,22,72,78,-88};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{77,60,68,5,74,64,103,100,-4,-9,-122,41,96,-107,-1,-54,5,-32,-95,68,74,-15,-100,58,127,-118,24,-98,67,-60,90,-122};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{-6,-49,-54,-128,-59,-52,-19,-83,-66,-85,-84,-113,-99,-100,-114,96,39,113,115,115,76,66};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-119,31,-76,48,-55,37,-128,-76,86,19,113,-86,-30,15,103,-55,49,-34,103,35,46,52,21,74};
    private static final int ADMIN_MODE_FLAG = 1;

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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{16,42,-64,-115,-115,-21,-53}, 67)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{2,12,-27,-46,-48,-73,-103,81,90,52,16,-2,-46,-91,-127,58,75,63,29}, 67));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{110,94,41,22,-19,-59,-75,-112,103,29,51,3,-29,-52}, 28));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-58,-71,-104,123,4,57,26,-24,-34,-68,-84,108,81,53}, 174));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{30,-31,-64,-93,-127,63,64,61,1,-11,-43,-125,-123,122,92}, 118));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{37,-40,-1,-102,-74,88,117,9,61,-35}, 109));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{32,-45,-14,-107,-73,92,114,19,47,39,-57}, 104));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{87,-73,-109,-19,-46,47,16,17,111}, 102), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{-17,-49,-25,-102,104,68,51,74,-30,-52,-91,-110,-112,119,89,114,3,-22,-42,-85,-110,114,27,12,3,-3,-62,-75,-117,76,95,37,15,-19,-52}, 139),
                com.pp.gossiphub.Guard.d(new byte[]{-36,-78,-40,103,91,49,4,-65,-47,-95,-118,127,67,34,14,-89,-48,-73,-119,118,65,39,76,-39,-48,-48,-83,-104,120,115,63,21,-24,-46,-92,-122}, 184),
                com.pp.gossiphub.Guard.d(new byte[]{-69,-104,123,27,39,18,-25,-61,-71,-124,32,94,57,9,-7,-35,-70,-122,114,64,106,46,-47}, 216),
                com.pp.gossiphub.Guard.d(new byte[]{-65,-102,58,84,59,5,-8,-38,-84,-61,96,88,58,6,-5,-62,-94,-53,104,80,50,5,-82,-4,-47,-81,-103,53,119,56,17,-7}, 214),
                com.pp.gossiphub.Guard.d(new byte[]{44,1,-32,-126,-72,-99,96,78,51,72,-10,-59,-83,-122,105,79,80,53,83,-49,-38,-76,-99,80,88,57,30}, 79),
                com.pp.gossiphub.Guard.d(new byte[]{85,47,47,80,-2,-35,-75,-125,112,93,121,6,-4,-38,-74,-36,65,89,33,11}, 33)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{120,6,-25,-37,-80,-35,98,85,35,8,-94,-33,-65,-117,125,93,52}, 87)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-12,-51,-65,-98,121,73,10,16,-4,-115}, 160))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{58,-1,-51,-88,-113,123,120,46,2,-65}, 110).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-117,-77,-112,110,67,16,45,24,-16,-35,-11,-108,121,71,37}, 164)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-2,-59,-65,-111,117}, 152))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{29,-20,-43,-6,-100,102,25,63,29,-2,-64}, 122))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{94,53,11,-16,-57,-91}, 38))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{67,61,29,-29,-40,-81,-115}, 47))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{33,7,-6,-47,-81,-84,-101,121}, 68))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{90,60,22,-32,-57,-77,-125,123,92,44,24,-18}, 54))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{83,55,31,-17,-38,-76,-99,112,88,57,30}, 63))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{116,94,52,5,-3,-35,-73}, 24))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{44,-52,-15,-5,-51}, 121));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-64,-77,-84,-101,105,79,116,12,-73,-36,-74,-126}, 161));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{9,47,-36,-108,-32}, 92)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-30,-49,-47,-72,-108,123,21,48,10,-9,-39}, 129));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-28,-98,-76,57,1,103,71}, 183));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{60,-36,-31,-21,-35}, 105)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-4,-122,-84,33,25,127,95}, 175));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{47,-64,-29,-61}, 98).getBytes(com.pp.gossiphub.Guard.d(new byte[]{43,-55,-6,-10,-62}, 126)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-25,-93,-116,111,120,2,40,-70,-110,-16}, 175));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{87,83,60,31,-56,-14,-104,-54,34,0}, 31)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{4,33,-48,-115,-126,-94,-68,49,109,23,56,-55,-116,-120,-106,114,81,61,29,-11}, 69));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{101,6,49}, 36)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{-21,-119,-70,54,2}, 190));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{-3,-124,-83,-119,115}, 139))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{120,24,45,-89,-111}, 45));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{2,-17,-15,-40,-76,-101,53,80,42,23,-7}, 97));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{-43,-53,-8,-16,-60}, 128)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{65,55,8,-20,-5,-31,-76,-104}, 35), "");
    }

    private static volatile String sCachedDeviceId = null;

    private static String normalizeHwVal(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.isEmpty()) return "";
        String tl = t.toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-73,-113,107,113,81,42,18}, 194).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{83,41,23,-10}, 61).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{84,54,22,-14}, 58).equals(tl)
                || "0".equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-92,-125,-30,-63,32,31,126,93,-68,-101,-6,-39,56,23,118,85}, 148).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{120,86,-76,-106,-16,-42,52,22,120,102,31,-1,-33,-65,-97,127}, 72).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{69,-92,-125,-30,-63,32,31,126,93,-68}, 117).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{127,84,45,27,-9,-63,-79,-105}, 26).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{76,80,61,28,-16,-45,-75,-118,108}, 32).equals(tl)) {
            return "";
        }
        return t;
    }

    private static String getSysProp(String key) {
        try {
            Class<?> sp = Class.forName(com.pp.gossiphub.Guard.d(new byte[]{-89,-117,96,81,45,8,-28,-79,-47,-82,-46,72,67,42,12,-14,-37,-123,-122,124,66,52,2,-5,-57,-88,-97}, 198));
            java.lang.reflect.Method m = sp.getMethod(com.pp.gossiphub.Guard.d(new byte[]{17,-16,-64}, 118), String.class, String.class);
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
            br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{104,22,-9,-53,-96,-51,98,80,74,55,19,-6,-44}, 71)));
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.startsWith(com.pp.gossiphub.Guard.d(new byte[]{38,17,-31,-37,-80,-100}, 85))) {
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
                    sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-84,-104,-11,-98}, 137), b & 0xff));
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
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{44,15,-3,-40,-75,-119,117,4,49,13,-81,-62,-48,-79,-119,50,72,63,11,-15,-42,-70,-101,123,8,114,20,-13,-57,-95,-51,43,6,103,68,-81,-100,-26}, 75)
                    + com.pp.gossiphub.Guard.d(new byte[]{91,62,14,-23,-54,-72,-122,53,70,60,92,-30,-43,-67,-121,108,64,37,5,-78,-120,-94,-123,109,75,99,69,-84,-115,-110,-7,-58,60}, 60)
                    + com.pp.gossiphub.Guard.d(new byte[]{50,17,-5,-114,-30,-97,114,89,102,12,-30,-48,-84,-121,102,81,110,19,16,-3,-115,-13,-120,127,75,49,22,-6,-22,-70,-122,127,83,53,29,-82,-97,-14,-60,110,76,62,72,-24,-48,-88,-113,57,1,37,60,22,-14,-100,-4,-41,52,21,112,77,-75}, 81)
                    + com.pp.gossiphub.Guard.d(new byte[]{-30,-63,-53,-2,-46,111,66,41,86,-6,-37,-71,-106,127,28,63,28,-13,-51,-94,-122,60,4,46,12,-2,-50,-91,-128,43,64,43,5,-96,-83,-128,-14,-104,126,76,118,22,-30,-38,-71,-49,51,87,50,24,-32,-114,-22,-63,38,7,110,83,-89}, 129)
                    + com.pp.gossiphub.Guard.d(new byte[]{77,59,13,-9,-122,-24,-117,35,5,47,1,18,-5,-128,-2,-114,105,92,42,28,-13,-52,-10,-45,100,80,60,26,-21,-112,-18,-80,84,11,21,77,-92,-126,-28,-52,102,64,52,62,81,-18,-59,-88,-114,124,85,120,3,-26,-47,-95,-127,62,0,96,29,-24,-40,-65,-125,103,79,52,57,-10,-41,-94,-117,101,14,71,51,17,-68,-119,-28,-42,124,82,32,90,-6,-58,-66,-99,48,83,110,5,-23,-54,-82,-55,37,73,102,84,-65,-125,-89,-126,104,112,30,122,81,-74,-105,-2,-61,55}, 42)
                    + com.pp.gossiphub.Guard.d(new byte[]{56,27,-19,-104,-8,-110,116,64,50,93,-3,-33,-84,-113,97,3,63,7,-7,-121,-23,-106,117,123,47,10,-15,-1,-41,-87,-94,125,85,57,17,-9,-59,-10,-57,42,28,54,20,-26,-128,-96,-104,96,71}, 91);
            p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-68,-101}, 207), com.pp.gossiphub.Guard.d(new byte[]{52,91}, 25), cmd });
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
            String[] parts = out.split(com.pp.gossiphub.Guard.d(new byte[]{-79,-106,-9}, 156), -1);
            String s0 = parts.length > 0 ? normalizeHwVal(parts[0]) : "";
            String s1 = parts.length > 1 ? normalizeHwVal(parts[1]) : "";
            String soc = parts.length > 2 ? normalizeHwVal(parts[2]) : "";
            String cid = parts.length > 3 ? normalizeHwVal(parts[3]) : "";
            String ukeyRaw = parts.length > 4 ? parts[4].trim() : "";
            String ukey = "";
            if (ukeyRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{69,51,29,-27,-54,-13,-49}, 51))) {
                int a = ukeyRaw.indexOf(com.pp.gossiphub.Guard.d(new byte[]{51,5,-17,-41,-92,-35,-35}, 69)) + 7;
                int b = ukeyRaw.indexOf('"', a);
                if (b > a) ukey = normalizeHwVal(ukeyRaw.substring(a, b));
            }
            String anchor = parts.length > 5 ? normalizeHwVal(parts[5]) : "";
            String combined = s0 + "|" + s1 + "|" + soc + "|" + cid + "|" + ukey;
            if (!s0.isEmpty() || !s1.isEmpty() || !soc.isEmpty() || !cid.isEmpty() || !ukey.isEmpty()) {
                return combined;
            }
            if (!anchor.isEmpty()) {
                return com.pp.gossiphub.Guard.d(new byte[]{57,-39,-11,-17}, 120) + anchor;
            }
            String newAnchor = java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.US);
            try {
                Process pW = Runtime.getRuntime().exec(new String[] {
                        com.pp.gossiphub.Guard.d(new byte[]{-85,-126}, 216), com.pp.gossiphub.Guard.d(new byte[]{-89,-54}, 138), com.pp.gossiphub.Guard.d(new byte[]{109,78,50,20,-19,-34,-9,-47,48,71,116,82,-74}, 29) + newAnchor + com.pp.gossiphub.Guard.d(new byte[]{121,93,-94,-101,-11,-99,121,67,55,90,-8,-36,-79,-112,124,0,58,0,-4,-124,-28,-103,120,120,42,13,-12,-4,-86,-106,95,126,80,62,20,-12,-56,-7,-34,49,22,54,28,-2,-35,-75,-48,57,26,121,76,-92,-50,-88,-100,102,9,41,11,-32,-61,-83,-49,-117,115,77,115,85,-22,-55,-121,-101,126,69,11,27,-27,-18,-79,-127,109,69,35,25}, 94)
                });
                pW.waitFor();
            } catch (Throwable ignored) {}
            return com.pp.gossiphub.Guard.d(new byte[]{-64,-18,-4,-28}, 129) + newAnchor;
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
        String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{19,-17,-79,-36,-78,-109,111,20,42,29,-27,-33,-76,-104,125,93}, 97));
        String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-80,-114,46,108,91,47,21,-6,-42,-73,-105}, 194));
        String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-114,-77,-90,-115,50,88,62,12,-16,-37,-78,-123,58,71,60,17,-95,-97,-68,-117,127,69,42,6,-42,-58,-78,-117,103,65,49}, 161));
        String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-98,-93,-106,125,2,46,7,-27,-54,-93,-56,107,72,39,1,-18,-54,-16,-16,-102,120,74,50,25,-4,-105,-76,-97,113}, 177));
        String cpuS = readCpuSerialSafe();
        String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-125,-81,-117,125,73,104,10,-22,-57,-94,-114,46,84,82,46,82,-78,-53,-86,-90,116,95,38,42,-4,-60,-115,-112,126,76,38,2,-2}, 172));
        return wv.isEmpty() && sBoot.isEmpty() && sNo.isEmpty() && soc.isEmpty() && cid.isEmpty() && cpuS.isEmpty() && anc.isEmpty();
    }

    @SuppressLint("HardwareIds")
    public static String getLegacyDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{88,34,0,-28,-58,-65,-119}, 45);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{13,44,-41,-14,-119,-54,107}, 93) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-34,-2,-113,-59,63}, 139)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-35,-8,-97,-61}, 145));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{66,-74,-105,-100}, 103), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{-100,-89,94,0,124,91,-70,-103,-8,-41,54,21,116,83,-78,-111,-16,-17,-50,45}, 208);
        }
    }

    public static String getDeviceId(Context ctx) {
        if (sCachedDeviceId != null) return sCachedDeviceId;
        try {
            String wv = getWidevineIdHex();
            String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-45,-81,-15,-100,114,83,47,84,-22,-35,-91,-97,116,88,61,29}, 161));
            String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{21,-23,-117,-73,-122,112,72,33,51,16,-14}, 103));
            String vb = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-68,-126,34,73,37,6,-4,-119,-80,-121,105,70,54,0,-82,-5,-41,-70,-103,104,78}, 206));
            String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-91,-38,-79,-108,41,65,33,21,-21,-62,-91,-84,-47,110,83,56,74,-74,-53,-78,-124,124,85,63,45,-1,-59,-94,-116,104,94}, 138));
            String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{89,-26,-51,-96,-35,115,92,32,13,-26,-125,-90,-121,106,74,43,13,-75,-117,-89,-121,119,73,92,59,82,-1,-46,-66}, 118));
            String ufs = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{71,-12,-33,-74,-53,97,78,46,3,20,-79,-50,-72,-102,53,93,61,1,-1,-42,-79,-36,103,95,57,27,-47,-34,-87,-103,99,72,36,56,-24,-48,-87,-127,103,83}, 104));
            String cpuS = readCpuSerialSafe();
            String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-31,-119,109,95,43,70,-28,-56,-91,-124,104,12,54,12,-16,-80,-112,-83,-116,68,86,49,8,-56,-34,-94,-85,114,92,50,24,-32,-36}, 206));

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
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-100,-69,70,97,24,84,-6}, 204) + wv + "|" + sBoot + "|" + sNo + "|" + vb + "|"
                    + soc + "|" + cid + "|" + ufs + "|" + cpuS + "|" + anc + "|" + rootHw + "|"
                    + Build.BOOTLOADER + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|"
                    + Build.BOARD + "|" + Build.HARDWARE + "|" + Build.BRAND + "|"
                    + Build.DEVICE + "|" + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{46,-50,-1,-11,-49}, 123)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-2,-103,-96,34}, 178));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{52,0,125,54}, 17), dig[i] & 0xff));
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
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-8,-126,-88,37,21,115,83}, 171));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{61,-56,-19,-121,-75,95,26,59}, 110).getBytes(com.pp.gossiphub.Guard.d(new byte[]{30,62,-49,-123,-1}, 75)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{126,30,47,-91,-97}, 43)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-118,-123}, 156) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-102,-100,113,76,29,37,-51,-103,-1,-33}, 210));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{43,-17,-64,-93,-116,-74,92,14,110,76}, 99)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{36,-60,-23,-29,-43}, 113)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-10,-62,35,72}, 211), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{20,-13,-3,-83,-120,-113,65,81,53,24}, 100), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{121,84,53,42,-15,-34,-77,-104,124}, 24), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-79,-116,109,114,57,2,-18}, 208), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-26,-63}, 157) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{38,5,-26,-5,-94,-114,109,79,72,1,15,-7,-56,-65,-115}, 71), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{117,80,49,46,-9,-50,-93,-120,83,71,35,10,-19,-55,-75,-128,119,124,40,18,-17,-15}, 20), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{91,58,27,-56,-59,-80,-107,127}, 58), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{61,24}, 70) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-79,-112,-96,114,85,44,36,-10,-48,-69}, 193), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{6,-27,-58,-101,-122,111,64,41,51}, 103), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{116,87,48,45,-28,-39,-85}, 21), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{92,63,24,-59,-34,-71,-102,115,106,56,26,-15,-44,-66,-100,107,94,19,1,-7,-58,-90}, 61), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-7,-44,-75,-86,117,95,62,30,-25,-16,-68,-120,127,78,62}, 152), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{6,-27,-58,-101,-112,103,64,44}, 103), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{107,74,6,20,-1,-58,-118,-104,122,81}, 27), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{54,21,-10,-21,-74,-97,112,89,35}, 87), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{34,1,-30,-1,-54,-73,-103}, 67), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-87,-124,101,122,35,2,-17,-60,-97,-77,-105,126,89,53,9,-4,-53,-120,-100,102,91,61}, 200), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{62,29,-2,-29,-70,-106,117,87,32,41,-25,-47,-96,-105,101}, 95), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-109,80,93,40,13,-25}, 178), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{65,103,20,92,-88}, 20));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-115,-93,80,24,108}, 216));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-73,-106,119,108,55,28,-15,-58,-94}, 214))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-96,-125,-100,65,72,53,31}, 193))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{118,85,54,43,-3,-45,-68,-107}, 23))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{15,-18,-49,-108,-125,109,119,51,9,-18,-63,-83}, 110))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{125,88,57,38,-22,-46,-80,-121,113,64,58,46,-28,-64,-91,-120,98}, 28))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{22,-11,-42,-117,-121,125,90,53,1,-47,-56,-76,-101}, 119))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-89,-122,103,124,37,0,-19,-6,-31,-79,-107,120,95,55,11,-14,-59,-118,-98,96,93,63}, 198))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-39,-76,-107,74,85,63,30,-2,-57,-112,-100,104,95,46,30}, 184))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-16,-45,-84,-79,126,73,42,6}, 145))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{79,43,2,-27,-15,-51,-72,-93,112,95,32}, 35))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-3,-49,-69,-127,97,79,32,0,-36,-61,-75}, 139))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,75,95,58,1,-49,-61,-89,-114}, 214), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-56,-85,-124,89,66,37,14,-25,-2,-84,-74,-99,120,82,40,31,-22,-25,-67,-123,122,90}, 169), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-22,-55,-67,-127,113,67}, 139), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-79,-117,98,88,34,10,-3,-14,-83,-97}, 212), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-13,-89,-126,121,119,43,15,-26}, 110), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,102,123,36,3,-20,-59,-32,-78,-108,127,94,52,10,-3,-60,-119,-97,103,92,60}, 199), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-18,-51,-71,-123,125,79}, 143), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{69,71,46,20,-18,-34,-87,-90,121,67}, 32), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{3,41,11,-25,-58,-94,-126,90,64,38,20,-24,-61,-38,-83,-46}, 44) + devId + com.pp.gossiphub.Guard.d(new byte[]{-106,-67,-123,122,90}, 184), tok), com.pp.gossiphub.Guard.d(new byte[]{99,6,54}, 36), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{98,0,22,-23,-56,-85,-40}, 64))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-52,-84,-126,101,79,45}, 174), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{16,-28,-63,-52,-79,-109}, 98), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-5,-90,-124,127,11,46,12,-2,-50,-91,-128,36,74,49,65,-16,-6,-52,-80,-99,117,95,55,12,-5,-49,-11,-106,114,92,63,21,-21,-114,-81,-107,43,107,45,5,-18,-56,-21}, 175) : (com.pp.gossiphub.Guard.d(new byte[]{18,16,-30,-38,-79,-108,48,109,47,3,-30,-50,-82,-45,40}, 86) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{112,126,10,62,-44}, 32).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{0,32,-35,-7}, 80));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-26,-16,-76,79,110,9,85,-38,-45,-95,-100,124,86,124,63,-7,-53,-65,-98,98,78,44}, 190), com.pp.gossiphub.Guard.d(new byte[]{109,29,47,-39,-15}, 61));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{116,55,16,-9,-63,-92}, 53), com.pp.gossiphub.Guard.d(new byte[]{60,12,-21,-42,-80,-101,118,66,60,27,-3,-99,-69,-125,96,64}, 93));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{121,56,15,-5,-123,-122,-127,96,74,55}, 44), com.pp.gossiphub.Guard.d(new byte[]{-36,-5,-122,-95,88,10,5,9,-19,-58,-84,-107,47,46,16,109}, 140));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{112,61,31,-28,-54,-96,-103,33,127,51,25,-19}, 51), com.pp.gossiphub.Guard.d(new byte[]{71,53,20,-17,-53,-94,-127,-117,119,82,50,84,-16,-54,-73,-103,45,21,55,27,-13,-61,-93,-118,122,16,25,63,-52,-124,-16}, 38));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{125,19,32,-88,-100}, 40)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{-68,-60,90,76,55,22,-15,-126,-123}, 199) + code + com.pp.gossiphub.Guard.d(new byte[]{126,83,-11,-35,-68,-126,126,9,112,75,-64,-13,-110,-75,36}, 82) + code + com.pp.gossiphub.Guard.d(new byte[]{-128,-68}, 162);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{-58,-26,-105,-35,55}, 147)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-105,-117,-101,102,69,32,77}, 181))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{-50,-10,-84,122,69,36,31,-84,-105}, 181) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{22,-30,-38,-71}, 120).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-20,-64}, 133))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-87,-69}, 192), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{28,-23,-49,-78,-60}, 125) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{102,6,55,-67,-105}, 51));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-93,-105,118,76,48}, 198))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{-80,-122,97,93,35}, 213));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{9,-26,-47,-78,-127,-104,123}, 100), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-64,-23,-126,-85,77,127,122,6,52,-49,-17,-119}, 133))) return com.pp.gossiphub.Guard.d(new byte[]{13,10,-25,-52,-88,-61,99,77,50,58,31,-7,-59,-5,-97,97,81,36,2,-26,-102,-13,-95,102,89,59,13,-27,-116,-65,-123,41,123,46,1,-21,-124,-118,-116,47}, 72);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-39,-10,-101,-80,84,104,24,58,-64,-20,-108,-66,69,97,10}, 156)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-37,-1,-122,-82,66,100,8,52,-58,-26,-113,-82,72,122,7,49,-57,-27,-123,-111,-86,84,125,23,41}, 146)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-28,-126,-67,75,101,1,35,-39,-11,-123,-80,81,118,15,13,58}, 173))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-58,-64,-69,-115,103,67,45,72,-30,-53,-92,-115,111,2,46,18,95,-18,-36,-81,-120,109,86,42,19,-72}, 143);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{70,117,14,37,-46,-4,-118,-71,90,127,8,52,-63}, 17))) return com.pp.gossiphub.Guard.d(new byte[]{72,86,37,6,-29,-36,-96,-107,48,66,59,30,-8,-117,-88,-116,40,70,50,69,-24,-58,-93,-110,116,63,8,125,31,-13,-37,-85,-103,116,66,48,6,-32,-100}, 24);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{36,-62,-3,-117,-91,65,99,25,32,-55,-30,-117,-83}, 109))) return com.pp.gossiphub.Guard.d(new byte[]{62,-31,-55,-86,-103,108,8,34,8,-15,-63,-79,-62,96,0,73,63,17,-11,-33,-6,-100,117,86,63,25,-76,-46,-74,-107,98,74,61,30,-94}, 110);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{27,33,-62,-13,-122,-85,71,113,24,39,-47,-16,-122,-81,81,116,108}, 79))) return com.pp.gossiphub.Guard.d(new byte[]{110,54,23,-73,-37,-76,-102,106,18,48,4,-5,-53,-96,-100,127,89,103,72,-48,-57,-84,-112,35,67,97,13,22,-16,-56,-88,-98,58,88,54,19,-74,-63,-90,-118,50,80,55,14,-25,-61,-30}, 58);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{16,26,-20,-48,-75,-120,105,80,55,25,-74,-47,-79,-99,123,84,52}, 96))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-39,-41,-81,-103,121,91,42,29,-73,-28,-127,-80,81,18,33,21,-3,-61,-92,-97,120,67,38,6,-89,-62,-96,-118,106,71,37,78,95,-50,-56,-66,-105,115,74,48,87,-58,-27,-12,-65,90,97,112,61,-38,-23,-114,-53,120,92,36,2,-11,-123,-83,-115,34,103,41,45,27,-1,-35,-88,-97,57,123,56,24,-26,-37,-65,-105,63}, 159);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{9,41,-37,-8,-116,-85,70,114,0,32}, 77);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-64,-57,-74,-46,112,83,44,1,-8,-62,-65,-54,101,71,32,15,-21,-124,-27,-62,115,69,91,59,24,-15,-107}, 149);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-81,-128,105,113,74,56,18,-6,-44,-70,-99,72,91,58,16,-10}, 194), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{69,38,15,-21,-48,-90,-116,96,78,92,59,34,-15,-34,-87,-118,121,80,51}, 40), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{-28,-76,-109,34,72,51,127,29,-24,-50,-87,-97,119,76,59,15,-75,-63,-67,-106,116,66,111,3,-20,-59,-91,-98,108,70,38,8,-26,-63,-19,-62,81,76,90,63,14,-7,-101,-82,-117,97,23,55,18,-11,-38,-68,-47,99,71,33,31,-8,-57,-77,-57}, 165);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-49,-32,-119,-111,-86}, 130), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{116,86,34,16,-25,-57,-115,-121,117,93,61,4,-29,-59,-107,-118,103,67,35}, 24), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{40,13,-19,-3,-77,-123,-114,107,84,46,30,-2,-26,-82,-110,100,70,61,28,-4,-18,-77,-128,106,72}, 69), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-54,-79,-66,102,112,76,62,25,-60,-49,-87,-100,118,66,48}, 163), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{85,57,3,-13,-58,-96,-84,112,68,57,3,-22,-14,-91,-113}, 57), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{46,0,-12,-6,-51,-87,-93,109,95,43,11,-2,-39,-69,-85,125,83,60,21}, 66), com.pp.gossiphub.Guard.d(new byte[]{106,89,-90}, 88)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{82,90,50,24,-3,-56,-65,-90,118,88,34,16,-25}, 32), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{16,-4,-59,-65,-100,96,79,41,51,-2,-40,-91}, 116), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-25,-127,-76,78,122,8}, 178), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{107,66,-53,-35,-82,-118,97,4}, 75) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{22,-4,-48,-78,-125,107,73}, 115), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{-48,-75,-107,69,79,61,5,-27,-36,-69,-99,77,82,63,11,-21}, 189), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{68,38,26,-31,-55}, 48), com.pp.gossiphub.Guard.d(new byte[]{-108,-109,124,85}, 211));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-107,-113,-70,92,104,30}, 192), title + com.pp.gossiphub.Guard.d(new byte[]{-100,-87,-97,104,77,62,4,-16,-57,-13,-80,100,89,35,10,-83}, 188) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{40,15,-45,-49,-88}, 78), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-7,-110,117,94,55,2,-66,-59,-67,-126,98}, 214), tok), com.pp.gossiphub.Guard.d(new byte[]{19,54,-58}, 84), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-117,-94,-110,113,127,74,46,25,-3,-49,-65,-41,114,68,57,27}, 164), tok), com.pp.gossiphub.Guard.d(new byte[]{36,-57,-11}, 99), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{0,-27}, 111), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{35,2,-17,-60,-77}, 68), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{101,57,-19,-48,-73,-110,35}, 71))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-122,101,107,38,2,-11,-47,-69,-117}, 215), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{17,-1,-34,-110,-103,123,78,40,28,-30}, 112))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-7,-36,-79,-98,105}, 158));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-70,104,75,50,62,-20,-10,-35}, 167), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{91,58,27,-56,-33,-79,-85,103,93,58,21,-31}, 58), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,103,81,53,0,-12,-61,-89,-79,121,67,32,15,-25}, 153), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{4,-25,-64,-99,-107,111,116,91,51,35,-2,-62,-87}, 101), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-87,-116,82,88,36,1}, 207), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-74,-115,81,70,41,18}, 208), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{121,79,61,21,-18,-26,-84,-114,102,80}, 30), com.pp.gossiphub.Guard.d(new byte[]{-29,-43,-87,-100,104,95,35,53,-3,-57,-84,-125,107}, 145));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-105,119,66,42,29,-27,-13,-65,-123,98,77,41}, 211), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{-124,-79,-100,97,10}, 187) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{125,3,56,-34}, 45), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-37,-75,-81,123,65,38,9,-27}, 178), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-42,-90,-124,115,69,76,54,34,-24,-44,-79,-100,118}, 164), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{-74,-118,97,89,61,11,-2,-13,-94,-124}, 211), com.pp.gossiphub.Guard.d(new byte[]{-26,-62,35,2}, 213))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-128,108,120,50,10,-17,-58,-84}, 109), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{6,-27,-58,-101,-111,103,71,50,58,13,-11,-29,-81,-107,114,93,57}, 103), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{-2,-35,-66,-93,111,85,50,29,-7,-23,-80,-116,99}, 159), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{-65,-126,-5}, 141);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{58,19,-4,-43,-73}, 95), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-80,-100}, 186), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{41,5,-8,-38,-91,-119,126,121,43,5,-18,-57}, 77), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-44,-70,-127,125,86,14,20,-22,-40,-92,-113,110,117,32,12}, 182), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{81,35,2,-30,-37,-108,-104,108,91,34,18}, 48), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-43,-78,-87,121,93,48,23,-1,-61,-86,-99}, 122));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{51,18,-1,-44,-113,-122,106}, 84), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{31,-10,-53}, 116), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-51,-65,-106,108,86,38,17,-34,-63,-53}, 168), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{7,-9,-45,-95,-85,-105,114,82,4,30,-8,-63,-92}, 99), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{66,33,21,-23,-23,-37}, 35), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{106,3,-30,-49,-92,-109,-47,116,78,51,21}, 69), tok), com.pp.gossiphub.Guard.d(new byte[]{81,112,0}, 22), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-77,-38,-86,-119,71,66,38,17,-11,-57,-73,-33,122,92,33,3}, 156), tok), com.pp.gossiphub.Guard.d(new byte[]{3,38,-42}, 68), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{126,36,-14,-51,-84,-121,52}, 92))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-116,106,79,43,59,-9,-57,-83,-123,-104,108,92,49}, 201), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-99,-88,79,116,12,40,-63,-21}, 206);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-43,-43,-82,-100,127,69,63,1,-19,-109,-94,-125,127,91,43,14,-8,-62,-91,-121,40,83,52,12,-29,-60,-89,-109,101,123,16}, 156);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-49,-7,-126,-70,65,107,21,51,-40,-4}, 153);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-21,-78,-107,96,70,58,6,-24,-112,-71,-113,120,64,63,74,-27,-57,-92,-115,96,64,109}, 184);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{37,0,-34,-63,-54,-86,-107}, 67), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-94,119,94,35}, 191), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-75,109,74}, 172), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-99,-67,70,125,5,36}, 188);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{41,-25,-33,-87,-119,107,90,45,71,-27,-54,-86,-123,107,70,53,45,31,-23,-43,-76,-108,57,85,62,5,-26,-35,-67,-107,63}, 111);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-76,-113,98,74,54,18}, 199).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{-22,-123,96,65,46,21,17,-22,-50,-26,-120,115,94,54,34,-26,-118,-65,-106,107,12}, 197) : com.pp.gossiphub.Guard.d(new byte[]{-86,-59,-96,-127,110,85,81,42,14,-90,-56,-77,-98,118,126,56,34,-3,-57,-70,-95,113,92,61,26,-29,-39,-82,-42,99,66,63,88}, 133);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{40,1,-22,-61,-91}, 77), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-72,-122,117,86,51,12,-16,-59}, 200), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{16,-28,-44,-54,-84,-109,79,94,57,12,-22,-46,-126,-102,127,86,60}, 98), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-58,-6,-121,-89}, 150), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-42,-74,-101,118,90,28,16}, 186), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{65,35,50,-22,-49,-90,-116}, 40), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-77,-123,-103,108,88,47,19,-50,-42,-77,-110,120}, 193), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{49,11,-30,-40,-94,-118,125,100,34}, 84), com.pp.gossiphub.Guard.d(new byte[]{-81,-115,-22,-55}, 156))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-54,-1,-99,-96,88,99,23,54}, 139);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{87,64,32,27,-9,-33,-92,-122,109,76,56,2,-27,-57,-24,-127,103,76,40,6,-26,-113}, 22));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{64,41,2,-21,-51}, 37), cleanEmail).toLowerCase(Locale.US);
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
                out.code = com.pp.gossiphub.Guard.d(new byte[]{20,42,-40,-28,-113,-82,85,107,9,41,-56,-32,-128}, 80);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{67,-2,-39,-84,-102,116,9}, 108) + uid + com.pp.gossiphub.Guard.d(new byte[]{-65,-38,-68,-127,99}, 145), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-105,-86,90}, 208), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-88,126,65,32,3,-80}, 216))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{38,-57,-10,-109,-81,74,124,31}, 116);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{-55,-43,-69,-101,116,82,118,1,-5,-109,-77,-110,115,74,61,30,-84,-34,-71,-116,122,7,34,4,-16,-62,-96,-128,115,122,16}, 156));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{120,64,56,31}, 22).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{4,-7,-53}, 113), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-67,-102,119,92,56}, 216), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{118,88,35,31,-30,-52,-75,-76,100,72,37,2}, 18), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{15,-29,-34,-92,-115,87,67,35,19,-19,-64,-89,-66,105,123}, 109), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{10,-24,-38,-94,-119,108,119,42,9,-31,-63,-81}, 110), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-11,-61,-94,-82,102,74,60,30,-27,-60,-92}, 148), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{89,52,2,-4,-62,-74}, 56), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{116,84,58,29,-9,-43}, 22), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-45,-79,-127,81,95,41,10,-7,-58,-90}, 177), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{39,9,-24,-52,-75,-66,114,122,77,56,8}, 70), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{47,25,-17,-56,-68,-126,98,122,37,23}, 76), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{94,48,3,-5,-15,-95,-125,108,67,39}, 50), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-111,126,101,53,17,-12,-45,-69,-121,118,65}, 190), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-126,-92,68}, 210), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{88,-58,-48,-93,-126,101,22}, 122))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{25,62,-51,-22,-104,-79,87,109,23,39,-34,-27,-19,-116}, 75);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{53,-13,-40,-68,-118,106,13,56,4,-86,-38,-87,-111,99,5,32,6,-12,-56,-93,-70,-34,127,85,53,30,-16,-42,-80,-40}, 115));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-59,-71,-103,107}, 115), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-18,-54,-92,-121,109,67}, 140), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{125,95,51,35,-23,-33,-72,-117,120,88}, 31), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{113,12,45,-62,-7,-123,-66,86,106,6,40,-53,-31,-121}, 48);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{1,28,-6,-63,-15,-111,108,77,34,25,-27,-34,-23,-128,102,85,101,6,-26,-57,-81,-64,-99,127,83,50,30,-2,-106,-68,-98,101,84,54,31,-9,-43,-16,-115,119,13,13,15,-25,-64,-90,-55}, 85) : (com.pp.gossiphub.Guard.d(new byte[]{-31,-36,-67,-110,105,85,46,89,-38,-42,-72,-101,113,87,104,81}, 160) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{70,44,23,-17,-60,-32,-70,-104,106,82,57,28,-57,-34,-78}, 36), "").trim();
                boolean matchesPerm = !boundId.isEmpty() && boundId.equals(devId);
                boolean matchesLegacy = !boundId.isEmpty() && !legacyDevId.isEmpty() && boundId.equals(legacyDevId);
                if (!boundId.isEmpty() && !matchesPerm && !matchesLegacy) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{89,57,13,-13,-38,-67,-88,123,90,48,22,-2}, 61), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-62,-31,-126,-81,-86,80,105,3,63,-33,-17,-111,-76,83,106,24,60,-47,-6,-107,-85}, 131);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{57,-12,-43,-70,-127,125,70,113,28,-32,-51,-90,-119,111,10,61,7,-89,-57,-85,-117,119,74,36,18,95,-6,-40,-86,-110,121,92,120,95}, 120) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{69,-91,-118,-124,-99,107,82,44,73,-25,-57,-73,-119,-100,123,29,48,20,-3,-48,-74,-41,127,70,116,29,-3,-59,-16,-114,98,65,35,28,-17,-51,-26,-57,69,74,42,23,-29,-62,-76,-1,-97,121,81,50,20,-71,-52,-72,-42,96,90,49,27,-1,-44,-31}, 108);
                    return out;
                }
                if (boundId.isEmpty() || matchesLegacy) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{97,24,-1,-50,-72,-102,39}, 78) + uid + com.pp.gossiphub.Guard.d(new byte[]{108,0,-18,-43,-47,-70,-94,120,94,44,16,-5,-46,-119,-100,112,29,56,2,-1,-63}, 67), idTok), com.pp.gossiphub.Guard.d(new byte[]{23,51,-47}, 71), "\"" + devId + "\"");
                    if (matchesLegacy && !legacyDevId.equals(devId)) {
                        httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{53,76,43,18,-28,-58,-5}, 26) + uid + com.pp.gossiphub.Guard.d(new byte[]{-123,-91,-115,96,71,38,29,-36,-58,-92,-106,-106,125,88,3,18,-2,-105,-78,-124,121,91}, 170), idTok), com.pp.gossiphub.Guard.d(new byte[]{-39,-3,-109}, 137), JSONObject.quote(legacyDevId));
                    }
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{22,45,4,-13,-57,-89,-36}, 57) + uid + com.pp.gossiphub.Guard.d(new byte[]{25,49,17,-27,-37,-78,-107,80,67,34,8,-18,-58,-25,-126,116,73,43}, 54), idTok), com.pp.gossiphub.Guard.d(new byte[]{9,45,-61}, 89), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-76,-49,-86,-99,101,69,122}, 155) + uid + com.pp.gossiphub.Guard.d(new byte[]{5,40,24,-9,-7,-77,-127,113,81,40,15,17,-80,-41,-81,-108,116}, 42), idTok), com.pp.gossiphub.Guard.d(new byte[]{43,-49,-19}, 123), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-81,-22,-51,-72,-114,104,21}, 128) + uid + com.pp.gossiphub.Guard.d(new byte[]{-110,-80,-102,105,77,7,27,-7,-46,-67,-99,60,91,35,0,-32}, 189), idTok), com.pp.gossiphub.Guard.d(new byte[]{32,-38,-6}, 112), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{107,22,-15,-60,-78,-84,-47}, 68) + uid + com.pp.gossiphub.Guard.d(new byte[]{-82,-59,-46,-65,-108,112,21,48,10,-9,-39}, 129), idTok), com.pp.gossiphub.Guard.d(new byte[]{-98,-72,88}, 206), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-116,-87}, 195);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{40,-64,-16,-100,-89,83,114}, 102);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-111,-115,99,67,44,58,94,-23,-45,-5,-103,118,86,57,19,-10,-64,-13,-122,126,16,9,7,-1,-55,-87,-117,122,77,105,70,-58,-52,-90,-127,106,0,86,48,9,-7,-55,-76,-100,108,23,53,26,-6,-35,-73,-110,100,70,33,3,-94}, 196);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-42,-74,-97,126,88}, 186), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-30,-39,-88,-128,120,92}, 145), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-33,-18,-119,-74,78,102,15,41}, 140);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-48,-42,-93,-109,114,70,58,6,-24,-112,-65,-100,98,88,46,9,-3,-63,-88,-120,37,80,49,11,-26,-57,-38,-84,-104,120,21}, 153);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{26,42,-33,-27,-100,-72,64,100,13,47}, 76);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-21,-78,-107,96,70,58,6,-24,-112,-71,-113,120,64,63,74,-27,-57,-92,-115,96,64,109}, 184);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-66,-107,73,81,54}, 216), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{90,57,55,-21,-50,-75,-69,111,75,34}, 42), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-18,-51,-82,-77,126,67,45}, 143), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-52,-18,-108,-128,-78,82,123,28,63,-35,-25,-98,-72}, 130);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-99,-128,110,75,58,13,-89,-43,-84,-125,109,2,40,14,95,-1,-38,-67,-110,116,23}, 205);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{50,73,40,31,-21,-53,-8}, 29) + uid + com.pp.gossiphub.Guard.d(new byte[]{21,48,10,-9,-39}, 59), tok), com.pp.gossiphub.Guard.d(new byte[]{42,-55,-1}, 109), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{1,43,-39,-13,-114,-72,91}, 79);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-113,-123,-117,105,82,46,16,-70,-52,-74,-106,96,84,61,31,-13,-45,-68,-118,32}, 193);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{111,51,-29,-34,-67,-104,37}, 77))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-102,-120,-98,97,64,35,80,-85,-124,-1,-33}, 184))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-127,-118,-86,85,99,30,34,-55,-15,-123,-77,81}, 192);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{76,91,46,15,-14,-43,-73,-40,114,78,37,29,-31,-41,-75,-48,96,92,109,8,-22,-34,-88,-118,102,85,32,68,-15,-41,-83,-123,-116,62,89,57,21,-13,-36,-68,-39}, 31);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{98,14,62,-42,-19,-107,-76}, 44);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{60,-21,-33,-70,-114,120,9,43,15,-29,-58,-81,-61,100,64,41,51,27,-7,-110}, 111));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-42,-94,-102,121}, 184).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-114,-83,78,99,30,36,-35,-9,-119,-87,81,123,5,45,-44,-18,-5}, 207);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-114,-115,110,67,62,4,-3,-120,-75,-125,102,75,49,6,-95,-46,-38,-77,-110,106,94,62,89,-6,-50,-10,-76,112,94,59,31,-66}, 207);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-45,-13,-125,-67,80,119,14,50,-50,-32,-125,-87,79}, 151);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-4,-33,-81,-109,111,93}, 157), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-64,-96,-114,-111,123,89}, 162), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-35,-65,-109,67,73,63,24,-21,-40,-72}, 191), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{87,118,23,60,-57,-1,-124,-80,76,108,2,37,-49,-19}, 22);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{44,-1,-33,-90,-44,114,81,50,31,-6,-64,-71,-52,98,89,105,10,-26,-56,-85,-127,103,13,37,9,12,-1,-33,-80,-98,126,25,58,14,-74,-12,-80,-98,123,95,126}, 120) : (com.pp.gossiphub.Guard.d(new byte[]{34,-31,-62,-81,-86,-112,105,28,25,27,-9,-42,-78,-110,47,20}, 99) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-9,-37,-90,-100,117,111,43,11,-5,-59,-88,-113,86,65,35}, 149), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{115,14,-23,-36,-86,-124,57}, 92) + uid + com.pp.gossiphub.Guard.d(new byte[]{-85,-63,-83,-108,110,123,97,57,25,-19,-45,-70,-99,72,95,49,90,-7,-63,-66,-98}, 132), tok), com.pp.gossiphub.Guard.d(new byte[]{2,36,-60}, 82), "\"" + devId + "\"");
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{4,63,26,-19,-43,-75,-54}, 43) + uid + com.pp.gossiphub.Guard.d(new byte[]{-107,-75,-99,112,87,54,13,-52,-42,-76,-122,102,77,40,51,-30,-50,-25,-126,116,73,43}, 186), tok), com.pp.gossiphub.Guard.d(new byte[]{-64,-6,-102}, 144), JSONObject.quote(legacyDevId));
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{122,25,58,-41,-30,-104,-95,75,119,23,39,-39,-20,-117,-78,64,100,9,34,-51,-29}, 59);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{34,-32,-46,-86,-127,100,0,74,48,31,-13,-50,-76,-99,54,23,6,25,-15,-46,-95,-108,48,92,39,10,-30,-117,-93,-121,40,70,33,4,-19,-51,-20}, 102) : com.pp.gossiphub.Guard.d(new byte[]{103,38,7,-20,-41,-81,-108,-33,119,78,124,25,-11,-52,-74,-109,54,65,59,83,-13,-33,-65,-101,102,72,62,75,-18,-52,-66,-114,101,64,106,67,-63,-50,-82,-85,-97,126,72,123,59,-3,-43,-66,-104,53,64,60,82,-28,-34,-83,-121,99,72,101}, 38);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{9,-28,-59,-102,-127,110,67,40,12}, 104), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-5,-104}, 180);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{105,3,49,-37,-26,-112,-77}, 39);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-5,-93,-115,105,70,44,72,-13,-55,-27,-105,122,76,34,64,8,-9,-55,-76,-37,92,80,42,18,-12,-44,-89,-106,60}, 174);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{51,58,-35,-30,-102,-70,83,117}, 96);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{81,89,34,16,-13,-63,-69,-123,105,15,62,31,-29,-33,-81,-118,124,78,41,11,-92,-41,-80,-120,103,120,91,47,25,-1,-108}, 24);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-28,-112,-91,67,122,18,42,-54,-29,-123}, 178);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-8,-81,-118,125,85,47,17,-3,-125,-76,-128,117,115,74,125,16,-12,-39,-78,-99,115,24}, 171);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-82,-123,89,65,38}, 200), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{22,50,-54,-121,-109,-40,42,31,26,73,-34}, 77), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{86,121,2,37,-53,-3,-122,-93,92,102,22,54}, 29);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-19,-80,-98,123,74,61,87,-13,-37,-96,-106,96,17,49,79,-8,-52,-96,-126,110,9,58,2,-30,-64,-95,-114,34,74,37,38,80}, 189);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{111,78,2,16,-13,-54,-122,-108,126,85}, 31), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{116,87,48,45,-28,-39,-85}, 21), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-12,-106,-84,72,122,26,51,-44,-9,-107,-81,70,96}, 186);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-60,-33,-73,-112,99,74,110,30,-27,-52,-92,-55,97,73,102,3,-19,-47,-79,-107,46}, 148);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-69,-58,-95,-108,98,92,97}, 148) + uid + com.pp.gossiphub.Guard.d(new byte[]{13,40,18,-17,-15}, 35), tok), com.pp.gossiphub.Guard.d(new byte[]{39,58,-54}, 96), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{48,8,-16,-41}, 94).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{96,62,-24,-21,-54,-83,-34}, 66))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-10,-107,-74,91,102,28,37,-49,-26,-128,-69,77,103,3,45}, 183);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{23,22,-9,-36,-89,-97,100,15,45,5,-23,-56,-95,-55,110,70,47,9,-31,-57,-20,-63,83,118,89,51,92,-14,-44,-7,-103,112,87,60,26,-67}, 86));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{37,-59,-55,-9,-98,-71,68,120,24,54,-39,-13,-111}, 97);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-84,-98,96,80}, 154), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{86,50,28,-1,-43,-85}, 52), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{77,47,3,-45,-39,-81,-120,123,72,40}, 47), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-30,-127,-94,79,74,112,9,35,-39,-5,-105,-74,82,114}, 163);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{32,-5,-37,-94,-48,110,77,46,3,-2,-60,-67,-56,110,85,101,6,-30,-52,-81,-123,-101,49,89,53,8,-5,-37,-76,-110,114,27}, 116) : (com.pp.gossiphub.Guard.d(new byte[]{100,39,0,-19,-44,-82,-85,-34,95,93,53,20,-4,-36,-19,-42}, 37) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{121,85,44,22,-13,-23,-79,-111,101,91,50,21,-48,-57,-87}, 27), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-7,-128,103,86,32,2,-65}, 214) + uid + com.pp.gossiphub.Guard.d(new byte[]{51,89,53,12,-10,-45,-119,-111,113,69,59,18,-11,-16,-89,-119,34,65,57,6,-26}, 28), tok), com.pp.gossiphub.Guard.d(new byte[]{-4,-98,-66}, 172), "\"" + devId + "\"");
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{38,-59,-26,-117,-74,76,117,31,27,59,-53,-11,-104,-65,70,116,24,53,-34,-15,-105}, 103);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{27,26,-5,-40,-93,-101,96,19,59,2,-80,-61,-95,-114,103,78,46,73,-4,-56,-26,-124,106,76,54,9,-27,-19,-98,-71,-103,109,83,58,29,-71}, 90);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-28,-122,96,75,34,8,-10,-63,-80,-51}, 203) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{28,59,3,-32,-64}, 50), tok), com.pp.gossiphub.Guard.d(new byte[]{42,-55,-1}, 109), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{17,-21,-47,-80}, 127).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{95,118,11,46,-34,-32,-102,-78,74,100,31,39,-52}, 20);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-60,-48,-80,-106,119,92,112,12,-31,-55,-87,-53,100,70,60,71,-32,-54,-79,-115,102,15,96,28,22,-8,-33,-80,-38,122,87,51,19,-75,-37,-95,-46,114,95,33,26,-20,-49,-65,-54,72,76,42,15,-21,-118}, 150);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{89,-59,-47,-84,-125,102,23}, 123))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-49,-24,-97,-72,70,125,5,36}, 157);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{37,-29,-56,-84,-70,-102,61,72,52,90,-17,-35,-91,-97,115,77,115,17,-2,-44,-86,-64}, 99));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{60,31,-17,-45,-81,-99}, 93), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{103,14,51,-42,-6,-126,-80,74,111,6,38}, 44);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-1,-94,-128,123,7,52,0,-32,-58,-89,-116,32,124,81,57,25,-69,-46,-72,-117,55,84,48,17,-3,-110,-75,-103,124,79,47,0,-18,-50,-25}, 171);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{61,14,-10,-14,-88,-114,124,64,43,2,-11}, 80), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-50,-87,-100,124,104,50,16,-30,-38,-79,-108,99}, 187));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{11,-3,-45,-77,-112,121,86,54,46,-12,-54,-72,-124,111,78}, 121), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{14,-2,-34,-68,-99,122,83,49}, 124), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{81,49,5,-5,-46,-75,-80,103,73}, 53), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-28,-39,-85}, 145), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-9,-63,-89,-121,100,77,90,58,34,-2,-62}, 133), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{17,-2,-45,-72,-100}, 116), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-5,-39,-71,-98,119,92,60,40,-13,-40,-75,-102,126}, 127), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{55,1,-25,-57,-92,-115,-102,122,98,61,15}, 69), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{7,-15,-41,-73,-108,125,74,42,50,-19,-33}, 117), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId) || (!legacyDevId.isEmpty() && usedMap.has(legacyDevId))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{28,51,-52,-21,-110,-66,67,117,14,42,-44,-13,-98,-71,76,108,24,34,-64,-14,-118,-95,68}, 87);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{10,21,-11,-56,-6,-107,113,84,51,27,-25,-42,-14,-102,117,86,110,4,-1,-117,-85,-123,122,66,39,1,-3,-125,-93,-126,116,118,72,60,8,-2,-34,-7,-105,121,22,33,28,-6,-63,-15,-108,106,88,36,15,-18,-124}, 94);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-35,-76,-125,97,123,32,13,-12,-50,-53}, 168), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-61,-75,-117,107,72,33,14,-18}, 177), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-121,-82,83,118,9,43,-44,-32,-123,-89,91,126,18,26,58,-40,-7,-106,-65,93}, 204);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-20,-65,-97,102,20,56,23,-24,-112,-89,-113,126,12,57,15,-24,-53,-81,-125,97,4,42,22,-14,-128,-46,-65,-123,117,86,47,20,-72,-45,-77,-125,125,80,55,81,-4,-58,-93,-124,120,11,98}, 184) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-13,-106,116,70,38,13,-24,-33,-30,-60}, 211);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{30,-7,-38,-77,-86,125,87}, 121), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-2,-46,-79,-109,108,95,61,39,-16,-41,-72,-111,96}, 159));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-91,-113,110}, 196).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-26,-97,-91,92,110,25,34,-59,-18,-121,-66,68,86,109,28,62,-41,-1,-99}, 171);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{44,-26,-58,-86,-122,106,5,99,34,-18,-51,-32,-104,-97,112,89,40,93,-71,-45,-78,-113,102,20,50,0,-12,-112,-85,-121,126,77,41,6,-20,-52,-23,-58,74,74,47,27,-95,-48,-38,-84,-48,108,73,53,29,-19,-44,-94,-43,127,86,43,2,-80,-50,-68,-120,44,93,43,5,-31,-61,-24}, 107);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{6,33,50,-37,-30,-111,-78,73,116,25,35,-43,-3}, 65);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{11,22,-12,-49,-5,-111,124,65,119,31,-26,-108,-75,-99,99,16,104}, 95) + licGame + com.pp.gossiphub.Guard.d(new byte[]{52,30,113,30,-32,-38,-19,-53}, 19) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{96,72}, 71);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{61,13,-27,-41,-95,-99,124,92,14,20,-18,-41,-66}, 89), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{33,27,-14,-56,-78,-70,-115,66,93,47}, 68), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{124,80,42,4,-30,-22,-90,-106,118,84,53,2,-21,-55,-109,-118,126}, 26), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-49,-26,-101,-66,69,71,110,20,46,-34,-2}, 132);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{127,34,0,-5,-121,-86,-116,103,70,44,18,-27,-65,-43,-72,-123,59,82,56,11,-73,-41,-71,-122,118,83,53,9,-81,-53,-75,-100,98,88,44,12,-87}, 43);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{28,-5,-44,-67,-88,122,92,55,22,-4,-62,-75,-100}, 123));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{-41,-87,-128,102,92,40,31,-44,-53,-67}, 178), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-55,-84,-127,110,117,32,12}, 174), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{121,67,42,16,-22,-46,-91,-86,117,71}, 28), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{64,54,16,-32,-44,-42,-79,-109,67,95,59,0,-21}, 36), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{118,89,34}, 29), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-64,-76,-108,106,75,32,9,-17,-11,-88,-100}, 178), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-47,-84,-102,100,90,46}, 176), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{93,-28,-61,-86,-100,126,3}, 114) + uid + com.pp.gossiphub.Guard.d(new byte[]{-92,-51,-88,-123,98,121,41,13,-32,-57,-81,-109,-102,109,18}, 139) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-21,-114,112,77,47}, 197), tok), com.pp.gossiphub.Guard.d(new byte[]{79,107,9}, 31), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-127,-107,104,79,42,91}, 191))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{45,-37,-7,-103,-66,87,102,30,54,-33,-7}, 127);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{17,23,-4,-40,-74,-106,49,68,32,78,-20,-49,-65,-125,127,73,51,3,-91,-61,-94,-113,100,0,80,48,93,-3,-40,-71,-106,109,89,34,91}, 87));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-35,-67,-127,127,86,49,44,-5,-43}, 185), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{6,-5,-43}, 115), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{85,34,15,-28,-64}, 48), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-81,-124,105,78,42}, 202), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-3,-53,-87,-119,110,71,44,12,-40,-57,-79}, 143), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-71,-104,111,77,23,3,-29,-45,-83,-128,103,82}, 204), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{28,-5,-62,-94,-70,103,76,55,15,-12}, 105), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-2,-58,-126,-104,126,76,48,27,-14,-59}, 128), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-68,-120,104,78,47,4,-19,-61}, 206), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{32,20,-12,-54,-85,-128,105,79,21,11,-15}, 82), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-60,-80,-112,118,87,60,21,-21,-15,-88,-127,106,67,37}, 182), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-24,-63,-86,-125,101}, 141), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{78,62,30,-4,-35,-70,-109,113,107,55,23,-25,-39,-84,-117}, 60), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-83,-125,99,64,41,6,-26,-2,-95,-85}, 169), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{39,9,13,-19,-55,-125,-119,127,93,61,18,-5,-48,-80,-84,115,69}, 65), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{57,3,-22,-48,-86,-110,101,106,53,7}, 92), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-119,-87,-115,96,71,47,19,26,-19,-110}, 166) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{59,94,32,29,-1}, 21), tok), com.pp.gossiphub.Guard.d(new byte[]{-28,-110,-90,82,120}, 180), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{20,10,28,-25,-58,-95,-46}, 54))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{127,9,47,-49,-20,-123,-72,64,100,13,47}, 45);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{38,30,-9,-47,-71,-97,58,77,55,87,-5,-44,-90,-104,50,90,53,22,-82,-33,-87,-113,111,76,37,2,-30,-117}, 96));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{21,44,11,-14,-60,-90,-37}, 58) + uid + com.pp.gossiphub.Guard.d(new byte[]{116,19,-21,-40,-72}, 90), tok), com.pp.gossiphub.Guard.d(new byte[]{92,127,13}, 27), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-84,-123,102,79,41}, 201), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{112,21}, 63);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-78,66,106,17,33,-64}, 216);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-55,-43,-69,-101,116,82,118,1,-5,-109,-96,-108,116,74,43,0,-84,-64,-81,-112,38,7,5,13,-31,-64,-87,-63,105,113,74,56,14,-11,-33,-83,-40,116,89,59,26,-10,-47,-91,-103,96,64,99}, 156);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-80,-102,113,92,38}, 210), com.pp.gossiphub.Guard.d(new byte[]{31,127,91,-72,-100,-3,-40,58,21,118,83}, 47));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{50,26,-3,-40,-68}, 92), com.pp.gossiphub.Guard.d(new byte[]{86,-76,-110,-9,-43,54,17,13,108,77,-86}, 102));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{57,5,-22,-61,-94,-110}, 75), com.pp.gossiphub.Guard.d(new byte[]{69,-91,-123,-26,-58,39,30,124,95,-68,-99}, 117));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{14,-15,-48,-77,-111,59,15,16,56,20,-18,-34,-87,-115,119,69,51,91,-13,-36,-67,-106,124,74,47,29,-27,-40,-28,-118,103,74,105,19,-75,-116,-78,-109,111,117,91,62,8,-24,-107,-87,-120,122,89,49,69,-68,-42,-80,-124,110,76,44,31,-18,-39,-26,-64,99,67,35,5,-10,-50,-75,-55,-48,122,82,63,14,-9,-36,-74,-125,101,26,55,28,-4,-41,-71,-120,33,76,60,27}, 102), com.pp.gossiphub.Guard.d(new byte[]{46,-51,-13}, 105), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{56,20,-7,-41,-66,-118}, 94));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{75,35,6,-11,-51}, 41), com.pp.gossiphub.Guard.d(new byte[]{125,83,54,17,-21}, 19), com.pp.gossiphub.Guard.d(new byte[]{28,-30,-49,-96,-113,125}, 110)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{103,71,32,24,-2,-56,-104,-116,96,94,47}, 20), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{3,-32}, 108), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-33,-85,-118,120,68}, 186), com.pp.gossiphub.Guard.d(new byte[]{87,83,40,30,-3,-53,-79,-125,111,21,34,22,-32,-40,-74,-122,109,76,56,2,-27,-57,-24,-127,103,76,40,6,-26,-113}, 30));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,79,67,38,29,-45,-57,-93,-118}, 210), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-67,-94,105,82,62}, 160), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-93,-120,101,74,46}, 198), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{67,60,16}, 54), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{63,31,-17,-47,-76,-109,74,93,55}, 91), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{95,54,27,-16,-21,-70,-106}, 56), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{45,29,-11,-57,-79,-115,108,76,30,4,30,-25,-50}, 73), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-3,-54,-70,-123,99,79}, 144), method == null ? com.pp.gossiphub.Guard.d(new byte[]{92,22,29,-24,-46}, 62) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-9,-48,-71,-65,-106,122}, 131), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{88,59,26,-3,-33,-15,-59,38,88,55,75,-24,-53,-89,-49,96,85,75,49,80,-19,-50,-65,-118,108,25,57,27,-26,-42,-68,-107,117,93,96,14,-29,-58,-27,-120,120,78,105,9,-20,-45,-19,-125,117,102,19,54,25,-30}, 48), com.pp.gossiphub.Guard.d(new byte[]{-17,-111,-82,72}, 191), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{79,84}, 32), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{11,-1,-34,-92,-104}, 110), com.pp.gossiphub.Guard.d(new byte[]{-114,-120,115,69,47,11,-27,-128,-52,-69,-113,106,94,40,89,-22,-46,-91,-123,123,93,33,20,-66}, 199));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-27,-62}, 138), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-21,-33,-66,-124,120}, 142), com.pp.gossiphub.Guard.d(new byte[]{43,-13,-35,-71,-106,124,24,35,25,-75,-58,-74,-109,114,88,111,30,-20,-43,-90,-113,103,92,103,1,-28,-48,-90,-107,96,89,31,45,24,-18,-51,-65,-117,54,23,6,25,-15,-46,-95,-108,48,91,60,20,-84,-54,-83,-120,97,73,104}, 126));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
