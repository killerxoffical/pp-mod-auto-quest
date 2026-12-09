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
    private static final byte XOR_MASK = (byte) 87;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-103,-115,5,-77,62,17,52,36,-100,-64,-61,124,55,77,-62,-16,-4,103,-122,-95,81,90,-100,-95,-84,-123,-57,72,-93,95,63,24};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{115,102,-18,-55,-67,-79,33,-76,-7,37,45,-76,21,49,-108,-31,-102,124,-66,93,-90,6,73,57,-52,39,77,-42,-115,114,-67,-35};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{-28,23,-99,-67,113,37,-120,22,-15,37,-21,0,-56,66,-38,-119,-100,-1,-31,80,61,77,108,-98,25,52,-35,-17,114,-35,-29,76};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{52,49,8,66,3,10,-81,-17,-32,-27,-18,-51,-37,-38,-52,-94,-23,-81,-79,-79,-118,-124};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-50,-77,-94,-27,67,-5,-21,68,-119,-90,52,-67,-118,-69,-102,-96,99,-126,56,-20,123,-113,85,63};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-55,-15,-103,-38,36,0,98}, 154)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{26,20,-3,-54,-72,-97,113,121,50,28,-8,-42,-86,-99,121,2,51,7,-27}, 91));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{33,23,-30,-33,-70,-100,110,73,56,68,-24,-38,-76,-123}, 83));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{73,52,43,14,-77,-52,-87,-107,97,65,31,25,-26,-64}, 33));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-87,-108,-117,110,78,114,11,-24,-42,-96,-114,94,90,39,7}, 193));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-119,-76,-85,78,98,12,41,-43,-31,-127}, 193));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{92,103,6,33,-61,-16,-98,-65,67,115,19}, 20));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{-119,-27,-63,59,4,125,66,-65,-127}, 184), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{11,-21,-125,-66,-124,104,95,102,6,-24,-63,-74,-116,107,69,110,39,14,-14,-49,-66,-98,55,96,39,25,-26,-47,-73,-80,99,89,43,9,-24}, 111),
                com.pp.gossiphub.Guard.d(new byte[]{29,-3,-103,-92,-102,118,69,124,16,-2,-53,-68,-126,101,79,100,17,-8,-56,-75,-128,96,13,26,17,-17,-20,-37,-71,-76,126,86,41,29,-27,-59}, 121),
                com.pp.gossiphub.Guard.d(new byte[]{17,-2,-35,-31,-99,108,89,57,3,-30,-122,-76,-109,103,87,55,16,-32,-44,-38,-16,-80,79}, 114),
                com.pp.gossiphub.Guard.d(new byte[]{25,-32,-128,-86,-123,127,66,60,10,-87,-54,-74,-108,108,81,36,4,81,-14,-50,-84,-97,52,90,55,5,-13,-101,-103,-110,123,95}, 112),
                com.pp.gossiphub.Guard.d(new byte[]{51,0,-29,-125,-65,-100,99,79,60,73,-11,-60,-86,-121,106,78,47,52,80,-50,-35,-75,-98,81,87,56,29}, 80),
                com.pp.gossiphub.Guard.d(new byte[]{-8,-60,-70,-57,107,70,40,28,-19,-58,-20,-111,105,113,91,115,44,-14,-44,-68}, 140)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{101,25,-6,-56,-91,-54,119,70,46,7,-81,-20,-54,-68,-120,110,73}, 74)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-100,-107,103,70,33,17,-46,-56,-92,-27}, 200))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{69,66,46,13,-24,-34,-101,-125,109,18}, 17).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-122,-72,-107,105,70,107,16,-25,-51,-90,-16,-109,124,76,40}, 169)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-39,-93,-115,105}, 140))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-58,-65,-36,122,92,99,1,-29,-60,-70}, 148))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-39,-80,-80,-115,120,88}, 161))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-76,-106,106,87,38,6}, 168))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-95,-121,122,81,47,44,27,-7}, 196))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{55,19,-5,-53,-94,-108,102,64,33,19,-27,-43}, 91))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{30,-8,-46,-68,-113,99,72,35,5,-26,-61}, 114))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{123,95,55,4,-6,-36,-76}, 23))) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        return false;
    }

    public static synchronized boolean verify(Context ctx) {
        if (ctx == null) return false;
        try {
            if (sVerifiedOk) {
                ApplicationInfo aiFast = ctx.getApplicationInfo();
                if (aiFast == null || (aiFast.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) return false;
                if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) return false;
                if (detectHookFrameworks(ctx)) return false;
                return true;
            }
            Context appCtx = ctx.getApplicationContext();
            if (appCtx == null) return false;
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{123,25,42,-90,-110}, 46));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-51,-72,-103,108,92,52,73,-13,-118,-89,-125,117}, 172));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-51,-29,-112,-40,44}, 152)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-41,-68,-100,119,89,40,64,-25,-33,-92,-124}, 180));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-22,-112,-74,59,7,97,69}, 185));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{26,58,-53,-127,-13}, 79)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-55,-15,-103,-38,36,0,98}, 154));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{45,62,-35,-63}, 96).getBytes(com.pp.gossiphub.Guard.d(new byte[]{119,21,38,82,-90}, 34)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{51,-9,-40,-69,-92,94,116,102,70,-92}, 123));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-86,-119,90,96,6,84,-80,-110}, 141)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-40,-3,-124,-39,86,118,16,93,-63,-5,-116,-67,56,124,42,14,-19,-63,-87,-127}, 153));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{-118,-81,90}, 203)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{109,3,48,-72,-116}, 56));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{18,-83,-58,-96,-108}, 100))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{96,0,53,-65,-119}, 53));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{-30,-49,-47,-72,-108,123,21,48,10,-9,-39}, 129));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{-32,-128,-75,63,9}, 181)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-41,-95,-102,126,85,15,6,-22}, 181), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-8,-62,-96,-124,102,95,41}, 141);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{11,42,-43,-16,-121,-60,105}, 91) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{32,-64,-11,-1,-55}, 117)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{120,27,34,-68}, 52));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{120,76,-87,-30}, 93), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{126,25,32,-94,-98,-3,-36,59,26,121,88,-73,-106,-11,-44,51,18,113,80,79}, 50);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{65,121,17,66,-68,-104,-6}, 18));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{32,-41,-16,-100,-80,88,31,48}, 115).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-51,-29,-112,-40,44}, 152)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-1,-99,-82,42,30}, 170)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{127,26,33,-20}, 51) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-122,-128,109,72,25,33,-55,-107,-13,-45}, 206));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{-31,-91,-122,101,118,12,34,-80,-108,-10}, 169)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-48,-16,-123,-49,57}, 133)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{98,86,-73,-36}, 71), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-64,-65,-79,97,68,59,53,-27,-63,-92}, 176), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-24,-53,-92,-71,96,73,34,11,-19}, 137), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-112,109,71}, 105), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{69,32}, 62) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{127,94,63,36,-5,-43,-76,-104,97,106,38,22,-31,-44,-92}, 30), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{53,16,-15,-18,-73,-114,99,72,19,7,-29,-54,-83,-119,117,64,55,60,-24,-46,-81,-79}, 84), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{41,4,-27,-6,-73,-122,99,77}, 72), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-70,-99}, 193) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{100,67,13,29,-8,-33,-111,-127,101,72}, 20), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{77,40,9,-42,-51,-86,-121,108,72}, 44), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-112,109,71}, 105), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{57,20,-11,-22,-77,-110,127,84,15,3,-25,-50,-87,-123,121,76,59,56,-20,-42,-85,-115}, 88), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,118,107,50,30,-3,-33,-72,-79,127,73,56,15,-3}, 215), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-92,-121,96,125,50,5,30,-14}, 197), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-23,-56,-120,-102,125,68,12,30,-8,-45}, 153), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-102,71,82,59,20,-3,-33}, 187), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-92,-121,96,125,52,9,27}, 197), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-98,67,92,59,20,-3,-24,-70,-100,119,86,60,2,-11,-36,-111,-121,127,68,36}, 191), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{46,13,-18,-13,-86,-122,101,71,48,57,-9,-63,-80,-121,117}, 79), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-78,-81,124,75,44,0}, 147), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{101,27,40,-96,-108}, 48));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-128,-96,85,31,105}, 213));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{68,39,0,-35,-60,-83,-66,-105,113}, 37))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,105,118,61,14,-30}, 204))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-12,-41,-80,-83,127,81,34,11}, 149))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-24,-53,-92,-71,108,64,28,22,-18,-53,-38,-80}, 137))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{43,10,-21,-8,-76,-128,98,81,39,18,-24,-64,-54,-78,-105,126,84}, 74))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-78,-111,114,111,59,1,-26,-55,-91,-75,108,80,55}, 211))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-103,70,95,54,27,-16,-21,-65,-101,114,85,33,29,-24,-33,-108,-128,122,71,41}, 188))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{7,-26,-57,-100,-125,109,76,80,41,34,-18,-34,-87,-100,108}, 102))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-7,-44,-75,-86,103,86,51,29}, 152))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{43,15,-26,-63,-83,-111,100,127,84,59,4}, 71))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{39,21,-3,-57,-85,-123,110,78,22,9,-13}, 81))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-21,-54,-122,-108,127,70,10,24,-6,-47}, 155), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{57,20,-11,-22,-77,-110,127,84,15,3,-25,-50,-87,-123,121,76,59,56,-20,-42,-85,-115}, 88), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-21,-54,-68,-114,112,64}, 138), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-22,-42,-67,-123,121,79,58,55,-26,-46}, 143), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{69,36,44,-2,-39,-96,-80,98,68,47}, 53), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{16,-13,-52,-111,-118,109,70,47,54,-28,-50,-91,-128,106,80,39,18,-33,-11,-51,-78,-110}, 113), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{41,4,-14,-52,-78,-122}, 72), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{56,4,-21,-45,-85,-99,100,105,52,0}, 93), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-126,-82,-118,100,71,45,3,-39,-63,-95,-107,107,66,37,44,81}, 173) + devId + com.pp.gossiphub.Guard.d(new byte[]{11,46,16,-19,-49}, 37), tok), com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-124}, 146), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{66,32,-10,-55,-88,-117,56}, 96))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-87,-117,103,70,34,2}, 203), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{110,94,59,10,-9,-39}, 28), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-51,-48,-66,-123,53,80,54,4,-8,-45,-86,-50,100,95,107,26,-20,-38,-86,-121,107,65,45,22,-19,-39,-97,-68,-100,114,85,63,29,-72,-43,-81,-43,85,87,63,24,-2,-127}, 153) : (com.pp.gossiphub.Guard.d(new byte[]{54,-12,-58,-90,-115,104,12,9,11,-25,-58,-94,-126,63,4}, 114) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-45,-29,-107,-93,-73}, 131).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{33,-33,-4,-102}, 113));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-39,-115,-9,-118,-87,76,22,23,28,-20,-33,-71,-111,57,124,36,20,-30,-35,-89,-119,105}, 129), com.pp.gossiphub.Guard.d(new byte[]{-121,-73,65,119,27}, 215));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{99,34,3,26,-18,-55}, 34), com.pp.gossiphub.Guard.d(new byte[]{56,8,-25,-38,-68,-105,114,70,56,31,-31,-127,-89,-97,100,68}, 89));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{51,-10,-63,-79,-49,64,71,90,48,9}, 102), com.pp.gossiphub.Guard.d(new byte[]{100,3,62,-39,-32,-30,-83,97,69,46,4,-3,-121,-10,-56,53}, 52));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{8,5,-25,-36,-94,-120,113,9,23,27,-15,-59}, 75), com.pp.gossiphub.Guard.d(new byte[]{51,1,-32,-61,-89,-114,109,95,35,6,-26,-120,-84,-106,107,77,121,65,-29,-9,-33,-81,-113,126,78,100,45,-61,-16,-8,-52}, 82));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-30,-126,-77,57,11}, 183)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{-30,-102,-120,-98,97,64,35,80,-85}, 153) + code + com.pp.gossiphub.Guard.d(new byte[]{103,72,-20,-38,-75,-119,119,6,121,64,-55,-12,-21,-114,-35}, 75) + code + com.pp.gossiphub.Guard.d(new byte[]{-77,-51}, 145);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{62,-34,-17,-27,-33}, 107)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-120,-106,-128,115,82,53,70}, 170))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{-10,-114,-108,-126,125,92,55,68,-65}, 141) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{122,70,62,29}, 20).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{95,49}, 54))) g.put(com.pp.gossiphub.Guard.d(new byte[]{29,-9}, 116), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{73,50,18,-19,-103}, 40) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{39,-59,-10,-30,-42}, 114));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-78,-124,103,91,33}, 215))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{93,37,4,-6,-58}, 56));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{63,20,-29,-36,-81,-118,105}, 82), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{81,126,19,56,-36,-16,-117,-75,69,120,30,58}, 20))) return com.pp.gossiphub.Guard.d(new byte[]{-31,-82,-125,104,76,31,63,17,-18,-34,-69,-99,97,23,51,13,-3,-64,-90,-126,62,15,29,26,-27,-33,-87,-127,40,83,41,69,-41,-54,-91,-113,32,86,80,115}, 164);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-118,-89,76,104,28,44,-50,-12,-32,-104,-78,73,117,30}, 168)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{41,49,-56,-4,-112,-78,94,102,20,56,-47,-4,-102,-84,81,99,21,43,-53,-29,-104,-94,75,101,27}, 96)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-115,-83,84,96,12,22,58,-62,-20,-102,-87,74,111,24,36,-47}, 196))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{35,-25,-34,-90,-118,108,64,99,7,-20,-63,-42,-78,-35,115,73,122,9,-7,-60,-91,-126,123,65,54,95}, 106);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{29,44,-55,-20,-103,-75,69,112,17,54,-49,-51,-6}, 74))) return com.pp.gossiphub.Guard.d(new byte[]{54,-28,-41,-80,-107,110,82,91,126,16,-23,-56,-82,-39,122,82,118,20,-32,-109,-66,-108,113,92,58,77,-70,-117,-87,-127,105,85,39,6,-16,-58,-80,-110,46}, 102);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-69,66,114,30,56,-44,-16,-117,-96,77,98,6}, 214))) return com.pp.gossiphub.Guard.d(new byte[]{3,30,-12,-47,-68,-117,45,73,37,30,-20,-38,-25,-121,37,82,34,14,-24,-60,-97,-69,-112,125,82,54,89,-7,-45,-78,-121,113,64,33,95}, 83);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{29,39,-56,-7,-120,-91,77,123,30,33,43,-54,-8,-111,-85,78,106}, 73))) return com.pp.gossiphub.Guard.d(new byte[]{75,81,50,92,-10,-37,-73,-127,55,87,33,0,-10,-33,-95,-124,124,0,109,59,-22,-61,-67,-56,102,6,40,13,-19,-41,-75,-123,-33,127,83,56,91,-18,-53,-95,-41,119,82,53,26,-4,-97}, 31);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-91,-111,97,95,56,3,-4,-57,-94,-126,43,78,44,6,-18,-61,-95}, 213))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-64,-52,-74,-122,96,64,51,58,94,-49,-24,-97,-72,57,72,50,4,-8,-35,-96,-127,120,95,33,78,-23,-55,-91,-125,108,76,105,70,-43,-47,-95,-114,104,83,87,126,45,-52,-101,-106,-79,72,23,4,33,-48,-15,-14,-125,101,67,43,30,-84,-62,-92,-55,78,78,52,0,-26,-62,-79,-124,32,92,81,51,15,-12,-42,-68,-42}, 134);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{-35,-3,-121,-92,80,119,18,38,-44,-12}, 153);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-27,-68,-117,45,77,40,9,-26,-35,-87,-110,37,72,44,5,-24,-50,-97,-8,-35,110,94,62,28,-3,-38,-8}, 176);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-11,-42,-65,-101,96,86,60,16,-2,-52,-85,-78,97,68,46,12}, 152), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-19,-2,-41,-77,-120,126,84,56,22,-12,-45,-118,-103,118,65,34,17,-24,-53}, 128), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{125,43,10,-71,-47,-92,-42,118,65,33,0,-12,-34,-69,-126,116,12,62,4,-19,-51,-75,-58,104,69,42,12,-11,-59,-47,-65,-109,127,94,116,89,-56,-37,-77,-108,103,86,114,5,-30,-42,-18,-116,107,74,35,7,-88,-44,-82,-118,118,87,46,24,-82}, 60);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-41,-8,-111,-71,66}, 154), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-87,-123,119,71,50,20,32,-24,-40,-82,-120,115,86,54,40,-11,-38,-80,-106}, 197), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-72,-99,125,109,35,21,-2,-37,-92,-98,110,78,22,30,-30,-44,-74,-115,108,76,30,3,16,-6,-40}, 213), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{69,56,53,-17,-57,-75,-123,96,123,54,18,-27,-63,-53,-69}, 44), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{4,-26,-46,-96,-105,119,125,35,21,22,-14,-39,-125,-110,126}, 104), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{18,-4,-56,-66,-119,109,103,33,19,-25,-57,-70,-99,127,111,33,15,-32,-55}, 126), com.pp.gossiphub.Guard.d(new byte[]{-112,-17,-48}, 162)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{78,62,22,-4,-39,-92,-109,74,90,60,6,-12,-61}, 60), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{73,35,28,-28,-59,-89,-122,98,122,49,17,-18}, 45), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-5,-99,-88,74,126,12}, 174), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{-8,-33,84,64,61,31,-10,-111}, 216) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-24,-62,-86,-120,101,77,35}, 141), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{-14,-41,-77,-93,109,95,43,11,-2,-39,-69,-85,112,93,53,21}, 159), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{-59,-71,-101,98,72}, 177), com.pp.gossiphub.Guard.d(new byte[]{80,87,56,17}, 23));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{24,60,-49,-21,-99,-83}, 77), title + com.pp.gossiphub.Guard.d(new byte[]{-91,-42,-90,-109,116,73,77,59,14,-68,-7,-81,-112,116,83,118}, 133) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-45,-74,-84,118,83}, 181), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-7,-110,117,94,55,2,-66,-59,-67,-126,98}, 214), tok), com.pp.gossiphub.Guard.d(new byte[]{-115,-84,92}, 202), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-114,-95,-81,-114,66,73,43,30,-8,-52,-78,-40,127,71,60,28}, 161), tok), com.pp.gossiphub.Guard.d(new byte[]{122,25,47}, 61), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{76,41}, 35), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-41,-82,-125,104,95}, 176), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-72,-26,-80,-125,98,69,118}, 154))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{125,75,42,38,-19,-57,-78,-108,96,86}, 28), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{79,61,28,-44,-33,-71,-116,102,82,32}, 46))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{17,-12,-39,-74,-127}, 118));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-57,-90,-86,120,91,34,46,-4,-58,-83}, 183), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-86,-119,106,119,46,2,-38,-48,-84,-119,100,78}, 203), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{25,-12,-43,-118,-122,118,84,35,21,-4,-58,-110,-104,100,65,44,6}, 120), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-39,-76,-107,74,64,60,25,-12,-34,-112,-117,117,92}, 184), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{37,0,-34,-44,-48,-75}, 67), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-50,-108,-127,108,81}, 141), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{27,-23,-37,-73,-116,72,66,44,4,-10}, 124), com.pp.gossiphub.Guard.d(new byte[]{-31,-41,-73,-126,106,93,37,51,-1,-59,-94,-115,105}, 147));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-90,-106,116,67,53,28,-26,-14,-72,-124,97,76,38}, 212), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{4,49,28,-31,-118}, 59) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{3,61,-62,-28}, 83), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{69,47,53,-3,-57,-84,-125,107}, 44), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{1,-9,-41,-94,-118,125,69,19,31,-27,-62,-83,-119}, 115), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{52,8,-1,-57,-65,-119,120,117,32,6}, 81), com.pp.gossiphub.Guard.d(new byte[]{-30,-58,63,30}, 209))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-117,88,79,33,59,-9,-51,-86,-123,-111}, 170), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,105,118,58,2,-32,-41,-95,-112,106,126,52,48,21,-8,-46}, 204), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-50,-74,-109,114,88,10,17,-21,-62}, 62), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{8,119,72}, 58);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-77,-104,124}, 148), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-93,-100,112}, 214), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-80,-102,97,65,60,14,-9,-14,-94,-118,103,76}, 212), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{19,-1,-38,-96,-119,83,79,47,31,-31,-60,-93,-70,109,71}, 113), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-48,-68,-125,97,90,19,25,-17,-38,-83,-109}, 177), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-96,-121,104,65,28,14,-24,-61,-38,-80,-114,121,72}, 199));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{39,62,19,-8,-29,-78,-98}, 64), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-70,-107,118}, 209), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{58,6,-19,-43,-87,-97,106,103,54,2}, 95), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-59,-75,-83,-97,105,85,52,20,-58,-36,-74,-113,102}, 161), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{23,-10,-64,-70,-124,116}, 118), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{102,15,-26,-53,-96,-105,45,72,50,15,17}, 73), tok), com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-124}, 146), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-17,-66,-114,109,99,46,10,-3,-39,-93,-109,59,94,32,29,-1}, 192), tok), com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-97}, 141), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{85,-55,-35,-96,-121,98,19}, 119))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-62,-90,-116,105,113,97,41,25,-9,-33,-66,-118,118,91}, 163), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-18,-103,-72,69,127,25,62,-38}, 189);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-123,117,72,60,4,-8,-46,-22,-103,122,72,50,0,-25,-41,-85,-114,110,63,74,47,21,-4,-35,-68,-118,114,82,123}, 179);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-107,-93,84,108,107,1,59,-35,-14,-106}, 195);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-28,-77,-106,97,65,59,5,-23,-113,-72,-116,121,71,62,73,-28,-56,-91,-114,97,71,108}, 183);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{7,-30,-64,-33,-88,-120,115}, 97), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{115,86,12,25,-12,-55}, 21), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-77,-106,76,86,51}, 213), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-99,-67,70,125,5,36}, 188);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{51,-3,-63,-73,-109,113,92,43,77,-17,-60,-92,-113,97,64,51,23,-27,-41,-85,-114,110,63,83,52,15,-24,-45,-73,-97,57}, 117);
            return out;
        }

        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty() && cleanEmail.contains("@")) {
            cleanName = cleanEmail.substring(0, cleanEmail.indexOf('@'));
        }
        String devId = getDeviceId(ctx);
        String devModel = (Build.MANUFACTURER + " " + Build.MODEL).trim();
        String appVer = getAppVerSafe(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-36,-89,-118,98,94,58}, 175).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{-103,-76,-105,112,93,36,30,-5,-35,-9,-97,98,77,39,61,-9,-103,-82,-127,122,31}, 182) : com.pp.gossiphub.Guard.d(new byte[]{66,-19,-56,-87,-122,125,73,50,22,-66,-48,-85,-122,110,86,80,10,21,-17,-46,-119,-103,100,69,34,27,-31,-42,-18,-101,106,87,112}, 109);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-116,97,118,82}, 194), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-21,-37,-86,-117,96,89,39,16}, 155), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{81,39,21,-11,-19,-48,-114,-103,120,79,43,29,-61,-39,-66,-111,125}, 35), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{112,112,13,41}, 32), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{127,93,50,17,-29,-25,-87}, 19), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{12,-32,-9,-83,-118,101,113}, 101), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-73,-127,101,80,36,19,23,-54,-46,-73,-98,116}, 197), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{10,-10,-35,-91,-103,111,90,1,9}, 111), com.pp.gossiphub.Guard.d(new byte[]{-108,-16,-43,52}, 167))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-55,-14,-110,-83,91,102,16,51}, 136);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{-105,-128,96,91,55,31,-28,-58,-83,-116,120,66,37,7,-88,-63,-89,-116,104,70,38,79}, 214));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{31,-12,-39,-66,-102}, 122), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-10,-108,-90,70,109,8,51,-55,-21,-121,-90,66,98}, 178);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{96,27,-2,-55,-71,-103,38}, 79) + uid + com.pp.gossiphub.Guard.d(new byte[]{-75,-48,-86,-105,121}, 155), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{112,19,33}, 55), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-16,-82,120,91,58,29,-82}, 210))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{63,-40,-17,-120,-74,77,117,20}, 109);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{20,14,30,-4,-47,-71,-37,110,86,120,22,-11,-42,-79,-128,97,17,37,28,-21,-33,-20,-113,107,93,41,5,-25,-42,-95,-51}, 65));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{23,-19,-37,-70}, 121).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{108,81,51}, 25), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{53,2,-17,-60,-96}, 80), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{85,57,28,-2,-63,-83,-110,85,71,41,10,-29}, 49), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{57,21,-20,-42,-77,-87,113,81,37,27,-14,-43,-112,-121,105}, 91), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{37,5,9,-9,-34,-71,-92,119,86,60,18,-6}, 65), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-54,-70,-103,87,81,35,23,-9,-54,-83,-113}, 171), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{45,8,-2,-64,-66,-126}, 76), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-35,-65,-109,114,94,62}, 191), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{71,37,13,-35,-45,-91,-66,-115,114,82}, 37), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{39,9,-24,-52,-75,-66,114,122,77,56,8}, 70), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{66,50,58,31,-23,-39,-65,-91,120,76}, 33), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{41,5,-16,-42,-98,-116,-112,121,84,50}, 69), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{120,95,48,25,-60,-42,-80,-101,114,88,38,17,-32}, 31), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{48,42,-54}, 96), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-79,101,88,63,26,-85}, 207))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{71,96,23,48,-50,-25,-99,-89,89,105,20,47,-37,-6}, 21);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{19,21,-6,-34,-76,-108,47,90,34,76,-8,-53,-65,-115,39,66,32,18,-22,-63,-92,-64,-99,119,83,56,18,-12,-34,-10}, 85));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{69,32,22,-24,-42,-38}, 36), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-11,-41,-69,-102,118,86}, 151), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-7,-37,-73,-89,101,83,52,7,-4,-36}, 155), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{20,55,-48,-3,-124,-66,91,113,15,45,-59,-28,-116,-84}, 85);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{98,61,29,-32,-110,-80,-109,108,65,56,2,-1,-118,-95,-119,116,6,39,1,-26,-52,-31,-126,-98,112,83,57,31,-75,-35,-79,-124,119,87,56,22,-10,-111,-78,-106,46,108,40,6,-29,-57,-26}, 54) : (com.pp.gossiphub.Guard.d(new byte[]{37,-32,-63,-82,-107,-111,106,29,30,26,-12,-41,-67,-109,44,21}, 100) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{77,33,24,-30,-49,-107,-115,109,81,47,6,-31,-4,-85,-123}, 47), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{56,30,-20,-48,-69,-110,73,88,59,23,-9,-35}, 92), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{30,61,-34,-13,-114,-76,77,103,19,51,-61,-3,-112,-73,78,124,0,45,-58,-23,-113}, 95);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-118,-119,106,71,50,8,-15,-124,-81,-115,98,75,90,58,93,-24,-44,-6,-104,118,88,34,29,-15,-63,-14,-107,117,89,39,14,-23,-117,-30}, 203) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{-101,-1,-48,66,91,33,24,-30,-121,-83,-115,113,79,38,1,-93,-50,-82,-121,-106,112,29,53,8,-70,-41,-73,-125,54,84,56,31,-3,-58,-75,-117,32,13,15,4,-28,-35,-87,-124,114,5,37,7,-17,-56,-82,-1,-118,114,28,46,20,-5,-47,-71,-110,59}, 178);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{91,-26,-63,-76,-126,124,1}, 116) + uid + com.pp.gossiphub.Guard.d(new byte[]{7,37,9,-16,-54,-89,-67,101,69,73,55,30,-7,-28,-77,-99,54,93,37,26,-6}, 40), idTok), com.pp.gossiphub.Guard.d(new byte[]{-110,-76,84}, 194), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{122,1,-32,-41,-93,-125,32}, 85) + uid + com.pp.gossiphub.Guard.d(new byte[]{-119,-95,-127,117,75,34,5,32,-13,-46,-72,-98,118,23,50,4,-7,-37}, 166), idTok), com.pp.gossiphub.Guard.d(new byte[]{-31,-123,-69}, 177), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-3,-124,99,74,60,30,-93}, 210) + uid + com.pp.gossiphub.Guard.d(new byte[]{-83,-64,-80,-81,-95,107,89,41,9,-16,-41,-71,-40,127,71,60,28}, 130), idTok), com.pp.gossiphub.Guard.d(new byte[]{-63,-27,-101}, 145), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{112,11,-18,-39,-87,-119,54}, 95) + uid + com.pp.gossiphub.Guard.d(new byte[]{-123,-91,-119,116,82,26,8,-20,-59,-88,-114,-47,116,78,51,21}, 170), idTok), com.pp.gossiphub.Guard.d(new byte[]{19,55,-43}, 67), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{12,55,18,-27,-19,-51,-14}, 35) + uid + com.pp.gossiphub.Guard.d(new byte[]{-121,-94,-117,100,77,47,76,-21,-45,-48,-80}, 168), idTok), com.pp.gossiphub.Guard.d(new byte[]{-111,-75,-85}, 193), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-18,-117}, 161);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{33,-53,-7,-109,-82,88,123}, 111);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-30,-72,-108,118,95,55,81,-28,-64,-18,-114,99,69,36,12,-21,-45,-26,-111,107,3,4,8,-14,-6,-36,-68,-113,126,20,121,59,-1,-45,-74,-97,51,91,63,4,-22,-36,-93,-119,127,10,42,7,-23,-56,-96,-121,119,75,46,14,81}, 183);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{21,-9,-48,-65,-101}, 121), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{93,36,11,-27,-33,-71}, 46), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{18,37,60,-63,-5,-99,-78,86}, 65);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-47,-39,-94,-112,115,65,59,5,-23,-113,-66,-97,99,95,47,10,-4,-50,-87,-117,36,87,48,8,-25,-8,-37,-81,-103,127,20}, 152);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{63,-55,-14,-118,-79,91,101,3,40,-52}, 105);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{123,34,5,-16,-42,-86,-106,120,0,73,63,8,-16,-49,-6,-107,119,84,61,16,-16,-99}, 40);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-19,-75,-110}, 116), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-56,-89,-87,121,92,35,45,-3,-39,-84}, 184), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-53,-104,-109,108,64}, 106), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-120,-86,80,124,14,46,-57,-40,-5,-103,-93,82,116}, 198);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{109,48,30,-5,-54,-67,-41,101,92,51,29,-78,-40,-66,-49,111,74,45,2,-28,-121}, 61);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{51,78,41,28,-22,-60,-7}, 28) + uid + com.pp.gossiphub.Guard.d(new byte[]{-70,-39,-95,-98,126}, 148), tok), com.pp.gossiphub.Guard.d(new byte[]{-109,-74,70}, 212), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{119,29,35,-55,-16,-122,-95}, 57);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-45,-39,-81,-115,118,74,60,86,-32,-38,-78,-124,112,89,35,15,-17,-64,-82,-60}, 157);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-90,-4,-86,-107,116,111,28}, 132))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{116,42,-4,-57,-90,-127,50,21,122,93,-67}, 86))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-62,-9,-107,-88,-96,91,101,12,50,-56,-4,-100}, 131);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{54,-31,-48,-79,-120,111,113,30,56,4,-21,-45,-85,-99,115,22,58,6,-77,-42,-80,-124,110,76,44,31,-18,-118,-69,-99,107,67,54,68,-25,-57,-81,-119,-102,122,19}, 101);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-26,-126,-78,90,97,17,48}, 168);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{108,59,15,-22,-34,-88,-39,123,95,51,22,-1,-109,-76,-112,121,67,43,9,-94}, 63));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{84,44,20,-5}, 58).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{13,40,-55,-26,-99,-87,82,122,10,44,-42,-2,-122,-112,-85,83,120}, 76);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{96,35,60,17,-24,-46,-81,-38,107,93,52,25,-25,-48,-13,-128,116,93,32,24,-24,-56,-21,-120,112,8,6,2,-24,-51,-83,-52}, 33);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{31,63,-49,-15,-108,-77,74,118,18,60,-33,-11,-117}, 91);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-55,-92,-110,108,82,38}, 168), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{121,91,55,22,-14,-46}, 27), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-1,-35,-75,-91,107,93,54,5,-6,-38}, 157), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{109,8,41,-58,-3,-119,-78,90,102,2,44,-49,-27,-5}, 44);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-102,-123,101,88,106,8,-21,-60,-87,-112,106,87,98,8,-13,-65,-36,-68,-110,117,95,61,87,-13,-33,-90,-107,113,94,52,20,-81,-52,-76,-52,74,78,36,1,-23,-120}, 206) : (com.pp.gossiphub.Guard.d(new byte[]{-119,-124,101,74,49,13,-10,-127,-126,-66,-112,115,89,63,64,-71}, 200) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{35,15,10,-16,-39,-125,-97,127,79,49,20,-13,-22,-67,-105}, 65), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{25,52,-43,-6,-127,-67,70,110,20,42,-40,-28,-113,-82,85,101,7,36,-51,-32,-128}, 88);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-110,-112,98,90,49,20,-80,-38,-96,-113,99,94,36,13,-90,-121,-106,-119,97,66,49,4,-96,-20,-41,-70,-110,59,83,55,88,-10,-47,-76,-99,125,28}, 214) : com.pp.gossiphub.Guard.d(new byte[]{117,48,17,-2,-59,-95,-102,45,69,56,74,-21,-57,-78,-120,97,4,55,13,-95,-63,-47,-79,-119,116,94,40,89,-4,-46,-96,-100,119,86,124,81,-45,-64,-96,-103,109,72,62,73,-55,-61,-85,-116,106,3,54,14,-96,-22,-48,-65,-107,117,94,119}, 52);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-25,-58,-89,-68,103,76,33,54,18}, 134), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{81,118}, 30);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-55,-29,-111,-69,70,112,19}, 135);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{103,63,17,-19,-62,-88,-52,127,69,105,27,-2,-56,-90,-60,116,75,53,8,95,-40,-44,-82,-98,120,88,43,18,-72}, 50);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-62,-11,-116,-79,75,109,2,38}, 145);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{38,-32,-39,-87,-116,120,64,60,30,-90,-43,-74,-116,118,68,35,43,23,-14,-46,-5,-114,107,81,48,17,-16,-58,-74,-106,63}, 111);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-33,-23,-110,-86,81,123,5,35,-56,-20}, 137);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-108,-125,102,81,49,11,-11,-39,-97,-88,-100,105,87,46,89,-12,-40,-75,-98,113,87,124}, 199);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-111,77,85,50}, 212), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{-97,-67,67,12,26,111,83,-92,-29,-10,-89}, 196), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{39,-50,-13,-106,-70,66,119,16,45,-47,-25,-123}, 108);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-120,-101,115,84,39,22,-78,-44,-66,-101,107,95,108,10,-86,-33,-87,-117,111,65,100,17,-25,-59,-91,-70,-109,61,87,62,3,-73}, 216);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{64,63,49,-31,-60,-69,-75,101,65,36}, 48), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-93,-128,-117,116,88}, 130), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-57,-25,-109,-71,73,107,4,37,-60,-28,-32,-105,-77}, 137);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{4,31,-9,-48,-93,-118,46,94,37,12,-28,-119,-95,-119,38,67,45,17,-15,-43,-18}, 84);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{69,-4,-37,-94,-108,118,11}, 106) + uid + com.pp.gossiphub.Guard.d(new byte[]{59,94,32,29,-1}, 21), tok), com.pp.gossiphub.Guard.d(new byte[]{54,-43,-5}, 113), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-90,-110,106,73}, 200).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-76,-22,-68,-121,102,65,114}, 150))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-11,-112,-79,94,101,1,58,-46,-27,-123,-68,72,100,14,34}, 180);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{104,43,4,-23,-48,-86,-105,34,66,40,58,29,-10,-100,-67,-101,112,84,50,18,-69,-108,-128,-101,118,94,111,7,-29,-116,-86,-115,104,65,41,72}, 41));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{98,0,50,-54,-31,-124,-65,-67,95,115,18,62,-34}, 38);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{121,84,34,28,-30,-42}, 24), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-74,-110,124,95,53,11}, 212), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-55,-87,-71,119,65,34,17,-18,-50}, 137), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{18,49,-46,-1,-102,-96,89,115,9,43,-57,-26,-126,-94}, 83);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{1,28,-6,-63,-15,-111,108,77,34,25,-27,-34,-23,-127,116,6,39,5,-19,-52,-92,-124,-48,122,84,47,26,-8,-43,-67,-109,56}, 85) : (com.pp.gossiphub.Guard.d(new byte[]{28,31,-8,-43,-84,-106,99,22,23,21,-3,-36,-76,-108,53,14}, 93) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{5,-23,-48,-86,-121,93,69,37,41,23,-2,-39,-124,-109,125}, 103), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{46,-51,-18,-125,-66,68,125,23,35,-61,-13,-115,-96,71,126,12,16,61,-42,-7,-97}, 111);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-18,-83,-114,99,94,36,29,-88,-50,-75,-59,104,76,33,10,-27,-5,-98,-87,-109,59,91,55,23,-29,-34,-80,-122,51,86,52,6,-26,-51,-88,-62}, 175);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-20,-114,104,67,90,48,14,-7,-56,-11}, 195) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{2,33,25,-26,-58}, 44), tok), com.pp.gossiphub.Guard.d(new byte[]{-22,-119,-65}, 173), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-46,-82,-106,117}, 188).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-115,-96,93,124,12,46,-44,-64,-8,-110,-87,85,126}, 198);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-32,-76,-108,106,75,32,76,-24,-59,-83,-115,39,72,42,16,-93,-60,-82,-107,-111,122,19,124,56,-14,-36,-69,-100,54,86,59,23,-9,-111,-65,-99,46,78,35,5,-2,-56,-85,-109,38,100,32,14,-21,-49,-18}, 178);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{2,96,54,9,-24,-53,-8}, 32))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{72,109,28,53,-55,-16,-122,-95}, 26);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{87,81,38,2,-24,-56,-21,-98,102,8,49,3,-9,-51,-91,-101,33,67,80,58,24,-78}, 17));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{116,87,39,27,-25,-43}, 21), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{28,51,-52,-21,-127,-73,71,127,4,43,-55}, 87);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-99,-128,110,85,101,22,-26,-58,-92,-123,-110,62,94,51,31,-1,-103,-80,-106,101,21,54,22,-9,-33,-16,-117,103,94,45,9,-26,-52,-84,-55}, 201);
                return out;
            }
            if (lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{89,47,13,-19,-62,-85,-128,96}, 43), false)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{24,55,-56,-17,-114,-94,95,105,10,46,-48,-9,-107,-93,65,97,6,47,-60,-28}, 83);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-2,-95,-127,116,6,55,1,-25,-57,-92,-115,-33,125,82,56,30,-70,-47,-71,-124,54,84,56,1,-9,-48,-76,-106,46,79,41,14,-28,-119,-67,-108,99,65,106}, 170);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{12,-21,-60,-83,-72,111,65}, 107), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{87,57,24,-4,-59,-76,-108,80,73,44,1,-18,-39}, 54));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{44,0,-25}, 77).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-98,-89,93,100,6,49,-54,-19,-122,-81,86,108,14,53,-60,-26,-113,-89,69}, 211);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{61,-11,-41,-75,-105,121,20,116,51,-3,-36,-17,-87,108,65,46,25,-82,-120,-84,-125,124,87,99,3,-13,-59,-97,-70,-108,111,90,56,21,-3,-45,-8,-43,91,93,62,8,-80,-33,-85,-97,33,91,56,6,-20,-46,-91,-111,36,72,39,24,-13,-65,-33,-81,-103,59,76,56,20,-2,-46,-5}, 122);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-24,-113,-96,73,116,7,32,-37,-22,-121,-79,71,107}, 175);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{36,-25,-57,-66,-52,96,79,48,72,-18,-43,-27,-126,108,80,97,71}, 112) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-115,-27,-56,105,73,49,68,-92}, 170) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{120,80}, 95);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{23,-25,-61,-79,-101,103,66,34,52,-18,-56,-79,-108}, 115), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{86,42,1,-7,-35,-85,-98,83,74,62}, 51), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{59,21,-23,-55,-83,-89,101,83,49,17,-10,-33,-76,-108,80,79,57}, 93), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-17,-122,-69,94,101,103,14,52,-50,-2,-98}, 164);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-27,-72,-122,125,13,32,2,-23,-52,-90,-108,99,5,47,6,-5,-127,-88,-66,-115,61,93,55,8,-4,-39,-77,-113,53,81,43,2,-8,-62,-86,-118,35}, 177);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-20,-53,-92,-115,88,74,44,7,-26,-52,-78,-123,-116}, 139));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{63,1,-24,-34,-92,-112,103,108,51,5}, 90), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{28,-5,-44,-67,-88,127,81}, 123), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{114,78,37,29,-31,-41,-94,-81,110,90}, 23), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{48,6,-32,-48,-92,-122,97,67,19,15,-21,-48,-69}, 84), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-96,-113,112}, 203), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{77,59,25,-7,-34,-73,-100,124,104,55,1}, 63), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{51,18,-28,-58,-72,-120}, 82), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{107,22,-15,-60,-78,-84,-47}, 68) + uid + com.pp.gossiphub.Guard.d(new byte[]{120,17,-12,-39,-74,-83,125,89,44,11,-29,-33,-82,-103,38}, 87) + licGame + com.pp.gossiphub.Guard.d(new byte[]{108,11,-13,-16,-48}, 66), tok), com.pp.gossiphub.Guard.d(new byte[]{-52,-18,-114}, 156), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{28,2,20,-17,-50,-87,-38}, 62))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-18,-98,-66,92,125,26,41,-45,-11,-102,-66}, 188);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{101,35,8,-20,-6,-38,-3,-120,116,26,56,27,-29,-33,-93,-107,103,87,113,23,-18,-61,-88,-52,100,68,105,9,-28,-59,-86,-111,109,86,111}, 35));
                return out;
            }

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-3,-53,-87,-119,110,71,44,12}, 143), true);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-86,-118,104,73,38,15,-19,-9,-91,-97}, 176), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{26,-30,-62,-96,-127,110,71,37,63,26,-13,-36,-75,-105}, 104), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-76,-99,110,71,33}, 209), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-21,-35,-77,-109,112,89,54,22,-50,-44,-86,-104,100,79,46}, 153), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-7,-49,-83,-115,98,75,32,0,-36,-61,-75}, 139), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{33,15,-9,-41,-73,-67,115,69,91,59,24,-15,-34,-66,-90,121,67}, 71), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{8,-12,-37,-93,-101,109,84,25,4,-16}, 109), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{96,2,-28,-49,-82,-124,122,77,52,73}, 79) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-67,-40,-94,-97,97}, 147), tok), com.pp.gossiphub.Guard.d(new byte[]{-9,-121,-79,71,107}, 167), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{103,59,-21,-42,-75,-112,-35}, 69))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-119,-81,79,108,5,56,-64,-28,-115,-81}, 173);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{119,49,6,-30,-56,-88,-53,126,70,104,10,-25,-41,-81,-61,105,68,57,127,12,-8,-40,-66,-97,116,93,51,88}, 49));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-78,-55,-88,-97,107,75,120}, 157) + uid + com.pp.gossiphub.Guard.d(new byte[]{15,42,44,17,-13}, 33), tok), com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-88}, 190), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-11,-62,-81,-124,96}, 144), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{57,-34}, 118);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-123,-81,93,119,2,52,-41}, 203);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-46,-56,-92,-122,111,71,97,20,16,-66,-49,-71,-97,127,92,53,87,-3,-48,-83,-35,50,114,56,10,-19,-58,-20,-126,100,93,45,21,-24,-64,-80,-61,97,78,46,49,27,-2,-56,-78,-107,119,22}, 135);
            return out;
        }
    }
}
