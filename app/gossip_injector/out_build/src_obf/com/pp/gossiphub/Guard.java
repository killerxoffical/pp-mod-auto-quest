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
    private static final byte XOR_MASK = (byte) -54;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{4,2,-72,0,-85,-122,65,87,17,95,78,-49,-126,-38,87,3,1,-24,27,50,-28,-19,9,50,33,-6,74,-37,54,-24,-118,-117};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{54,118,9,90,-57,102,47,57,63,-119,35,114,-91,-6,-95,121,101,-35,98,-121,-13,3,28,-99,-119,46,57,-103,-16,97,-51,-112};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{-51,89,-92,127,-41,1,-84,1,17,37,-107,91,91,-95,44,72,62,-28,23,45,-38,-91,-94,-93,36,86,93,53,-71,-5,-90,44};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{-87,-66,-75,-15,-106,-99,-38,-100,109,122,99,126,110,77,89,81,20,32,44,34,63,51};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{32,62,28,-50,-52,85,-27,85,110,-99,62,63,-7,13,-115,-101,-5,35,-70,121,75,34,-115,-116};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-125,-89,79,0,126,94,-68}, 208)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{11,7,-20,-43,-87,-116,96,110,35,15,-23,-7,-37,-82,-120,53,66,52,20}, 74));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-61,-75,-100,97,88,62,8,-17,-38,-26,-122,116,86,39}, 177));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{65,60,19,-10,-117,-76,-111,109,89,57,23,17,-18,-56}, 41));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-16,-61,-94,-123,103,29,34,3,-1,-41,-73,-91,99,88,62}, 152));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-56,-53,-22,-115,-93,75,104,22,32,-50}, 128));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{89,100,27,62,-34,-13,-101,-72,70,112,30}, 17));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{6,100,66,-70,-125,-4,-63,62,30}, 55), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{26,-8,-110,-87,-107,123,78,121,23,-5,-48,-95,-99,120,84,97,22,-3,-61,-72,-113,109,6,31,22,-22,-41,-90,-122,67,82,86,58,26,-7}, 126),
                com.pp.gossiphub.Guard.d(new byte[]{-74,-108,62,93,33,15,-6,-123,-85,-121,108,85,41,12,-32,-115,-70,-111,111,108,91,57,82,-61,-54,-74,-117,114,82,29,17,-1,-62,-76,-126,124}, 210),
                com.pp.gossiphub.Guard.d(new byte[]{83,32,3,-93,-33,-86,-97,123,65,44,72,-10,-47,-95,-111,117,82,94,42,24,-78,-10,-119}, 48),
                com.pp.gossiphub.Guard.d(new byte[]{-8,-33,-31,-119,100,88,35,31,-21,-122,-85,-107,117,75,48,7,-27,-114,-45,-83,-115,120,21,57,22,-22,-46,-8,-72,117,90,60}, 145),
                com.pp.gossiphub.Guard.d(new byte[]{122,87,58,88,-26,-61,-70,-108,101,30,60,15,-29,-56,-93,-123,102,67,105,53,-28,-54,-89,-86,110,79,84}, 25),
                com.pp.gossiphub.Guard.d(new byte[]{104,84,42,87,-5,-42,-72,-116,125,86,124,1,-7,-63,-85,-61,92,66,36,12}, 28)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{104,22,-9,-53,-96,-51,114,69,83,56,82,-17,-49,-69,-115,109,68}, 71)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{50,-9,-59,-96,-121,115,112,86,58,71}, 102))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{13,10,-10,-43,-80,-122,67,91,53,74}, 89).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{21,41,10,-8,-43,-6,-121,118,94,55,95,-30,-49,-67,-97}, 58)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-78,-127,123,85,49}, 212))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{125,76,53,90,-4,-58,-7,-97,125,94,32}, 26))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{87,62,2,-1,-50,-82}, 47))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{117,75,39,25,-26,-47,-73}, 25))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-49,-83,-112,119,73,54,1,-25}, 170))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-11,-47,-75,-123,96,86,32,6,-29,-47,-69,-117}, 153))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-82,-124,118,69,45,6,-23,-49,-48,-75}, 168))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-1,-37,-77,-128,102,64,40}, 147))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{21,11,56,-80,-124}, 64));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{86,37,6,-15,-57,-95,-34,102,1,42,12,-8}, 55));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-14,-110,-93,41,27}, 167)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-11,-38,-70,-107,123,86,126,5,-3,-62,-94}, 150));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{124,6,44,-95,-103,-1,-33}, 47));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-125,-95,82,30,106}, 214)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{22,44,-62,-113,-13,-43,-55}, 69));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{9,34,-63,-35}, 68).getBytes(com.pp.gossiphub.Guard.d(new byte[]{47,-51,-2,-6,-50}, 122)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{2,4,-23,-60,-107,-83,69,17,119,87}, 74));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{97,37,6,-27,-10,-116,-94,48,20,118}, 41)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-2,-101,-82,51,120,24,58,-73,-25,-99,-74,71,6,2,16,-12,-53,-89,-125,107}, 191));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{24,61,-60}, 89)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{19,49,-62,-114,-6}, 70));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{-63,-8,-111,117,71}, 183))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-20,-116,-79,59,13}, 185));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{37,10,-22,-59,-85,-122,46,117,77,50,18}, 70));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{117,107,24,80,-92}, 32)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{34,42,23,-15,-40,-124,-109,125}, 64), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-15,-51,-87,-113,111,104,80}, 132);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{20,51,-50,-23,-112,-19,-126}, 68) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{21,11,56,-80,-124}, 64)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{28,39,-34,-128}, 80));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{123,77,-82,-29}, 94), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{-27,-128,-73,43,21,116,83,-78,-111,-16,-17,-50,45,12,107,74,-87,-120,-25,-58}, 169);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null || sLiveManifestSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{62,-60,-22,-25,-37,61,17}, 109));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-20,-101,-68,80,71}, 191).getBytes(com.pp.gossiphub.Guard.d(new byte[]{56,-40,-19,-25,-47}, 109)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(sLiveManifestSha);
            kd.update((byte) '|');
            kd.update(unmask(ENC_VAULT_PEPPER));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{98,5,60,-9}, 46) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{10,12,-31,-4,-19,-107,-67,41,15,111}, 66));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{-35,-39,-78,-111,66,120,14,92,-72,-102}, 149)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-104,-72,77,7,113}, 205)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{84,-96,-99,-74}, 113), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{2,-31,-17,-93,-122,125,115,39,3,-22}, 114), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{14,-19,-50,-109,-114,103,72,33,11}, 111), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{49,12,-19,-14,-71,-126,110}, 80), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{19,-6}, 104) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{52,23,-16,-19,-80,-100,99,65,58,51,-7,-49,-70,-115,115}, 85), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-117,88,65,36,9,-26,-3,-83,-119,-100,123,83,47,30,-23,-26,-78,-124,121,91}, 170), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-126,95,108,91,60,16}, 163), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-4,-37}, 135) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,79,67,38,29,-45,-57,-93,-118}, 210), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{92,63,24,-59,-36,-75,-106,127,89}, 61), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-46,-113,-102,103,73}, 115), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{1,28,-3,-30,-69,-102,119,92,7,27,-1,-42,-79,-99,97,84,35,48,-28,-34,-93,-123}, 96), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,118,107,50,30,-3,-33,-72,-79,127,73,56,15,-3}, 215), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{39,6,-25,-4,-79,-124,97,115}, 70), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-72,-105,89,73,44,19,-35,-51,-87,-68}, 200), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-44,-73,-112,77,84,61,14,-25,-63}, 181), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-11,-48,-79,-82,101,70,42}, 148), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-65,-92,125,88,53,18,-55,-39,-67,-112,119,95,35,10,-3,-14,-90,-104,101,71}, 158), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{63,30,-1,-28,-69,-107,116,88,33,42,-26,-42,-95,-108,100}, 94), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-59,-96,-127,94,83,90,63,17}, 164), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-32,-128,-75,63,9}, 181));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-122,91,70,47,0,-23,-13}, 167))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{125,88,57,38,-19,-34,-78}, 28))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{72,43,4,-39,-53,-91,-114,103}, 41))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{46,13,-18,-13,-94,-114,86,92,40,13,-32,-54}, 79))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-76,-105,112,109,35,21,-23,-36,-88,-97,99,117,61,7,-20,-61,-85}, 213))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{52,23,-16,-19,-91,-97,100,75,35,51,-18,-46,-71}, 85))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{59,26,-5,-24,-79,-108,121,86,13,29,-7,-52,-85,-125,127,78,57,54,-30,-44,-87,-117}, 90))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-105,76,83,61,28,-32,-39,-110,-98,110,89,44,28}, 182))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{93,56,25,-58,-53,-78,-105,121}, 60))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{71,35,10,-19,-55,-75,-128,91,72,39,24}, 43))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{82,38,16,-24,-58,-42,-69,-103,67,90,46}, 36))
                .apply();
    }

    public static boolean isDeviceResetAllowed(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verifySignedAccountPrefs(ctx)) return false;
        return ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-27,-60,-116,-98,121,64,16,2,-28,-49}, 149), Context.MODE_PRIVATE)
                .getBoolean(com.pp.gossiphub.Guard.d(new byte[]{93,56,25,-58,-39,-69,-102,122,67,12,0,-12,-61,-86,-102}, 60), false);
    }

    public static boolean isSignedGameLicensed(Context ctx, String gameId) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verifySignedAccountPrefs(ctx) || gameId == null || gameId.trim().isEmpty()) return false;
        try {
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{37,4,-52,-34,-71,-128,80,66,36,15}, 85), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{5,-32,-63,-98,-121,-98,115,88,3,23,-13,-38,-67,-103,101,80,39,44,-8,-62,-65,-127}, 100), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-7,-44,-94,-100,98,86}, 152), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-21,-43,-68,-126,120,76,59,56,-25,-47}, 142), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-98,-78,-114,96,67,41,15,-43,-51,-83,-111,111,70,33,16,-83}, 177) + devId + com.pp.gossiphub.Guard.d(new byte[]{-91,-64,-70,-121,105}, 139), tok), com.pp.gossiphub.Guard.d(new byte[]{-14,-111,-89}, 181), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{96,62,-24,-21,-54,-83,-34}, 66))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{71,37,13,-20,-60,-92}, 37), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{82,90,63,14,-13,-43}, 32), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{118,41,9,12,-66,-39,-71,-115,115,90,61,87,-1,-58,-12,-125,119,67,61,14,-32,-56,-94,-97,102,80,104,5,-25,-53,-86,-122,102,1,34,38,94,-36,-40,-74,-109,119,22}, 34) : (com.pp.gossiphub.Guard.d(new byte[]{-6,-72,-118,114,89,60,88,-43,-41,-69,-102,118,86,107,80}, 190) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-56,-10,-126,-74,92}, 152).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{61,-61,-8,-98}, 109));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-105,-61,69,120,31,58,-92,-27,-94,-110,109,75,39,79,-50,-42,-38,-84,-113,117,95,63}, 207), com.pp.gossiphub.Guard.d(new byte[]{72,118,2,54,-36}, 24));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{15,14,-17,-50,-70,-99}, 78), com.pp.gossiphub.Guard.d(new byte[]{-28,-44,-77,-114,104,67,94,42,20,-13,-43,-11,-109,107,88,56}, 133));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{12,11,-14,-60,-8,-75,116,87,63,4}, 89), com.pp.gossiphub.Guard.d(new byte[]{-110,-79,76,87,110,112,63,-9,-45,-68,-106,99,25,100,90,-93}, 194));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{115,32,0,-7,-55,-91,-98,36,124,62,22,-32}, 48), com.pp.gossiphub.Guard.d(new byte[]{-49,-67,-100,103,67,42,9,-13,-49,-86,-118,44,72,50,15,17,-91,-99,-65,-109,123,75,43,18,-30,-120,-127,-89,84,28,104}, 174));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-16,-112,-91,47,25}, 165)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{80,104,54,-32,-45,-78,-107,38,25}, 43) + code + com.pp.gossiphub.Guard.d(new byte[]{53,26,50,4,-25,-37,-95,-48,43,18,7,58,-39,-4,-21}, 25) + code + com.pp.gossiphub.Guard.d(new byte[]{57,71}, 27);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{44,-52,-15,-5,-51}, 121)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{30,4,18,-19,-52,-89,-44}, 60))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{82,106,56,-18,-47,-80,-109,32,27}, 41) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{36,28,-28,-53}, 74).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-57,-87}, 174))) g.put(com.pp.gossiphub.Guard.d(new byte[]{54,26}, 95), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{-45,-92,-124,103,19}, 178) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{42,-54,-5,-15,-61}, 127));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{47,27,-6,-56,-76}, 74))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{-49,-69,-102,104,84}, 170));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{8,-31,-48,-79,-128,103,122}, 101), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{120,17,58,-45,-11,-121,-78,78,124,7,39,-63}, 61))) return com.pp.gossiphub.Guard.d(new byte[]{-4,-75,-106,127,89,116,18,-2,-61,-75,-114,106,84,108,14,-14,-64,-69,-109,117,11,100,48,-11,-56,-76,-68,-106,61,72,52,90,-54,-47,-80,-104,53,125,61,92}, 185);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{57,-42,-5,-112,-76,72,120,26,32,-52,-12,-98,-91,65,106}, 124)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-46,-12,-113,-71,91,127,17,43,-33,-3,-106,-71,65,113,14,62,-50,-18,-116,-90,83,111,4,40,-48}, 155)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-118,-84,87,97,115,23,57,-61,-21,-101,-86,75,96,25,39,-48}, 195))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{104,46,41,31,-15,-43,-65,-38,124,85,54,31,-7,-108,-68,-128,49,64,46,29,-2,-37,-92,-104,109,6}, 33);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-9,-112,-69,80,126,12,63,-40,-3,-122,-70,67}, 147))) return com.pp.gossiphub.Guard.d(new byte[]{35,-13,-62,-93,-104,97,95,40,75,-25,-36,-69,-109,38,71,33,67,-29,-43,-32,-77,-101,124,79,47,90,-81,-104,-76,-98,116,70,50,17,-27,-43,-67,-99,35}, 115);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-64,-26,-111,-89,73,109,7,61,-60,-19,-2,-105,-79}, 137))) return com.pp.gossiphub.Guard.d(new byte[]{76,87,63,24,-21,-46,-10,-112,122,71,55,3,-80,-50,-18,-101,109,71,35,13,-88,-62,-85,-124,109,79,98,0,-28,-5,-52,-72,-113,104,20}, 28);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{58,-62,-29,-108,-89,72,102,30,57,-60,-16,-105,-89,76,112,107,13}, 110))) return com.pp.gossiphub.Guard.d(new byte[]{-49,-43,-74,-40,122,87,59,13,-77,-45,-91,-124,106,67,61,24,-8,-124,-23,-65,102,79,49,68,-30,-126,-84,-119,-111,107,73,57,91,-5,-41,-68,-41,98,71,45,83,-13,-42,-79,-122,96,3}, 155);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{24,-30,-44,-88,-115,112,81,40,15,17,-66,-39,-71,-107,115,92,60}, 104))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{14,14,-12,-64,-90,-126,113,68,96,13,42,-39,-2,-5,-118,124,74,58,31,-26,-57,-70,-99,127,16,43,11,-29,-59,-82,-114,39,8,23,19,-25,-56,-86,-111,105,0,111,14,93,-48,-13,-118,-39,74,99,18,55,-76,-63,-89,-99,117,92,110,4,-30,-117,-116,-128,122,66,36,4,-9,-58,-30,-94,111,113,77,50,16,-2,-108}, 72);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{48,-42,-30,-125,-75,76,111,25,41,-49}, 116);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{33,-32,-41,-15,-111,108,77,34,25,-27,-34,-23,-124,104,65,44,10,-93,-124,-31,-110,-102,122,88,57,22,-76}, 116);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{23,-8,-47,-71,-126,112,90,50,28,-14,-43,-112,-125,98,72,46}, 122), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{49,26,-13,-41,-84,-110,120,84,58,16,-9,-18,-67,-118,125,94,45,12,-17}, 92), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{62,-18,-51,-4,-110,105,25,59,2,-28,-57,-79,-99,102,93,41,79,-5,-61,-88,-114,120,9,37,6,-17,-53,-80,-122,108,64,46,60,27,-77,-100,-117,-106,124,89,36,19,-75,-64,-95,-117,49,81,40,15,-28,-62,-21,-103,97,71,53,18,-23,-35,-19}, 127);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{47,-64,-23,-15,-118}, 98), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{1,-19,-33,-81,-102,124,120,48,0,-10,-48,-85,-114,110,64,93,50,24,-2}, 109), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-29,-60,-94,-76,120,76,57,18,-17,-41,-95,-121,93,87,37,45,13,-12,-45,-75,-91,122,87,51,19}, 142), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-70,-127,78,86,32,28,-18,-55,-108,-97,121,76,38,18,-32}, 211), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{33,13,-1,-49,-70,-100,88,68,48,13,-17,-58,-98,-119,-101}, 77), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{115,95,41,25,-24,-50,-122,-114,114,68,38,29,-4,-36,-114,-98,110,67,40}, 31), com.pp.gossiphub.Guard.d(new byte[]{99,94,-65}, 81)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{6,-10,-34,-76,-111,124,75,18,2,-28,-34,-84,-101}, 116), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{48,28,-27,-33,-68,-128,111,73,19,30,-8,-59}, 84), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-105,-79,68,94,106,24}, 194), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{57,16,21,3,-4,-40,-73,-46}, 25) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-94,-120,100,70,47,7,-27}, 199), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{30,-5,-33,-113,-103,107,95,63,2,-27,-57,-105,-124,105,65,33}, 115), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{-34,-96,-100,107,67}, 170), com.pp.gossiphub.Guard.d(new byte[]{-111,-108,121,86}, 214));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{68,96,11,47,-39,-23}, 17), title + com.pp.gossiphub.Guard.d(new byte[]{-31,-110,-102,111,72,53,9,-1,-54,-8,-75,99,92,56,23,-78}, 193) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-50,-108,-114,107}, 141), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-116,-91,-128,109,122,77,115,22,-24,-43,-73}, 163), tok), com.pp.gossiphub.Guard.d(new byte[]{-64,-29,-111}, 135), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{75,-30,-46,-79,-65,-118,110,89,61,15,-1,-105,-78,-124,121,91}, 100), tok), com.pp.gossiphub.Guard.d(new byte[]{-115,-84,92}, 202), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{27,-8}, 116), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{51,18,-1,-44,-93}, 84), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{19,15,7,-6,-39,-68,-55}, 49))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{16,-32,-33,-111,-104,124,79,43,29,-19}, 113), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{31,-19,-52,-124,-113,105,92,54,2,-16}, 126))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{51,18,-1,-44,-93}, 84));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{22,-11,-5,-81,-118,113,127,83,55,30}, 102), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-68,-95,116,88,4,14,-10,-45,-78,-104}, 161), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{94,61,30,-61,-55,-65,-97,106,82,37,29,-53,-57,-67,-102,117,65}, 63), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-82,-115,110,115,63,5,-30,-51,-87,-71,96,92,51}, 207), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{39,2,32,-22,-46,-73}, 65), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-81,-77,96,79,48}, 174), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{55,29,-17,-61,-72,-76,126,80,56,2}, 80), com.pp.gossiphub.Guard.d(new byte[]{44,24,-6,-55,-65,-118,112,104,34,26,-1,-42,-68}, 94));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-46,-95,-105,98,88,16,26,-30,-57,-82,-124}, 118), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{113,6,-23,-46,-9}, 78) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-126,-66,67,123}, 210), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-47,-77,-87,97,91,56,23,-1}, 184), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-29,-43,-87,-100,104,95,35,53,-3,-57,-84,-125,107}, 145), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{8,-12,-37,-93,-101,109,84,25,12,-22}, 109), com.pp.gossiphub.Guard.d(new byte[]{107,65,-90,-123}, 88))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-93,-126,99,64,87,57,35,-17,-43,-78,-99,121}, 194), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-67,-94,110,94,60,11,-3,-60,-66,-86,96,92,57,20,-2}, 160), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{80,51,12,-47,-39,-93,-128,111,71,23,2,-2,-43}, 49), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{82,81,-82}, 96);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-81,-124,105,78,42}, 202), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{82,47,1}, 39), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{5,-23,-20,-50,-79,-99,98,101,55,25,-6,-45}, 97), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{42,8,-13,-53,-96,-68,102,68,54,54,29,-8,-29,-78,-98}, 72), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-83,-121,102,70,63,56,-12,-64,-73,-122,118}, 204), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-64,-89,-120,97,124,46,8,-29,-6,-48,-82,-103,104}, 167));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-81,-128,105,116,35,13}, 175), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{39,14,-13}, 76), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{40,20,-5,-61,-69,-115,116,121,36,16}, 77), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{17,-31,-63,-77,-123,121,64,32,50,-24,-54,-77,-102}, 117), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{117,80,38,24,-26,-54}, 20), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-98,-73,-114,99,72,63,69,-32,-38,-89,-119}, 177), tok), com.pp.gossiphub.Guard.d(new byte[]{35,-58,-10}, 100), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{98,13,-5,-38,-106,-99,119,66,36,16,-26,-116,-85,-109,-112,112}, 77), tok), com.pp.gossiphub.Guard.d(new byte[]{54,-43,-5}, 113), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-115,-111,-123,120,95,58,75}, 175))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-51,-91,-114,104,122,48,6,-18,-60,-89,-83,-97,112}, 138), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{41,-36,-5,-120,-80,84,125,31}, 122);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{1,9,-14,-64,-93,-111,107,85,57,127,14,-17,-45,-81,-97,122,76,62,25,-5,-108,-89,-128,120,87,40,11,-1,-55,-81,-60}, 72);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{12,56,-51,-5,-126,-86,82,114,27,61}, 90);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{103,54,17,-28,-62,-90,-102,116,12,61,11,-4,-60,-77,-58,105,75,32,9,-28,-60,-111}, 52);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{28,-5,-25,-74,-125,97,92}, 122), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{90,57,37,-14,-35,-82}, 60), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-98,-124,-99}, 131), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-101,-79,81,106,17,33,-64}, 216);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-32,-84,-106,102,64,32,19,26,-66,-34,-77,-107,124,80,63,2,-28,-44,-96,-102,125,95,112,2,-25,-34,-65,-126,100,78,102}, 166);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{55,10,-27,-49,-75,-81}, 68).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{-6,-107,112,81,62,5,-31,-38,-66,-42,120,67,46,6,-46,-42,-6,-113,102,91,124}, 213) : com.pp.gossiphub.Guard.d(new byte[]{65,-20,-49,-88,-123,124,70,51,21,-65,-41,-86,-123,111,105,81,9,20,-24,-45,-118,-104,107,68,33,26,-26,-41,-19,-102,117,86,115}, 110);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{23,-4,-47,-90,-126}, 114), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{40,22,-27,-58,-93,-100,96,85}, 88), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-57,-79,-121,103,67,62,60,-21,-50,-71,-103,111,125,39,12,-29,-53}, 181), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-126,-66,67,123}, 210), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-40,-75,-108,120,122,54}, 152), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-33,-79,-96,124,89,52,30}, 182), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-64,-94,-111,103,82,40,11,17,-10,-39,-75}, 134), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-48,-84,-125,123,67,53,28,-57,-61}, 181), com.pp.gossiphub.Guard.d(new byte[]{31,125,90,-71}, 44))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{38,-45,-15,-116,-68,71,115,18}, 103);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{6,19,-15,-52,-90,-116,117,73,92,63,9,-11,-44,-76,-39,126,86,63,25,-15,-41,-4}, 71));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-4,-43,-74,-97,121}, 153), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{99,3,51,-51,-32,-121,-66,66,94,112,19,57,-33}, 39);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-90,-35,-76,-125,119,87,108}, 137) + uid + com.pp.gossiphub.Guard.d(new byte[]{60,91,35,0,-32}, 18), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{42,-55,-1}, 109), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-24,-74,96,83,50,21,-90}, 202))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-57,-32,-105,-80,78,117,29,60}, 149);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{116,46,62,28,-15,-39,-5,-114,118,24,54,21,-10,-47,-96,-127,49,69,60,11,-1,-116,-81,-117,125,73,37,7,-10,-63,-19}, 33));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-5,-63,-65,-98}, 149).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-39,-94,-114}, 172), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{91,48,29,-14,-42}, 62), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-63,-76,-106,105,69,58,61,-17,-63,-46,-69}, 137), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{52,26,-31,-35,-74,-82,116,74,56,4,-17,-50,-107,-128,108}, 86), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{47,15,-1,-63,-92,-125,90,73,44,6,-28,-52}, 75), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{81,63,30,-46,-38,-82,-104,122,65,40,8}, 48), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{51,18,-28,-58,-72,-120}, 82), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{43,9,-23,-56,-96,-128}, 73), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-51,-81,-125,83,89,47,8,-5,-56,-88}, 175), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-119,104,76,53,62,-14,-6,-51,-72,-120}, 198), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{75,53,3,-28,-48,-90,-122,94,65,75}, 40), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{125,81,60,26,-46,-64,-92,-115,96,70}, 17), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{83,50,31,-12,-17,-93,-121,110,73,37,25,-20,-37}, 52), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{14,40,-56}, 94), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-127,-107,104,79,42,91}, 191))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-125,-92,75,108,18,59,-39,-29,-99,-83,88,99,23,54}, 209);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{27,29,-14,-42,-68,-100,55,66,58,84,-32,-45,-89,-107,47,74,40,26,-30,-55,-84,-56,101,79,43,0,-22,-52,-90,-50}, 93));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-96,-102,100,84}, 150), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-37,-71,-103,120,80,48}, 185), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{57,27,-9,-25,-91,-109,116,71,60,28}, 91), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{21,48,-47,-2,-123,-95,90,114,14,42,-60,-25,-115,-93}, 84);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-37,-58,-92,-97,43,75,42,11,-24,-45,-85,-112,35,74,32,19,95,-4,-40,-71,-107,58,91,57,25,-8,-48,-80,-36,118,88,35,14,-20,-63,-87,-113,42,75,49,71,-57,-63,-87,-118,108,15}, 143) : (com.pp.gossiphub.Guard.d(new byte[]{55,-10,-41,-68,-121,127,68,111,44,-20,-62,-91,-113,109,18,103}, 118) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-57,-85,-106,108,69,31,59,27,-21,-43,-72,-97,70,81,51}, 165), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-14,-48,-94,-102,113,84,15,2,-31,-55,-87,-121}, 150), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{31,62,-33,-12,-113,-73,76,104,18,48,-62,-6,-111,-76,79,99,1,46,-57,-18,-114}, 94);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{114,49,18,-1,-38,-96,-103,44,71,37,10,-29,-62,-94,-59,112,76,98,0,-18,-16,-54,-75,-103,105,26,61,29,-31,-33,-74,-111,51,26}, 51) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{17,121,86,-40,-63,-65,-122,120,29,43,11,-5,-59,-88,-113,41,68,40,1,-20,-54,-29,-117,114,0,81,49,9,-68,-38,-74,-107,119,64,51,17,-70,-109,-111,-98,126,91,47,14,-8,-117,-85,-115,101,78,40,69,-16,-52,-30,-108,110,125,87,51,24,-75}, 56);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-84,-41,-78,-123,-115,109,18}, 131) + uid + com.pp.gossiphub.Guard.d(new byte[]{-73,-43,-71,-128,122,87,13,21,-11,-39,-89,-114,105,116,35,13,-90,-51,-75,-118,106}, 152), idTok), com.pp.gossiphub.Guard.d(new byte[]{-120,-94,66}, 216), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-28,-97,122,77,53,21,-86}, 203) + uid + com.pp.gossiphub.Guard.d(new byte[]{-22,-128,102,84,40,3,26,-63,-48,-77,-97,127,85,118,29,-27,-38,-70}, 197), idTok), com.pp.gossiphub.Guard.d(new byte[]{-120,-94,66}, 216), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-3,-124,99,74,60,30,-93}, 210) + uid + com.pp.gossiphub.Guard.d(new byte[]{60,83,33,0,-48,-40,-88,-98,120,67,38,6,-87,-52,-74,-117,109}, 19), idTok), com.pp.gossiphub.Guard.d(new byte[]{66,100,4}, 18), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-117,-74,-111,100,82,76,113}, 164) + uid + com.pp.gossiphub.Guard.d(new byte[]{-108,-74,-104,107,67,9,25,-5,-44,-69,-97,62,69,61,2,-30}, 187), idTok), com.pp.gossiphub.Guard.d(new byte[]{12,46,-50}, 92), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-98,-91,-100,107,95,63,68}, 177) + uid + com.pp.gossiphub.Guard.d(new byte[]{52,95,52,25,-2,-38,-5,-98,96,93,63}, 27), idTok), com.pp.gossiphub.Guard.d(new byte[]{9,45,-61}, 89), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{54,-45}, 121);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{80,120,8,36,-33,-21,-118}, 30);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{45,-7,-41,-73,-104,118,18,37,31,-81,-51,-94,-126,101,79,42,28,-89,-46,-86,-60,69,75,51,5,29,-1,-50,-71,-43,58,122,48,18,-11,-34,-12,-102,124,69,53,29,-32,-56,-72,-53,105,70,38,9,-29,-58,-80,-118,109,79,110}, 120);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{70,38,15,-18,-56}, 42), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{98,89,40,0,-8,-36}, 17), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{43,-46,-11,-118,-78,82,123,29}, 120);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-24,-82,-85,-101,122,78,50,14,-32,-104,-89,-124,122,64,54,17,-27,-39,-96,-128,45,88,57,3,-18,-49,-94,-108,96,64,109}, 161);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{13,59,-52,-12,-125,-87,83,117,26,62}, 91);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{44,-5,-34,-87,-119,115,77,33,87,-32,-44,-95,-97,102,17,60,0,-19,-58,-87,-113,36}, 127);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{23,-14,-16,-86,-113}, 113), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{17,-16,-64,-46,-75,-116,68,86,48,27}, 97), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{45,8,-23,-10,-67,-114,98}, 76), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{7,39,-45,-7,-119,-85,68,101,4,36,32,-41,-13}, 73);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{54,-23,-63,-94,-111,100,0,76,55,26,-14,-101,-77,-105,56,86,49,20,-3,-35,-4}, 102);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-73,-62,-91,-112,102,64,125}, 152) + uid + com.pp.gossiphub.Guard.d(new byte[]{85,-16,-54,-73,-103}, 123), tok), com.pp.gossiphub.Guard.d(new byte[]{32,-61,-15}, 103), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-25,-115,-77,89,96,22,49}, 169);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-15,-69,-119,107,84,40,18,-72,-62,-72,-108,98,82,59,29,-15,-51,-94,-120,34}, 191);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-125,-109,110,77,40,85}, 189))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-88,126,65,32,3,-80,-117,-28,-33,63}, 216))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-27,-106,-74,73,127,122,6,45,-43,-23,-97,-67}, 164);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-47,-60,-77,-84,-105,114,82,123,31,-31,-56,-66,-124,112,80,115,29,-29,-112,-85,-113,121,77,41,11,-6,-51,-25,-108,112,72,38,17,-95,-60,-38,-80,-108,121,95,116}, 130);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-31,-117,-71,83,110,24,59}, 175);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{-37,-62,-76,-109,97,81,98,2,-24,-6,-35,-74,-36,125,91,48,20,-14,-46,-5}, 136));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-26,-46,-86,-119}, 136).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{37,-64,-31,-114,-75,-79,74,98,18,52,-50,-26,-98,-72,67,123,16}, 100);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{32,-29,-4,-47,-88,-110,111,26,43,29,-12,-39,-89,-112,51,64,52,29,-32,-40,-88,-120,43,72,48,72,-58,-62,-88,-115,109,12}, 97);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-53,-21,-101,-91,72,111,22,42,-58,-24,-117,-95,71}, 143);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{64,35,43,23,-21,-39}, 33), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{71,37,13,-20,-60,-92}, 37), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-17,-61,-109,-103,111,72,59,8,-24}, 111), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{6,37,-58,-21,-106,-84,85,127,125,31,51,-46,-2,-98}, 71);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{113,44,10,-15,-127,-95,-68,-99,114,73,53,14,-71,-47,-92,-42,119,85,61,28,-12,-44,-32,-118,100,95,42,8,-27,-51,-93,-58,103,93,99,35,-27,-51,-42,-80,-45}, 37) : (com.pp.gossiphub.Guard.d(new byte[]{40,-21,-60,-87,-112,106,87,98,35,-31,-15,-48,-72,-104,33,26}, 105) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{69,41,16,-22,-57,-99,-123,101,105,87,62,25,-60,-45,-67}, 39), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-122,-85,86,108,21,63,59,-37,-21,-107,-72,95,102,20,56,-43,-2,-111,-73}, 135);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{116,42,24,-28,-49,-82,-54,124,70,37,9,-16,-54,-89,-52,33,112,83,59,28,-17,-34,-6,-118,113,80,56,85,-3,-35,-14,-112,119,78,39,3,-94}, 48) : com.pp.gossiphub.Guard.d(new byte[]{-63,-4,-35,-78,-119,117,78,121,17,-28,-106,-73,-101,102,92,53,80,-5,-63,-19,-115,101,69,61,0,-30,-44,-27,-128,102,84,40,3,26,-80,-99,-97,-108,116,77,57,20,-30,-107,-107,-105,127,88,62,79,-6,-62,-20,-98,100,75,33,9,-30,-117}, 128);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{6,-27,-58,-101,-122,111,64,41,51}, 103), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{81,118}, 30);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{55,-35,-29,-119,-80,70,97}, 121);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-47,-51,-93,-125,108,122,30,41,19,-69,-55,-96,-106,116,22,34,29,-25,-38,-15,-74,102,92,40,14,-22,-39,-84,-58}, 132);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-39,-20,-117,-72,64,100,13,47}, 138);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{101,37,30,-20,-49,-75,-113,113,93,99,18,-13,-49,-53,-69,-98,104,82,53,23,-72,-61,-92,-100,115,84,55,3,-11,-53,-32}, 44);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{22,30,43,-47,-24,-124,-68,88,113,27}, 64);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{41,-4,-37,-94,-124,124,64,42,82,-25,-47,-70,-126,121,12,39,5,-22,-61,-94,-126,43}, 122);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-106,-116,101}, 139), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{111,13,51,-68,-22,-1,-61,52,115,102,55}, 52), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-20,-125,-68,91,113,7,48,-43,-42,-20,-104,-72}, 167);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{27,6,-20,-55,-76,-125,37,65,45,22,-28,-46,-97,-65,-35,106,90,54,16,-4,-105,-92,-112,112,86,55,28,-80,-60,-85,-108,34}, 75);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{25,-8,-8,-86,-115,116,124,46,8,-29}, 105), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-95,-68,-99,66,73,50,30}, 192), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-35,-3,-123,-81,67,97,10,43,-50,-18,-106,-95,73}, 147);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{76,87,63,24,-21,-46,-10,-122,125,84,60,81,-7,-63,-18,-117,101,89,57,29,-90}, 28);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{103,18,-11,-64,-74,-112,45}, 72) + uid + com.pp.gossiphub.Guard.d(new byte[]{12,43,19,16,-16}, 34), tok), com.pp.gossiphub.Guard.d(new byte[]{55,-54,-6}, 112), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{88,32,24,-1}, 54).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-65,-29,-77,-114,109,72,117}, 157))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{33,60,-35,-14,-119,-75,78,102,17,57,-64,-12,-104,-70,86}, 96);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{6,5,-26,-53,-74,-116,117,0,92,54,24,-1,-48,-6,-97,121,94,58,16,-16,-99,-14,-94,121,72,32,77,-27,-59,-22,-120,111,70,47,11,-86}, 71));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{17,49,-59,-5,-110,-75,80,108,12,34,-59,-17,-115}, 85);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{7,-26,-48,-86,-108,100}, 102), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-15,-45,-65,-98,106,74}, 147), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-17,-51,-91,-75,123,77,38,21,-22,-54}, 141), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{12,47,-56,-27,-100,-90,83,121,7,37,-51,-20,-124,-92}, 77);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{3,30,-4,-57,-13,-109,114,83,32,27,-29,-40,-21,-125,122,8,37,7,-21,-54,-90,-122,46,68,86,45,28,-2,-41,-65,-99,54}, 87) : (com.pp.gossiphub.Guard.d(new byte[]{9,4,-27,-54,-79,-115,118,1,2,62,16,-13,-39,-65,-64,57}, 72) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{28,-14,-55,-75,-98,70,92,50,0,-4,-41,-74,-83,120,84}, 126), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-120,-85,68,105,16,42,-41,-3,-123,-91,-87,87,126,25,36,-42,-10,-101,-68,83,113}, 201);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{82,81,50,31,-6,-64,-71,-52,98,89,105,4,-24,-59,-82,-127,103,2,53,15,95,-1,-45,-77,-113,114,92,42,87,-14,-48,-94,-102,113,84,126}, 19);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{12,46,8,-29,-6,-48,-82,-103,104,21}, 35) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{29,56,2,-1,-63}, 51), tok), com.pp.gossiphub.Guard.d(new byte[]{120,27,41}, 63), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{47,21,19,-14}, 65).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-109,-78,79,106,26,60,-58,-18,-106,-96,91,99,8}, 216);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-21,-67,-109,115,80,57,83,-15,-34,-76,-118,46,67,35,31,-86,-49,-89,-110,104,65,106,67,-63,-55,-91,-68,-107,61,95,52,30,-4,-104,-72,-124,53,87,60,28,-27,-47,-84,-102,45,109,47,7,-32,-58,-23}, 185);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-107,-119,-99,96,71,34,83}, 183))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{34,-37,-22,-113,-77,78,120,27}, 112);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{122,58,19,-11,-35,-77,-42,97,91,115,4,-12,-62,-90,-120,116,12,40,5,-19,-51,-23}, 60));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-2,-35,-87,-107,109,95}, 159), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-38,-11,-106,-79,95,105,29,37,-62,-19,-125}, 145);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-28,-89,-121,126,12,57,15,-19,-51,-94,-117,37,71,44,6,-28,-128,-41,-65,-114,60,89,63,28,-10,-105,-78,-100,103,82,48,29,-11,-53,-32}, 176);
                return out;
            }
            if (lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-6,-62,-94,-128,97,78,39,5}, 136), false)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-122,-87,82,117,8,36,-43,-29,-124,-96,90,125,19,37,59,-37,-8,-111,-66,94}, 205);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-116,-97,127,70,116,1,-9,-43,-75,-118,99,13,47,4,-18,-52,-24,-113,103,86,100,2,-18,-45,-91,-66,-102,100,28,57,31,-4,-42,-9,-125,102,81,55,92}, 216);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{67,34,15,-28,-1,-42,-70}, 36), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-77,-99,124,64,57,8,-24,-12,-83,-120,101,66,53}, 210));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-1,-47,-80}, 158).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-32,-104,-89,91,110,23,46,-61,-24,-109,-81,67,122,9,37,-54,-32,-128}, 150);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-22,-96,-124,104,72,36,71,-95,-28,-88,-113,34,102,33,50,27,-18,-101,-5,-111,124,65,36,86,-12,-58,-74,-46,117,89,60,15,-17,-64,-82,-114,39,8,8,8,-23,-35,-29,-110,100,82,18,46,15,-13,-33,-81,-102,108,23,61,16,-19,-64,-14,-112,98,74,110,27,-19,-57,-93,-115,38}, 173);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-123,-96,77,90,97,16,53,-56,-9,-104,-84,84,126}, 194);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{30,1,-31,-44,-26,-114,97,90,98,8,-13,-65,-40,-78,-114,59,29}, 74) + licGame + com.pp.gossiphub.Guard.d(new byte[]{110,68,-89,-56,-86,-112,35,5}, 73) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{-81,-119}, 136);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-33,-81,-117,121,67,63,26,-6,-20,-74,-112,105,92}, 187), 0);
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{65,36,9,-26,-3,-83,-119,-100,123,83,47,30,-23}, 38));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{-21,-43,-68,-126,120,76,59,56,-25,-47}, 142), 0L);
            }
            long newExp = 0L;
            if (durDays > 0) {
                long baseTs = (curExp > nowSec) ? curExp : nowSec;
                newExp = baseTs + ((long) durDays * 86400L);
            }

            JSONObject entry = new JSONObject();
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-91,-126,89,76,32}, 138), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{2,-2,-43,-83,-111,103,82,31,62,10}, 103), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-96,-122,114,70,56,31,-31,-15,-87,-115,114,89}, 182), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,111}, 216), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{55,1,-25,-57,-92,-115,-102,122,98,61,15}, 69), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-23,-60,-78,-116,114,70}, 136), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{69,-4,-37,-94,-108,118,11}, 106) + uid + com.pp.gossiphub.Guard.d(new byte[]{11,36,3,-20,-59,-32,-78,-108,127,94,52,10,-3,-60,-7}, 36) + licGame + com.pp.gossiphub.Guard.d(new byte[]{51,86,40,21,-9}, 29), tok), com.pp.gossiphub.Guard.d(new byte[]{-36,-2,-98}, 140), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-77,99,94,61,24,-91}, 205))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{26,34,-62,-32,-127,-82,93,103,1,22,50}, 72);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{41,-17,-60,-96,-114,110,9,60,8,-90,-60,-89,-105,107,87,33,43,27,-67,-37,-70,-105,124,24,56,24,-75,-43,-80,-111,126,69,33,26,-93}, 111));
                return out;
            }

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{57,15,-19,-51,-94,-117,96,64}, 75), true);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-53,-67,-109,115,80,57,22,-10,-18,-78,-106}, 185), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-96,-108,116,74,43,0,-23,-49,-107,-116,101,70,47,9}, 210), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{1,-18,-61,-88,-116}, 100), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-94,-118,106,72,41,6,-17,-51,-105,-125,99,83,45,0,-25}, 208), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{36,16,-16,-42,-73,-100,117,75,17,12,-8}, 86), nowSec);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{72,-22,-52,-89,-122,108,82,37,44,81}, 103) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{56,95,39,28,-4}, 22), tok), com.pp.gossiphub.Guard.d(new byte[]{48,62,-54,-2,-108}, 96), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{77,-47,-59,-72,-97,122,11}, 111))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-25,-111,-73,87,116,29,48,-56,-20,-123,-89}, 181);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{55,-15,-58,-94,-120,104,11,62,6,-88,-54,-89,-105,111,3,41,4,-7,-65,-52,-72,-104,126,95,52,29,-13,-104}, 113));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{62,69,60,11,-1,-33,-28}, 17) + uid + com.pp.gossiphub.Guard.d(new byte[]{-24,-113,119,76,44}, 198), tok), com.pp.gossiphub.Guard.d(new byte[]{126,29,35}, 57), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{38,15,-32,-55,-45}, 67), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-40,-3}, 151);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{7,45,-45,-7,-128,-74,81}, 73);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{8,18,-6,-40,-75,-99,55,66,58,84,-31,-41,-75,-107,106,67,109,7,-18,-45,-25,-56,68,78,32,7,-24,-126,-88,-114,-117,123,79,50,30,-18,-103,-69,-104,120,91,49,16,-26,-40,-65,-127,32}, 93);
            return out;
        }
    }
}
