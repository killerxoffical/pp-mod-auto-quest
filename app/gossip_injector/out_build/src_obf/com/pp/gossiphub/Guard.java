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
    private static final byte XOR_MASK = (byte) 34;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-20,-6,80,-24,115,46,-7,-1,73,55,54,-73,-22,-126,-1,-69,-87,48,-13,-38,28,5,-47,-102,-103,82,18,-125,94,-112,-30,-45};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{-78,104,-31,-24,-109,19,-74,71,-36,33,71,15,-107,-123,81,-14,21,16,41,-87,-73,86,-41,-100,61,-71,98,24,50,46,-89,66};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{-10,-75,-45,-100,-63,-71,-24,-3,119,78,49,-96,-5,28,-128,67,-98,105,22,-3,-63,104,19,-61,-12,19,-113,23,-8,77,-59,15};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{65,70,93,25,78,53,98,52,53,18,27,6,6,21,-15,-23,-68,-8,-60,-54,-57,-37};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-21,77,49,-13,-44,-3,38,97,-58,46,-42,126,-48,94,101,68,113,-35,-72,121,-120,-24,71,33};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-117,-65,87,24,102,70,-92}, 216)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{26,20,-3,-54,-72,-97,113,121,50,28,-8,-42,-86,-99,121,2,51,7,-27}, 91));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-96,-108,99,64,59,31,-17,-50,-71,-57,105,85,53,6}, 210));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{121,68,59,30,-93,-36,-71,-123,113,81,15,9,-10,-48}, 17));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-94,-99,124,87,53,75,-12,-47,-83,-103,121,87,81,46,8}, 202));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-1,-126,-95,68,108,2,35,-33,-9,-105}, 183));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{93,96,7,34,-62,-17,-97,-68,66,116,18}, 21));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{-92,-122,-28,-36,33,30,127,64,-68}, 149), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{45,13,-87,-44,-86,-122,117,12,32,14,27,-20,-46,-75,-97,52,65,40,24,-27,-48,-80,-35,74,65,63,28,-21,-55,-114,-103,99,77,47,2}, 73),
                com.pp.gossiphub.Guard.d(new byte[]{-27,-59,-111,-84,-110,126,77,116,24,-10,-45,-92,-102,125,87,124,9,-32,-64,-67,-120,104,5,18,25,-25,-44,-93,-127,76,70,46,17,-27,-19,-51}, 129),
                com.pp.gossiphub.Guard.d(new byte[]{9,-26,-59,-23,-107,100,81,49,11,-22,-114,-52,-85,-97,111,79,40,24,-20,-46,-8,-72,71}, 106),
                com.pp.gossiphub.Guard.d(new byte[]{72,47,113,25,-12,-56,-77,-113,123,22,59,5,-27,-37,-96,-105,117,30,35,29,-3,-56,-27,-119,102,90,34,72,-56,-59,-86,-116}, 33),
                com.pp.gossiphub.Guard.d(new byte[]{0,-19,-52,-18,-84,-119,116,90,47,84,-22,-39,-71,-110,125,91,60,25,-65,-29,-82,-128,105,100,36,5,-30}, 99),
                com.pp.gossiphub.Guard.d(new byte[]{-4,-56,-74,-53,103,66,44,24,-23,-6,-112,-83,-107,117,95,119,40,-2,-40,-80}, 136)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{100,26,-5,-57,-92,-55,118,65,47,4,-82,-45,-53,-65,-119,105,72}, 75)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{25,30,-22,-55,-84,-102,87,79,33,94}, 77))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{2,7,-11,-48,-73,-125,64,70,42,87}, 86).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{60,66,35,31,-20,-127,-66,-119,103,76,102,5,-26,-42,-74}, 19)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-89,-110,-106,122,92}, 193))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-8,-53,-80,-47,113,73,116,20,-8,-39,-91}, 159))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-85,-107,106,93,51}, 188))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-52,-82,-110,111,94,62}, 160))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{18,-14,-51,-92,-100,97,84,52}, 119))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{39,3,-21,-37,-78,-124,118,80,49,3,-11,-59}, 75))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{55,19,-5,-53,-74,-104,113,92,60,29,-6}, 91))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{68,46,4,-11,-51,-83,-121}, 40))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-34,-2,-113,-59,63}, 139));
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
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-16,-112,-91,47,25}, 165)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{72,37,7,-18,-50,-95,-53,110,80,45,15}, 43));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-37,-17,-121,-56,54,22,116}, 136));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{0,32,-43,-97,-23}, 85)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-121,-69,83,28,98,90,-72}, 212));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-119,-107}, 140).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-4,-100,-95,43,29}, 169)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{119,51,28,-1,-24,-110,-72,42,2,96}, 63));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{-52,-50,-93,-126,83,87,127,111,73,-83}, 132)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-12,-111,-96,61,114,18,44,-95,-3,-121,-88,89,28,24,6,-30,-63,-83,-115,101}, 181));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{98,7,50}, 35)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{-57,-27,-106,-62,54}, 146));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{92,103,12,-26,-46}, 42))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{11,41,-38,-106,-30}, 94));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{122,87,57,16,-4,-45,-3,-104,98,95,33}, 25));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{-115,-93,80,24,108}, 216)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{122,66,63,25,-16,-20,-69,-107}, 24), "");
    }

    private static volatile String sCachedDeviceId = null;

    private static String normalizeHwVal(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.isEmpty()) return "";
        String tl = t.toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{-58,-68,-102,126,64,57,3}, 179).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-11,-49,-75,-108}, 155).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-28,-58,-90,-126}, 138).equals(tl)
                || "0".equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{13,108,75,-86,-119,-24,-57,38,5,100,67,-94,-127,-32,-33,62}, 61).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{-3,-35,57,25,125,93,-79,-111,-3,-35,98,64,34,4,26,-8}, 205).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-6,-39,56,23,118,85,-76,-109,-14,-47}, 202).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{-89,-116,117,115,95,41,25,-1}, 194).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{80,52,25,-8,-44,-65,-103,102,64}, 60).equals(tl)) {
            return "";
        }
        return t;
    }

    private static String getSysProp(String key) {
        try {
            Class<?> sp = Class.forName(com.pp.gossiphub.Guard.d(new byte[]{47,3,-24,-39,-91,-128,108,9,41,22,-86,-16,-69,-110,116,122,83,13,14,-12,-54,-68,-118,99,95,48,7}, 78));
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
            br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{13,49,18,16,-3,-110,-65,-117,111,80,54,17,-7}, 34)));
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-14,-59,-51,-73,-100,112}, 129))) {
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
                    sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-67,-121,-28,-115}, 152), b & 0xff));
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
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-92,-121,117,80,77,49,13,-68,-55,-75,-41,122,88,57,1,-70,-64,-73,-125,121,78,34,3,-29,-112,-22,-116,107,79,41,69,-93,-114,-17,-52,39,36,30}, 195)
                    + com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-111,116,81,45,17,-96,-19,-47,-13,-113,126,72,48,25,-5,-40,-70,-49,51,87,50,24,-32,-114,-22,-63,38,7,110,83,-89}, 167)
                    + com.pp.gossiphub.Guard.d(new byte[]{1,-32,-44,-97,-15,-114,101,72,117,29,-3,-63,-65,-106,113,64,125,2,-1,-52,-2,-62,127,78,56,0,-23,-53,-103,-117,113,78,32,4,-14,-65,-116,-29,-45,127,95,47,87,-7,-61,-71,-104,40,18,52,19,-25,-63,-19,-53,38,7,100,79,-68,-122}, 98)
                    + com.pp.gossiphub.Guard.d(new byte[]{-31,-64,-76,-1,-47,110,69,40,85,-5,-44,-72,-107,126,27,62,31,-14,-46,-93,-123,61,3,47,15,-1,-63,-92,-125,42,71,42,6,-95,-110,-127,-15,-103,121,77,117,23,-19,-37,-70,-50,52,86,49,25,-1,-113,-23,-64,33,6,109,82,-88}, 130)
                    + com.pp.gossiphub.Guard.d(new byte[]{90,46,30,-22,-103,-11,-104,54,18,58,18,-1,-44,-19,-51,123,94,41,25,-31,-52,-79,-59,38,83,37,15,-9,-60,-3,-3,-91,67,30,6,80,-69,-97,-9,-39,113,85,39,19,-66,-61,-74,-99,121,73,38,69,-4,-37,-94,-108,118,11,115,77,-14,-59,-53,-86,-108,114,92,41,38,-21,-60,-73,-100,112,29,42,28,-4,-113,-4,-45,35,79,47,31,-89,-55,-77,-119,104,3,62,65,-24,-6,-33,-71,-36,54,84,121,73,-84,-106,-80,-105,123,93,113,87,-94,-125,-32,-53,48,10}, 61)
                    + com.pp.gossiphub.Guard.d(new byte[]{54,21,-25,-110,-2,-108,110,90,44,67,-25,-59,-86,-119,107,9,49,9,-13,-115,-17,-112,-113,65,81,52,11,-59,-47,-81,-88,119,91,55,27,-3,-61,-16,-35,48,2,40,14,-4,-122,-90,-110,106,73}, 85);
            p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-28,-61}, 151), com.pp.gossiphub.Guard.d(new byte[]{14,33}, 35), cmd });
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
            String[] parts = out.split(com.pp.gossiphub.Guard.d(new byte[]{98,67,-96}, 79), -1);
            String s0 = parts.length > 0 ? normalizeHwVal(parts[0]) : "";
            String s1 = parts.length > 1 ? normalizeHwVal(parts[1]) : "";
            String soc = parts.length > 2 ? normalizeHwVal(parts[2]) : "";
            String cid = parts.length > 3 ? normalizeHwVal(parts[3]) : "";
            String ukeyRaw = parts.length > 4 ? parts[4].trim() : "";
            String ukey = "";
            if (ukeyRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{48,4,-24,-42,-89,-36,34}, 70))) {
                int a = ukeyRaw.indexOf(com.pp.gossiphub.Guard.d(new byte[]{-37,-83,-121,127,76,117,69}, 173)) + 7;
                int b = ukeyRaw.indexOf('"', a);
                if (b > a) ukey = normalizeHwVal(ukeyRaw.substring(a, b));
            }
            String anchor = parts.length > 5 ? normalizeHwVal(parts[5]) : "";
            String combined = s0 + "|" + s1 + "|" + soc + "|" + cid + "|" + ukey;
            if (!s0.isEmpty() || !s1.isEmpty() || !soc.isEmpty() || !cid.isEmpty() || !ukey.isEmpty()) {
                return combined;
            }
            if (!anchor.isEmpty()) {
                return com.pp.gossiphub.Guard.d(new byte[]{60,-46,-8,-32}, 125) + anchor;
            }
            String newAnchor = java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.US);
            try {
                Process pW = Runtime.getRuntime().exec(new String[] {
                        com.pp.gossiphub.Guard.d(new byte[]{-25,-58}, 148), com.pp.gossiphub.Guard.d(new byte[]{50,93}, 31), com.pp.gossiphub.Guard.d(new byte[]{15,-20,-44,-78,-113,124,25,127,82,-27,-110,-12,-44}, 127) + newAnchor + com.pp.gossiphub.Guard.d(new byte[]{1,101,90,-93,-115,-91,-127,-117,127,18,48,20,-7,-40,-76,-40,98,88,36,92,-68,-63,-96,-80,98,69,60,52,-30,-34,-105,-122,104,70,44,12,-16,-127,-26,-7,-34,126,84,54,21,-3,-104,-31,-62,33,20,124,22,-16,-60,-82,-63,97,67,40,11,-27,-121,-77,-117,117,11,109,18,-15,-1,-45,-74,-115,67,83,45,38,-7,-39,-75,-99,123,65}, 38)
                });
                pW.waitFor();
            } catch (Throwable ignored) {}
            return com.pp.gossiphub.Guard.d(new byte[]{-8,-106,-76,44}, 185) + newAnchor;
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
        String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-14,-16,-112,-65,-109,116,78,119,11,-14,-60,-68,-107,127,92,62}, 128));
        String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-91,-103,59,71,54,0,-8,-47,-93,-128,98}, 215));
        String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{110,19,6,-19,-110,-72,-98,108,80,59,18,-27,-102,-89,-100,113,1,127,28,-21,-33,-91,-118,102,118,38,18,-21,-57,-95,-111}, 65));
        String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{117,10,-31,-60,-7,-105,120,92,49,26,-65,-62,-93,-114,110,71,33,89,-89,-61,-93,-109,109,64,39,78,-29,-10,-38}, 90));
        String cpuS = readCpuSerialSafe();
        String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{84,-2,-40,-84,-106,57,89,59,16,-13,-35,-1,-101,99,93,99,69,-6,-39,-105,-117,110,85,27,11,-11,-2,-95,-79,-99,117,83,41}, 123));
        return wv.isEmpty() && sBoot.isEmpty() && sNo.isEmpty() && soc.isEmpty() && cid.isEmpty() && cpuS.isEmpty() && anc.isEmpty();
    }

    @SuppressLint("HardwareIds")
    public static String getLegacyDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{2,-8,-34,-70,-100,101,95}, 119);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{124,27,38,-63,-8,-11,-102}, 44) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{71,101,22,66,-74}, 18)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{27,62,-59,-103}, 87));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-93,-107,-10,-69}, 134), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{22,49,-56,-102,-26,-59,36,3,98,65,-96,-97,-2,-35,60,27,122,89,-72,-105}, 90);
        }
    }

    public static String getDeviceId(Context ctx) {
        if (sCachedDeviceId != null) return sCachedDeviceId;
        try {
            String wv = getWidevineIdHex();
            String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-46,-48,-16,-97,115,84,46,87,-21,-46,-92,-100,117,95,60,30}, 160));
            String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-72,-122,38,84,35,23,-19,-62,-82,-113,111}, 202));
            String vb = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-42,-84,-52,99,79,80,42,83,-22,-39,-73,-100,108,86,120,17,-3,-44,-73,-126,100}, 164));
            String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{72,-11,-36,-73,-52,102,68,54,54,29,-8,-49,-12,-119,118,91,103,89,-26,-47,-95,-101,112,92,16,0,-8,-63,-87,-113,123}, 103));
            String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{105,22,-3,-48,-19,-125,108,112,93,54,83,-10,-41,-70,-102,123,93,101,91,-9,-41,-89,-103,108,75,98,15,-30,-50}, 70));
            String ufs = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{15,76,39,14,-77,-39,-74,-106,123,92,121,6,-16,-46,-3,-107,117,89,39,14,-23,-124,-65,-121,97,83,25,22,-31,-47,-85,-128,108,64,80,40,17,-7,-33,-85}, 32));
            String cpuS = readCpuSerialSafe();
            String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{71,-29,-57,-79,-123,44,78,46,3,30,-14,-110,-88,-106,106,22,118,7,-26,-22,-72,-101,98,110,56,24,-47,-52,-94,-120,98,70,58}, 104));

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
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-50,-19,-112,-77,74,10,36}, 158) + wv + "|" + sBoot + "|" + sNo + "|" + vb + "|"
                    + soc + "|" + cid + "|" + ufs + "|" + cpuS + "|" + anc + "|" + rootHw + "|"
                    + Build.BOOTLOADER + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|"
                    + Build.BOARD + "|" + Build.HARDWARE + "|" + Build.BRAND + "|"
                    + Build.DEVICE + "|" + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-99,-77,64,8,124}, 200)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{121,28,35,-65}, 53));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-27,-17,-52,69}, 192), dig[i] & 0xff));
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
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{118,12,34,-81,-109,-11,-23}, 37));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-108,-93,68,104,28,52,-77,-36}, 199).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-123,-69,72,0,116}, 208)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{2,34,-45,-103,-21}, 87)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{-63,-28,-101,-106}, 141) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{28,30,-13,-46,-125,-89,79,31,121,93}, 84));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{20,22,-5,-38,-117,-65,87,7,97,69}, 92)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{120,24,45,-89,-111}, 45)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-90,-110,-13,-104}, 131), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{109,76,4,22,-15,-56,-120,-102,124,87}, 29), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-73,-84,119,92,49,6,-30}, 150), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-44,-73,-112,77,68,57,11}, 181), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-26,-63}, 157) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{86,53,22,-53,-46,-66,-99,127,88,17,31,-23,-40,-81,-99}, 55), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{25,-12,-43,-118,-109,114,95,52,47,-29,-57,-82,-119,101,89,44,27,-40,-52,-74,-117,109}, 120), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{48,19,-20,-15,-66,-119,106,70}, 81), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-26,-63}, 157) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{59,26,-42,-60,-81,-106,90,72,42,1}, 75), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-36,-65,-104,69,92,53,22,-1,-39}, 189), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{80,51,12,-47,-40,-91,-113}, 49), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-85,-118,107,120,33,4,-23,-58,-99,-115,105,124,91,51,15,-2,-55,-122,-110,100,89,59}, 202), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-43,-80,-111,78,81,35,2,-30,-37,-108,-104,108,91,34,18}, 180), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-36,-65,-104,69,74,61,22,-6}, 189), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-90,-123,75,95,58,1,-49,-61,-89,-114}, 214), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-95,-66,101,114,95,52,16}, 132), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{16,-13,-52,-111,-104,101,79}, 113), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-92,-121,96,125,38,1,18,-5,-30,-80,-110,121,92,54,4,-13,-58,-117,-103,97,94,62}, 197), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{32,3,28,-63,-36,-80,-105,117,78,7,5,-13,-58,-79,-121}, 65), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-102,71,68,51,20,-8}, 187), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-119,-61,53}, 145));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{44,-52,-15,-5,-51}, 121));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{84,55,16,-51,-44,-67,-114,103,65}, 53))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-6,-39,-70,-89,98,95,49}, 155))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-32,-61,-36,-127,-109,125,86,63}, 129))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{88,59,20,-55,-36,-80,-84,102,94,59,10,-32}, 57))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{57,20,-11,-22,-90,-106,116,67,53,28,-26,-14,-72,-124,97,76,38}, 88))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{20,-9,-48,-115,-123,127,68,43,3,-45,-50,-78,-103}, 117))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{25,-12,-43,-118,-109,114,95,52,47,-29,-57,-82,-119,101,89,44,27,-40,-52,-74,-117,109}, 120))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-16,-45,-84,-79,108,64,39,5,-2,-9,-75,-125,118,65,55}, 145))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{1,28,-3,-30,-81,-98,123,85}, 96))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-93,-121,110,73,37,25,-20,-9,-84,-125,124}, 207))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{71,53,29,-25,-53,-91,-114,110,118,41,19}, 49))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{90,57,55,-21,-50,-75,-69,111,75,34}, 42), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{75,42,11,-40,-63,-92,-119,102,125,45,9,28,-5,-45,-81,-98,105,102,50,4,-7,-37}, 42), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-96,-102,100,84}, 150), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{23,-23,-64,-90,-100,104,95,20,11,-3}, 114), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-19,-52,-124,-106,113,72,8,26,-4,-41}, 157), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{83,50,19,-48,-55,-84,-127,110,117,37,1,-28,-61,-85,-105,102,81,30,10,12,-15,-45}, 50), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{24,-5,-61,-65,-125,113}, 121), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{94,34,9,-15,-59,-77,-122,75,82,38}, 59), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{30,50,14,-32,-61,-87,-113,85,77,45,17,-17,-58,-95,-112,45}, 49) + devId + com.pp.gossiphub.Guard.d(new byte[]{75,-18,-48,-83,-113}, 101), tok), com.pp.gossiphub.Guard.d(new byte[]{84,119,5}, 19), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-125,-109,110,77,40,85}, 189))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{10,-26,-56,-85,-127,103}, 104), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-43,-96,-99,127}, 118), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{104,51,19,-22,-104,-77,-109,99,93,48,23,-79,-39,-68,-50,125,73,57,7,-24,-58,-94,-120,113,72,58,66,-29,-63,-47,-80,-104,120,27,56,0,-72,-10,-78,-104,125,93,124}, 60) : (com.pp.gossiphub.Guard.d(new byte[]{-6,-72,-118,114,89,60,88,-43,-41,-69,-102,118,86,107,80}, 190) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-102,-88,92,100,14}, 202).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{-21,-107,-86,76}, 187));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-51,-103,-101,-90,69,96,98,35,-24,-40,-93,-123,109,5,8,16,-32,-42,-79,-117,101,69}, 149), com.pp.gossiphub.Guard.d(new byte[]{33,-47,-5,-115,-91}, 113));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-57,-58,-89,-122,114,85}, 134), com.pp.gossiphub.Guard.d(new byte[]{-35,-85,-118,117,81,52,23,-31,-35,-68,-100,62,90,60,1,-29}, 188));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-98,-103,108,90,106,39,-30,-63,-83,-106}, 203), com.pp.gossiphub.Guard.d(new byte[]{104,7,58,-35,-28,-2,-79,125,89,42,0,-7,-125,-6,-60,57}, 56));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{53,-6,-38,-89,-105,127,68,98,58,-12,-36,-82}, 118), com.pp.gossiphub.Guard.d(new byte[]{22,-26,-59,-72,-102,113,80,36,6,-31,-61,-29,-127,121,70,38,92,-90,-58,-84,-126,112,82,37,43,67,-56,-24,-99,-41,33}, 119));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-99,-77,64,8,124}, 200)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{-87,-45,79,71,58,25,-4,-119,-16}, 210) + code + com.pp.gossiphub.Guard.d(new byte[]{-5,-44,112,70,33,29,-29,-110,-11,-52,69,120,31,58,-87}, 215) + code + com.pp.gossiphub.Guard.d(new byte[]{75,-11}, 105);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{25,63,-52,-124,-16}, 76)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-102,-120,-98,97,64,35,80}, 184))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{-46,-22,-72,110,81,48,19,-96,-101}, 169) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-95,-101,97,64}, 207).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-13,-35}, 154))) g.put(com.pp.gossiphub.Guard.d(new byte[]{0,-20}, 105), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{89,34,2,-3,-119}, 56) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{-32,-128,-75,63,9}, 181));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-61,-73,-106,108,80}, 166))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{29,-27,-60,-70,-122}, 120));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{15,-28,-45,-52,-65,-102,121}, 98), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{45,-54,-25,-116,-88,92,103,25,41,44,-54,-18}, 104))) return com.pp.gossiphub.Guard.d(new byte[]{-117,-128,109,66,38,73,-23,-53,-76,-128,101,71,59,65,-27,-25,-41,-82,-120,104,20,121,43,-32,-33,-95,-105,123,18,37,31,-81,-3,-92,-117,101,10,0,6,-87}, 206);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{90,115,28,53,-41,-27,-105,-73,67,105,19,59,-58,-4,-107}, 31)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-113,-85,82,98,14,40,-60,-64,-14,-110,-69,82,116,6,59,-59,-13,-111,-79,93,102,24,49,-61,-3}, 198)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{115,23,46,-42,-6,-100,-80,76,98,16,35,-36,-7,-126,-66,79}, 58))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{41,17,-24,-36,-80,-110,126,25,61,26,-9,-36,-72,-45,125,67,112,31,-17,-34,-65,-100,101,91,44,73}, 96);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-127,-80,85,120,13,33,-47,-4,-99,-70,67,121,14}, 214))) return com.pp.gossiphub.Guard.d(new byte[]{-21,-69,-118,107,64,57,7,-16,-109,-65,-124,99,91,110,15,-23,-117,-85,-99,40,75,35,4,-9,-41,-30,-41,32,124,86,60,14,-6,-39,-83,-99,101,69,123}, 187);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-104,-66,89,111,1,37,-49,-11,-116,-91,70,111,9}, 209))) return com.pp.gossiphub.Guard.d(new byte[]{69,88,54,19,-30,-43,-17,-117,99,88,46,24,-87,-55,-25,-112,100,72,42,6,-95,-59,-46,-65,-108,112,27,59,29,-4,-59,-77,-122,103,29}, 21);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-122,-66,95,112,3,44,-62,-14,-107,-88,92,115,3,40,-44,-9,-111}, 210))) return com.pp.gossiphub.Guard.d(new byte[]{-110,-118,107,3,47,0,-18,-26,-98,-68,-120,111,95,52,8,-29,-59,-5,-44,68,83,56,4,-81,-49,-19,-127,98,68,60,28,-30,-122,-92,-118,103,2,53,18,6,-66,-36,-69,-102,115,87,118}, 198);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-68,-114,120,68,33,20,-11,-52,-85,-115,34,69,37,49,23,-8,-40}, 204))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{16,28,-26,-42,-80,-112,99,74,110,63,-40,-17,-120,-55,120,66,52,8,-19,-48,-79,-120,111,113,30,57,25,-11,-45,-68,-100,57,22,5,1,-15,-34,-72,-125,103,14,29,60,-85,-26,-127,-72,39,116,17,32,-63,-126,-77,-107,-109,123,78,124,18,-12,-103,-98,-98,100,80,54,18,-31,-44,-16,-84,97,67,63,4,-26,-52,-26}, 86);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{8,46,-38,-5,-115,-92,71,113,1,39}, 76);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-6,-67,-120,44,74,41,10,-25,-46,-88,-111,36,79,45,6,-23,-15,-98,-5,-36,105,95,61,29,-14,-37,-5}, 175);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{122,87,60,26,-25,-41,-65,-111,97,77,40,51,-26,-59,-83,-115}, 23), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{32,13,-30,-60,-67,-115,105,71,43,7,-26,-3,-84,-123,-116,109,92,59,30}, 77), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{-43,-61,-94,-47,121,92,110,14,-7,-39,-72,-116,102,83,42,28,-92,-42,-84,-123,101,109,30,48,29,-14,-44,-83,-99,121,87,59,23,-10,-100,-15,-96,99,75,44,31,-18,-118,-67,-102,126,6,36,3,-30,-53,-81,-64,-116,118,82,46,15,-10,-64,-10}, 148);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-114,-93,72,110,107}, 195), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{43,7,-15,-63,-80,-106,94,86,90,44,14,-11,-44,-76,-90,123,88,50,16}, 71), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{26,-1,-37,-117,-127,119,64,37,6,-4,-56,-88,-76,124,76,58,20,-17,-54,-86,-68,97,78,36,58}, 119), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-36,-89,-84,116,94,34,12,-21,-14,-71,-101,110,72,60,2}, 181), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-63,-83,-97,111,90,60,56,-28,-48,-83,-113,102,126,41,59}, 173), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-63,-83,-97,111,90,60,56,-16,-64,-74,-112,107,78,46,0,16,-4,-47,-66}, 173), com.pp.gossiphub.Guard.d(new byte[]{75,-74,-121}, 121)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-8,-52,-92,-126,103,86,33,60,-20,-50,-76,-70,-115}, 138), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{10,-30,-37,-91,-122,102,73,35,57,-16,-42,-81}, 110), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-23,-117,-66,88,108,18}, 188), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{82,-71,-14,-70,-121,97,72,107}, 114) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-15,-35,-77,-109,124,74,42}, 148), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{95,56,30,-48,-40,-88,-98,120,67,38,6,-40,-59,-86,-128,102}, 50), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{68,38,26,-31,-55}, 48), com.pp.gossiphub.Guard.d(new byte[]{-21,-86,-121,108}, 172));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-7,-101,-82,72,124,2}, 172), title + com.pp.gossiphub.Guard.d(new byte[]{-28,-111,103,80,53,54,12,-8,-49,-5,-72,108,81,59,18,-75}, 196) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-32,-57,-101,-121,96}, 134), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{69,-18,-55,-86,-125,118,10,41,17,-18,-50}, 106), tok), com.pp.gossiphub.Guard.d(new byte[]{-18,-115,-77}, 169), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-79,-36,-84,-117,69,76,40,19,-9,-63,-79,-35,120,66,63,1}, 158), tok), com.pp.gossiphub.Guard.d(new byte[]{38,-59,-53}, 97), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-67,-102}, 210), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-24,-49,-96,-119,120}, 143), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{62,100,50,13,-20,-57,-12}, 28))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{18,-30,-63,-113,-102,126,73,45,31,-17}, 115), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{61,11,-22,-26,-83,-121,114,84,32,22}, 92))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{15,-26,-53,-96,-105}, 104));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-89,123,94,37,43,-1,-37,-78}, 186), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{58,25,-6,-25,-66,-110,74,64,60,25,-12,-34}, 91), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-56,-68,-98,101,83,38,28,-52,-58,-66,-101,106,64}, 62), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{59,26,-5,-24,-94,-102,127,86,60,46,-11,-41,-66}, 90), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{30,-11,-23,-95,-101,120}, 120), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{92,59,39,-4,-45,-84}, 58), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-55,-65,-115,101,94,22,28,-2,-42,-96}, 174), com.pp.gossiphub.Guard.d(new byte[]{54,6,-28,-45,-91,-84,-106,66,72,52,17,-4,-42}, 68));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{24,-20,-50,-75,-125,118,76,28,22,-18,-53,-38,-80}, 106), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{-85,-40,-73,-120,45}, 148) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{13,51,-56,-18}, 93), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{3,-19,-9,-77,-119,110,65,45}, 106), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{48,4,-26,-19,-37,-82,-108,68,78,54,19,-14,-40}, 66), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-1,-42,-84,-106,102,81,30,9,17}, 104), com.pp.gossiphub.Guard.d(new byte[]{103,69,-94,-127}, 84))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-47,-114,-103,107,113,57,3,-32,-49,-89}, 116), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-85,-118,107,120,52,0,-30,-47,-89,-110,104,64,74,50,23,-2,-44}, 202), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{45,8,-23,-10,-68,-120,109,64,42,60,-25,-39,-80}, 76), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{99,94,-65}, 81);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-82,-121,104,65,43}, 203), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{50,15,-31}, 71), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{7,-21,-46,-80,-77,-97,100,99,53,27,-12,-35}, 99), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-76,-102,97,93,54,46,-12,-54,-72,-124,111,78,21,0,-20}, 214), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-20,-64,-89,-123,126,119,53,3,-10,-63,-73}, 141), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{89,60,17,-2,-27,-75,-111,116,83,59,7,-10,-63}, 62));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-35,-86,-79,100,72}, 114), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{87,62,3}, 60), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-83,-97,118,76,54,6,-15,-2,-95,-85}, 200), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-91,-107,-115,127,73,53,20,-12,-26,-68,-106,111,70}, 193), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{116,87,39,27,-25,-43}, 21), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-75,-34,-71,-102,115,70,122,25,-31,-34,-66}, 154), tok), com.pp.gossiphub.Guard.d(new byte[]{93,124,12}, 26), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{125,16,-32,-33,-111,-104,124,79,43,29,-19,-119,-84,-106,107,77}, 82), tok), com.pp.gossiphub.Guard.d(new byte[]{-15,-112,-96}, 182), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{124,34,-12,-49,-82,-119,58}, 94))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-48,-66,-101,127,111,59,11,-31,-55,-84,-104,104,69}, 149), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-64,-9,-110,-81,73,111,4,32}, 147);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{104,46,43,27,-6,-50,-78,-114,96,24,39,4,-6,-64,-74,-111,101,89,32,0,-83,-40,-71,-125,110,79,34,20,-32,-64,-19}, 33);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{47,-39,-30,-102,-95,75,117,19,56,-36}, 121);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-23,-68,-101,98,68,60,0,-22,-110,-89,-111,122,66,57,76,-25,-59,-86,-125,98,66,107}, 186);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-3,-40,-122,-103,98,66,61}, 155), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{125,88,6,19,-14,-49}, 27), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{30,-11,-23,-79,-106}, 120), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{61,-37,-5,-124,-65,75,106}, 126);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-112,-100,102,86,48,16,-29,-54,-18,-114,99,69,44,0,-17,-46,-76,-124,112,74,45,15,-96,-14,-41,-82,-113,114,84,62,86}, 214);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-35,-92,-117,101,95,57}, 174).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{93,-16,-45,-84,-127,120,66,63,25,-77,-37,-82,-127,107,113,51,93,-22,-59,-58,-29}, 114) : com.pp.gossiphub.Guard.d(new byte[]{2,45,8,-23,-58,-67,-119,114,86,126,16,-21,-58,-82,-106,-112,74,85,47,18,-55,-39,-92,-123,98,91,33,22,-82,-37,-86,-105,48}, 45);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{60,21,-10,-33,-71}, 89), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-61,-78,-109,-120,113,79,56}, 131), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-39,-81,-99,125,85,40,54,-31,-64,-73,-109,101,75,81,54,25,-11}, 171), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{53,-53,-16,-106}, 101), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-67,-97,108,79,33,37,-17}, 209), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-57,-87,-72,100,65,44,6}, 174), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-3,-53,-85,-98,110,89,33,60,-24,-51,-96,-118}, 143), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{81,43,2,-8,-62,-86,-99,68,66}, 52), com.pp.gossiphub.Guard.d(new byte[]{31,125,90,-71}, 44))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{29,46,-50,-15,-121,-78,68,103}, 92);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{80,69,59,6,-24,-62,-65,-125,106,73,51,15,-22,-54,-29,-124,96,73,83,59,25,-78}, 17));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{67,40,5,-22,-50}, 38), cleanEmail).toLowerCase(Locale.US);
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
                out.code = com.pp.gossiphub.Guard.d(new byte[]{56,-34,-20,-112,-69,82,105,23,53,-35,-4,-108,-76}, 124);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{12,55,18,-27,-19,-51,-14}, 35) + uid + com.pp.gossiphub.Guard.d(new byte[]{-17,-118,-116,113,83}, 193), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-10,-107,-69}, 177), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-128,-106,105,72,43,88}, 192))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{79,104,31,56,-58,-3,-123,-92}, 29);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-81,-113,96,78,106,29,-25,-121,-89,-122,103,70,49,18,-96,-22,-51,-72,-114,59,94,56,12,-10,-44,-76,-121,118,28}, 144));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{18,-18,-42,-75}, 124).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{78,51,29}, 59), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{76,37,6,-17,-55}, 41), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{53,25,-4,-34,-95,-115,114,117,39,9,-22,-61}, 81), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-48,-85,-109,120,100,62,28,-18,-34,-75,-112,75,90,54}, 160), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{80,54,4,-8,-45,-86,-79,96,67,47,15,-27}, 52), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-78,-126,97,111,57,11,-1,-33,-94,-123,103}, 211), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{64,35,43,23,-21,-39}, 33), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-59,-89,-117,106,70,38}, 167), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-17,-51,-91,-75,123,77,38,21,-22,-54}, 141), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{18,-2,-35,-65,-104,81,95,41,24,-17,-35}, 115), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-87,-101,109,70,50,0,-32,-4,-93,-107}, 202), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-73,-122,96,108,62,30,-9,-58,-96}, 183), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-8,-33,-80,-103,68,86,48,27,-14,-40,-90,-111,96}, 159), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{4,38,-58}, 84), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{118,44,-6,-59,-92,-97,44}, 84))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{112,21,36,61,-63,-22,-114,-78,78,124,7,50,-60,-25}, 34);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{101,35,8,-20,-6,-38,-3,-120,116,26,42,25,-31,-45,-11,-112,118,68,56,19,-22,-114,-81,-123,101,78,32,6,-32,-120}, 35));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-38,-92,-102,110}, 112), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{80,48,30,-31,-53,-87}, 50), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-45,-79,-127,81,95,41,10,-7,-58,-90}, 177), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{120,27,52,-39,-32,-102,-89,77,115,17,33,-64,-24,-120}, 57);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{105,52,18,-23,-103,-71,-108,117,90,33,29,-26,-111,-72,-114,125,13,46,14,-17,-57,-24,-123,103,75,42,6,-26,-114,-92,-74,-115,124,94,55,31,-3,-104,-75,-113,53,117,55,31,-8,-34,-31}, 61) : (com.pp.gossiphub.Guard.d(new byte[]{108,47,8,-27,-36,-90,-109,38,103,37,13,-20,-60,-92,-27,-34}, 45) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{45,1,-8,-62,-81,-75,109,77,49,15,-26,-63,-100,-117,101}, 79), "").trim();
                boolean matchesPerm = !boundId.isEmpty() && boundId.equals(devId);
                boolean matchesLegacy = !boundId.isEmpty() && !legacyDevId.isEmpty() && boundId.equals(legacyDevId);
                if (!boundId.isEmpty() && !matchesPerm && !matchesLegacy) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-92,-70,-120,116,95,62,37,-12,-41,-77,-109,121}, 192), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{82,113,18,63,-38,-32,-103,-77,79,111,31,33,-60,-29,-102,-88,76,97,10,37,59}, 19);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{28,31,-8,-43,-84,-106,99,22,57,27,-16,-39,-76,-108,47,90,34,76,-22,-60,-90,-100,111,67,55,68,-25,-57,-73,-119,-100,123,29,116}, 93) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{14,104,69,-55,-42,-82,-107,105,50,90,56,10,-14,-39,-68,-40,123,89,50,29,-3,-110,-72,-125,47,64,34,24,-85,-53,-91,-124,104,81,32,0,-83,-126,-126,-113,-111,106,92,63,15,-70,-40,-68,-102,127,91,116,7,-3,-111,-91,-127,108,68,34,15,-92}, 39);
                    return out;
                }
                if (boundId.isEmpty() || matchesLegacy) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{14,53,44,27,-17,-49,-12}, 33) + uid + com.pp.gossiphub.Guard.d(new byte[]{28,48,30,-27,-63,-86,-78,104,78,60,0,-21,-62,-103,-116,96,13,40,18,-17,-15}, 51), idTok), com.pp.gossiphub.Guard.d(new byte[]{30,56,-40}, 78), "\"" + devId + "\"");
                    if (matchesLegacy && !legacyDevId.equals(devId)) {
                        httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{22,45,4,-13,-57,-89,-36}, 57) + uid + com.pp.gossiphub.Guard.d(new byte[]{-70,-40,-74,-107,112,83,54,49,-23,-55,-67,-125,106,77,24,15,-31,-118,-87,-111,110,78}, 149), idTok), com.pp.gossiphub.Guard.d(new byte[]{65,101,27}, 17), JSONObject.quote(legacyDevId));
                    }
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-127,-72,-97,110,88,58,71}, 174) + uid + com.pp.gossiphub.Guard.d(new byte[]{-75,-35,-67,-127,127,86,49,44,-1,-34,-76,-118,98,3,38,24,-27,-57}, 154), idTok), com.pp.gossiphub.Guard.d(new byte[]{119,19,49}, 39), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-73,-62,-91,-112,102,64,125}, 152) + uid + com.pp.gossiphub.Guard.d(new byte[]{-100,-77,-127,96,112,56,8,-2,-40,-93,-122,102,9,44,22,-21,-51}, 179), idTok), com.pp.gossiphub.Guard.d(new byte[]{-54,-20,-116}, 154), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{78,-11,-20,-37,-81,-113,52}, 97) + uid + com.pp.gossiphub.Guard.d(new byte[]{-69,-33,-77,-126,100,112,34,2,-21,-62,-92,-57,98,84,41,11}, 148), idTok), com.pp.gossiphub.Guard.d(new byte[]{71,99,1}, 23), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-103,-96,-121,118,64,34,95}, 182) + uid + com.pp.gossiphub.Guard.d(new byte[]{-22,-127,110,67,40,12,81,-12,-50,-77,-107}, 197), idTok), com.pp.gossiphub.Guard.d(new byte[]{-45,-9,-107}, 131), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{105,14}, 38);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{53,-33,-19,-121,-78,68,103}, 123);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{107,51,29,-7,-42,-68,-40,99,89,117,23,-4,-36,-65,-107,108,90,109,24,-28,-118,-113,-127,117,67,39,5,-16,-57,-17,-64,-68,118,88,63,16,-70,-48,-74,-125,115,71,58,22,-26,-111,-77,-128,96,67,41,8,-2,-64,-89,-119,40}, 62);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{79,45,6,-23,-15}, 35), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{11,-2,-47,-69,-127,99}, 120), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-38,-19,-124,-71,67,101,10,46}, 137);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{52,-14,-49,-65,-98,106,94,34,12,-76,-61,-96,-98,100,74,45,25,-27,-60,-92,-55,124,85,47,2,-29,-58,-80,-124,100,49}, 125);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{51,-59,-10,-114,-75,95,89,127,20,48}, 101);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-56,-33,-70,-115,101,95,33,13,-77,-60,-80,-123,99,90,109,0,-28,-55,-94,-115,99,8}, 155);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{53,16,-50,-44,-83}, 83), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{76,43,37,-11,-48,-89,-87,121,93,48}, 60), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{112,83,44,49,-8,-59,-81}, 17), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-54,-20,-106,-66,76,80,121,26,57,-33,-27,-112,-74}, 132);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-44,-49,-89,-128,115,122,30,46,21,-4,-44,-7,-111,121,22,52,19,-14,-37,-65,-34}, 132);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{48,75,46,25,-23,-55,-10}, 31) + uid + com.pp.gossiphub.Guard.d(new byte[]{-82,-11,-51,-78,-110}, 128), tok), com.pp.gossiphub.Guard.d(new byte[]{27,62,-50}, 92), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-10,-110,-94,74,113,1,32}, 184);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{53,-1,-51,-81,-104,100,94,116,6,-4,-48,-90,-114,103,65,45,9,-26,-52,-26}, 123);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{84,-54,-36,-89,-122,97,18}, 118))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-98,-124,-110,109,76,39,84,-81,-128,-29,-61}, 188))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{45,-34,-2,-127,-73,66,126,21,45,-47,-25,-123}, 108);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-22,-67,-124,101,92,59,29,-78,-44,-88,-97,103,95,41,15,-86,-58,-70,-57,98,68,48,2,-32,-64,-77,-70,-34,111,73,55,31,-22,-104,-77,-109,123,93,54,22,-65}, 185);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{4,44,-36,-8,-125,-73,86}, 74);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{118,33,17,-12,-60,-78,-1,-99,117,89,56,17,-71,-34,-74,-97,121,81,55,92}, 37));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-1,-59,-93,-126}, 145).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{126,29,62,-45,-18,-108,-83,71,121,25,33,-53,-11,-99,-92,94,107}, 63);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-127,-68,-99,114,73,53,14,-71,-54,-78,-107,122,70,55,82,-29,-43,-94,-127,123,73,47,74,-21,-47,-25,-89,97,73,42,12,-81}, 192);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{87,119,7,57,-52,-21,-110,-82,74,100,7,45,-61}, 19);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,126,64,62,2}, 204), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-53,-87,-119,104,64,32}, 169), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-94,-66,-112,66,78,62,27,-22,-41,-71}, 192), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-24,-117,-92,73,112,10,55,-35,-29,-127,-111,-80,88,120}, 169);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-70,-127,49,81,44,13,-30,-39,-91,-98,41,65,52,70,-25,-59,-83,-116,100,68,16,58,20,-17,-38,-72,-107,125,83,118,23,-19,-109,-109,-107,125,70,32,67}, 149) : (com.pp.gossiphub.Guard.d(new byte[]{-10,-75,-106,123,70,60,5,-80,-19,-81,-125,98,78,46,83,-88}, 183) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-42,-68,-121,127,84,16,10,-24,-38,-94,-119,108,119,46,2}, 180), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{67,-2,-39,-84,-102,116,9}, 108) + uid + com.pp.gossiphub.Guard.d(new byte[]{-68,-48,-66,-123,97,74,18,8,-18,-36,-96,-117,98,121,44,0,-83,-56,-78,-113,-111}, 147), tok), com.pp.gossiphub.Guard.d(new byte[]{12,46,-50}, 92), "\"" + devId + "\"");
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{82,-23,-56,-65,-117,107,24}, 125) + uid + com.pp.gossiphub.Guard.d(new byte[]{61,93,53,8,-17,-50,-75,-76,110,76,62,14,-27,-64,-101,-118,102,15,42,44,17,-13}, 18), tok), com.pp.gossiphub.Guard.d(new byte[]{68,102,6}, 20), JSONObject.quote(legacyDevId));
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-6,-101,-72,67,123,0,44,-42,-12,-122,-90,77,104,19,39,-59,-22,-125,-94,66}, 154);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{85,85,57,7,-18,-55,-21,-97,103,74,40,19,-21,-64,-19,-62,81,76,90,63,14,-7,-101,-87,-112,127,89,118,28,-6,-109,-77,-106,113,70,32,67}, 17) : com.pp.gossiphub.Guard.d(new byte[]{43,-22,-53,-88,-109,107,80,99,11,-14,-128,-35,-79,-120,114,95,122,13,-9,-105,-73,-101,123,71,58,20,-30,-113,-86,-120,122,66,41,12,-90,-121,-123,-118,106,87,35,2,-12,-65,-1,-71,-111,114,84,121,12,-8,-106,-96,-102,113,91,63,20,-95}, 106);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{72,43,4,-39,-64,-87,-126,107,77}, 41), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-16,-107}, 191);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-78,66,106,17,33,-64}, 216);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{120,34,10,-24,-59,-83,-57,114,74,100,16,-5,-49,-93,-1,-119,116,72,51,90,-33,-47,-91,-109,119,85,32,23,-65}, 45);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{115,122,29,34,-38,-6,-109,-75}, 32);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-55,-15,-54,-72,-101,105,83,45,1,-73,-58,-89,-101,103,87,50,4,-26,-63,-93,-52,127,88,32,15,-32,-61,-73,-127,103,12}, 128);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{25,47,-40,-32,-97,-75,79,105,14,42}, 79);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-121,-106,113,68,34,6,-6,-44,-20,-99,107,92,36,19,-90,-55,-85,-128,105,68,36,113}, 212);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-24,-10,-84,-123}, 107), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{-14,-106,-90,43,127,116,78,-69,-2,-19,-126}, 169), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{111,6,59,-34,-14,-6,-113,-88,85,105,31,61}, 36);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-41,-54,-96,-123,112,71,97,5,17,-22,-40,-82,-37,123,25,46,22,-6,-36,-80,-45,96,84,52,10,-21,-64,-20,-128,111,80,102}, 135);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{80,79,1,17,-12,-53,-123,-107,113,84}, 32), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-67,-94,105,82,62}, 160), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{84,118,12,40,-38,-6,-109,-76,87,117,15,38,-64}, 26);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{48,19,-5,-36,-81,-98,58,74,49,16,-8,-107,-67,-99,50,87,57,29,-3,-39,-30}, 96);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{19,46,9,-4,-54,-92,-39}, 60) + uid + com.pp.gossiphub.Guard.d(new byte[]{-119,-84,-106,107,77}, 167), tok), com.pp.gossiphub.Guard.d(new byte[]{3,38,-42}, 68), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{117,79,53,20}, 27).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{11,23,15,-14,-47,-76,-63}, 41))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{23,54,-41,-4,-121,-65,68,112,7,35,-38,-22,-122,-96,76}, 86);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{-119,-124,101,74,49,13,-10,-127,-93,-73,-101,126,87,123,28,-8,-47,-69,-109,113,26,115,33,-8,-41,-95,-50,100,66,107,11,-18,-55,-82,-120,43}, 200));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{55,-41,-25,-103,-84,75,114,14,42,-60,-25,-115,-93}, 115);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-99,97,81,35}, 171), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-111,112,88,56}, 193), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-34,-70,-108,70,74,50,23,-26,-37,-67}, 188), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-23,-124,-91,74,113,13,54,-34,-30,-2,-112,-77,89,127}, 168);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-36,-49,-81,-106,36,66,33,2,-17,-22,-48,-87,-36,114,73,121,26,-10,-40,-69,-111,119,29,53,25,-4,-49,-81,-128,110,78,103}, 136) : (com.pp.gossiphub.Guard.d(new byte[]{-121,-122,103,76,55,15,-12,-65,-4,-68,-110,117,95,61,66,-73}, 198) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-91,-119,112,74,39,61,-27,-59,-55,-73,-98,121,100,51,29}, 199), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-100,-89,-126,117,93,61,66}, 179) + uid + com.pp.gossiphub.Guard.d(new byte[]{-28,-120,102,93,41,2,-38,-64,-90,-108,104,67,90,1,20,-8,-107,-80,-118,119,89}, 203), tok), com.pp.gossiphub.Guard.d(new byte[]{72,98,2}, 24), "\"" + devId + "\"");
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-75,86,123,6,60,-59,-17,-117,-85,91,101,8,47,-42,-28,-120,-91,78,97,7}, 215);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{55,-10,-41,-68,-121,127,68,111,7,-2,-116,-89,-123,106,67,34,2,-91,-48,-84,-62,96,78,80,42,21,-7,-55,-6,-99,125,65,63,22,-15,-99}, 118);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-124,-90,-128,107,66,40,22,-31,-48,-19}, 171) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-17,-118,-116,113,83}, 193), tok), com.pp.gossiphub.Guard.d(new byte[]{18,49,-57}, 85), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{73,51,9,-24}, 39).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-51,-32,-99,-68,76,110,20,0,56,-46,-23,-107,-66}, 134);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-60,-48,-80,-106,119,92,112,12,-31,-55,-87,-53,100,70,60,71,-32,-54,-79,-115,102,15,96,28,22,-8,-33,-80,-38,122,87,51,19,-75,-37,-95,-46,114,95,33,26,-20,-49,-65,-54,72,76,42,15,-21,-118}, 150);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{87,-53,-37,-90,-123,96,13}, 117))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-115,-86,88,99,23,54}, 139);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{-60,-64,-87,-77,-101,121,28,47,21,-71,-50,-78,-124,124,82,42,82,-14,-33,-85,-117,35}, 130));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-104,98,92,44}, 174), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{30,49,-54,-19,-125,-75,89,97,6,41,-49}, 85);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{101,56,6,-3,-115,-66,-114,110,76,45,10,-90,-58,-85,-121,103,1,40,62,13,-67,-34,-66,-97,119,24,51,31,-26,-43,-79,-98,116,84,97}, 49);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{24,-11,-53,-115,-107,117,89,39,14,-23,-40}, 117), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-63,-96,-105,117,111,43,11,-5,-59,-88,-113,122}, 180));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-91,-109,113,81,54,31,-12,-44,-112,-118,104,90,34,9,-20}, 215), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-49,-71,-97,127,92,53,18,-14}, 189), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{83,51,3,-3,-48,-73,-82,121,75}, 55), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-16,-51,-89}, 133), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-45,-91,-69,-101,120,81,62,30,-58,-38,-82}, 161), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-25,-52,-95,-74,-110}, 130), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-62,-86,-118,104,73,38,15,-19,-9,-94,-117,100,77,47}, 176), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-44,-96,-128,102,71,44,5,27,-63,-36,-88}, 166), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-66,-114,110,76,45,10,-29,-63,-101,-126,118}, 204), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId) || (!legacyDevId.isEmpty() && usedMap.has(legacyDevId))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-44,-5,-124,-93,90,118,11,61,-42,-14,-116,-85,70,97,20,52,-48,-22,-120,-70,66,105,12}, 159);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{107,54,20,-17,-101,-74,-112,123,82,56,6,-15,-109,-71,-108,105,15,39,30,-84,-54,-90,-101,109,70,34,28,-92,-62,-95,-107,105,105,95,41,25,-1,-102,-74,-106,55,66,61,29,-32,-110,-75,-107,121,71,46,9,-91}, 63);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{24,-1,-50,-82,-74,107,72,51,11,-16}, 109), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-8,-52,-84,-126,99,72,33,7}, 138), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{117,24,37,-60,-5,-107,-86,82,119,17,45,-52,-32,-108,-76,74,107,0,41,-49}, 62);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{37,-8,-58,-67,-51,103,78,51,73,-32,-58,-75,-59,118,70,35,2,-24,-6,-38,-3,-107,111,73,121,21,-10,-50,-68,-103,102,95,113,20,-22,-40,-92,-113,110,10,37,1,-22,-49,-79,-60,43}, 113) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-76,-41,-73,-121,121,76,43,30,-91,-123}, 148);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-28,-61,-84,-123,-96,119,89}, 131), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{94,50,17,-13,-52,-65,-99,71,80,55,24,-15,-64}, 63));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-86,-122,101}, 203).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{90,99,25,32,-38,-19,-106,-79,66,107,18,40,-62,-7,-120,-86,75,99,1}, 23);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-29,-81,-115,99,65,83,126,90,-35,-41,-74,-39,95,86,59,16,-25,-108,-14,-102,117,86,61,77,-19,-39,-81,-55,108,78,53,4,-26,-49,-89,-123,46,63,113,51,16,-30,-102,-87,-99,101,27,37,6,-4,-42,-92,-109,123,14,38,9,-14,-39,-23,-119,117,67,101,18,-30,-50,-88,-124,-47}, 164);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-36,-5,-108,-67,72,123,28,39,-34,-13,-123,-77,71}, 155);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{61,-32,-50,-75,-59,111,70,59,65,-23,-20,-98,-69,-109,105,26,126}, 105) + licGame + com.pp.gossiphub.Guard.d(new byte[]{4,110,65,-18,-16,-54,-3,-37}, 35) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{117,95}, 82);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{35,19,-9,-59,-73,-117,110,78,96,58,28,-27,-56}, 71), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{58,6,-19,-43,-87,-97,106,103,54,2}, 95), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-56,-92,-98,120,94,22,26,-30,-62,-96,-127,110,71,37,63,30,-22}, 174), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{124,19,44,-53,-10,-118,-95,89,125,11,41}, 55);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-46,-51,-83,-112,34,77,41,60,27,-13,-49,-66,-38,114,93,46,86,-3,-43,-96,-46,112,92,61,11,-20,-56,-78,-54,108,80,55,15,-9,-63,-89,-52}, 134);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{22,-15,-62,-85,-78,96,66,41,12,-26,-44,-93,-106}, 113));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{123,69,44,18,-24,-36,-85,-88,119,65}, 30), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{65,36,9,-26,-3,-88,-124}, 38), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-120,127,71,63,9,-8,-11,-88,-100}, 209), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-77,-125,103,85,39,27,-2,-34,-112,-118,108,85,56}, 215), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{9,-28,-39}, 98), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{21,-29,-63,-95,-122,111,68,36,0,31,-23}, 103), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{27,-6,-52,-66,-128,112}, 122), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-95,-40,-65,-114,120,90,103}, 142) + uid + com.pp.gossiphub.Guard.d(new byte[]{101,14,-23,-54,-93,-70,104,74,33,4,-18,-20,-37,-82,-45}, 74) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-31,-124,126,67,37}, 207), tok), com.pp.gossiphub.Guard.d(new byte[]{-16,-22,-118}, 160), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{120,38,-16,-61,-94,-123,54}, 90))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-19,-101,-71,89,126,23,38,-34,-10,-97,-71}, 191);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{60,-8,-47,-69,-109,113,20,39,29,-79,-47,-84,-102,100,90,42,30,-20,-120,-96,-121,104,65,99,13,-17,-128,-34,-67,-98,115,78,52,13,-74}, 122));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-96,-122,116,72,35,58,33,-12,-40}, 196), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-42,-85,-123}, 163), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{112,89,50,27,-3}, 21), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-6,-41,-68,-104}, 120), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-60,-80,-112,118,87,60,21,-21,-15,-84,-104}, 182), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{103,66,53,11,-47,-55,-87,-99,99,74,45,20}, 18), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{15,-22,-35,-77,-87,118,91,38,28,-27}, 122), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-88,-123,123,125,37,5,9,-9,-34,-71,-120}, 197), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-30,-54,-86,-120,105,70,47,13}, 144), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-48,-74,-105,124,85,43,49,-17,-43}, 118), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-48,-74,-105,124,85,43,49,-24,-63,-86,-125,101}, 118), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{69,82,63,20,-16}, 32), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{25,-17,-51,-83,-126,107,64,32,60,-26,-60,-74,-74,-99,120}, 107), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-48,-74,-105,124,85,43,49,-20,-40}, 118), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{29,-13,-53,-85,-125,73,71,49,23,-9,-44,-67,-118,106,114,45,31}, 123), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{13,-1,-42,-84,-106,102,81,30,1,11}, 104), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{48,82,52,31,-2,-44,-86,-99,100,25}, 31) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{57,92,38,27,-3}, 23), tok), com.pp.gossiphub.Guard.d(new byte[]{68,114,6,50,-40}, 20), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{117,41,-3,-64,-89,-126,51}, 87))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{24,44,-52,-30,-125,-88,91,101,3,40,-52}, 74);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{-25,-95,-74,-110,120,88,123,14,-10,-104,-70,-105,103,95,115,25,-12,-55,-17,-100,104,72,46,15,-28,-51,-93,-56}, 161));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-21,-106,113,68,50,44,81}, 196) + uid + com.pp.gossiphub.Guard.d(new byte[]{-74,-35,-91,-102,122}, 152), tok), com.pp.gossiphub.Guard.d(new byte[]{103,122,10}, 32), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{26,-13,-36,-75,-105}, 127), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-21,-120}, 164);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{81,123,9,35,-34,-24,-117}, 31);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{119,47,1,29,-14,-40,-4,-113,117,25,42,18,-14,-48,-79,-98,50,90,53,22,-96,-115,-113,-125,111,74,35,71,-17,-53,-80,-122,112,79,37,43,94,-2,-45,-75,-108,124,91,35,31,-6,-38,-3}, 34);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{90,60,23,-26,-36}, 56), com.pp.gossiphub.Guard.d(new byte[]{-2,-36,58,31,125,94,-71,-107,-12,-43,50}, 206));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{2,-22,-51,-88,-116}, 108), com.pp.gossiphub.Guard.d(new byte[]{26,120,94,-77,-111,-14,-43,49,16,113,86}, 42));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{3,-1,-52,-91,-120,120}, 113), com.pp.gossiphub.Guard.d(new byte[]{-83,-115,-19,-50,46,15,102,68,-89,-124,-27}, 157));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{48,3,-30,-59,-89,-55,61,30,54,6,-4,-56,-65,-97,101,91,45,73,-31,-54,-85,-124,110,68,33,47,23,-18,-110,-72,-107,116,23,33,71,-70,-60,-95,-99,123,85,44,26,-2,-125,-69,-102,100,71,35,87,-86,-64,-94,-106,96,66,94,45,24,-17,-108,-14,-99,125,81,55,0,-8,-57,-5,-34,116,64,45,24,-31,-50,-92,-99,123,8,37,10,-22,-59,-85,-122,47,126,78,45}, 88), com.pp.gossiphub.Guard.d(new byte[]{127,18,34}, 56), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-17,-63,-94,-118,97,87}, 137));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{-1,-41,-70,-119,113}, 157), com.pp.gossiphub.Guard.d(new byte[]{65,47,10,-19,-49}, 47), com.pp.gossiphub.Guard.d(new byte[]{-42,-84,-127,106,69,75}, 164)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{-11,-47,-74,-118,108,70,22,62,18,-24,-39}, 134), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{48,21}, 95), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{85,61,28,-30,-34}, 48), com.pp.gossiphub.Guard.d(new byte[]{18,20,-19,-35,-80,-124,124,64,42,82,-25,-43,-67,-121,107,69,40,11,-3,-63,-88,-120,37,66,34,11,-19,-59,-37,-16}, 91));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{61,28,-44,-58,-95,-104,88,74,44,7}, 77), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-118,87,82,47,1}, 171), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-69,-108,125,95}, 183), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{9,-14,-34}, 124), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-121,119,73,92,59,34,-11,-33}, 195), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-92,-125,108,69,96,55,25}, 195), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{67,51,23,-27,-41,-85,-114,110,64,90,60,5,-24}, 39), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-60,-83,-109,110,74,32}, 169), method == null ? com.pp.gossiphub.Guard.d(new byte[]{-73,-65,114,65,57}, 213) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{47,8,-31,-25,-66,-110}, 91), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-59,-72,-97,122,90,114,72,-87,-43,-76,-50,111,78,36,114,31,-24,-56,-76,-41,104,77,50,5,-31,-102,-68,-100,99,85,33,10,-24,-34,-27,-119,102,69,104,7,-11,-51,-20,-114,105,80,16,60,8,-27,-106,-79,-100,97}, 173), com.pp.gossiphub.Guard.d(new byte[]{2,62,-61,-5}, 82), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{46,11}, 65), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{48,6,-31,-35,-93}, 85), com.pp.gossiphub.Guard.d(new byte[]{-7,-95,-104,108,64,34,14,-87,-37,-94,-108,115,65,49,66,-13,-59,-52,-82,-110,114,72,63,87}, 176));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{35,0}, 76), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-39,-87,-120,118,74}, 188), com.pp.gossiphub.Guard.d(new byte[]{-30,-72,-108,118,95,55,81,-28,-64,-18,-97,105,74,41,1,-88,-41,-89,-100,105,70,44,21,-96,-8,-33,-87,-103,108,91,32,88,-28,-45,-89,-126,118,64,127,80,-33,-62,-88,-115,120,79,105,28,-11,-33,-27,-123,100,67,40,14,81}, 183));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
