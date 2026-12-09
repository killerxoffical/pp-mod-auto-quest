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
    private static final byte XOR_MASK = (byte) -56;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{6,28,-74,2,-87,-128,71,85,19,81,80,-51,-128,-36,81,1,3,-106,21,48,-26,-21,15,48,35,-12,-76,-39,52,-18,-116,-119};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{-10,30,72,-20,-14,41,52,-40,-21,-25,-91,-83,-81,32,117,-55,-57,-60,-15,64,-91,103,97,-114,65,39,-115,47,75,-7,-41,-62};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{123,-122,46,12,-26,-76,-5,103,126,-76,120,-79,127,-45,73,120,99,14,114,-63,-118,-4,-1,15,-106,69,-82,126,-27,108,80,-35};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{-85,-96,-69,-13,-108,-101,-36,-98,111,116,125,124,108,75,95,83,22,94,34,32,61,53};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-33,-49,-97,-65,-2,-45,-56,54,-67,95,-104,-116,-84,98,-78,81,-49,-63,-60,26,-40,-45,82,-11};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-10,-116,-94,47,19,117,105}, 165)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-16,-66,-117,124,66,37,15,-57,-56,-90,-114,96,64,55,23,-84,-39,-83,-77}, 177));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-69,-115,116,73,48,22,-32,-57,-78,-50,-98,108,78,63}, 201));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-4,-57,-90,-127,62,95,60,2,-12,-46,-126,-122,123,83}, 148));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{26,-27,-60,-65,-99,35,92,57,5,-15,-47,-113,-119,118,80}, 114));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{123,6,37,-64,-16,-98,-65,67,115,19}, 51));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-55,-12,-21,-114,-82,67,107,8,54,-64,-18}, 129));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{66,-96,-122,-2,-33,32,29,98,90}, 115), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{13,-19,-119,-76,-118,102,85,108,0,-18,-5,-52,-78,-107,127,20,33,8,-8,-59,-80,-112,61,106,33,31,-4,-53,-87,-82,121,67,45,15,-30}, 105),
                com.pp.gossiphub.Guard.d(new byte[]{79,47,71,-6,-56,-92,-109,42,66,44,5,-14,-16,-41,-71,-46,99,74,54,11,-14,-46,-5,-84,99,93,34,21,-21,-26,-88,-128,123,79,59,27}, 43),
                com.pp.gossiphub.Guard.d(new byte[]{50,31,-30,-128,-66,-115,126,88,32,3,-87,-43,-80,-122,112,86,51,1,11,-5,-109,-111,-88}, 81),
                com.pp.gossiphub.Guard.d(new byte[]{70,33,67,-21,-62,-66,-127,125,69,104,9,-9,-45,-83,-110,101,123,16,49,15,-21,-34,-9,-101,120,68,48,90,-34,-45,-72,-98}, 47),
                com.pp.gossiphub.Guard.d(new byte[]{28,-15,-48,-14,-120,109,80,62,3,-72,-58,-75,-99,118,89,63,0,-27,-125,-97,-118,100,77,0,8,-23,-50}, 127),
                com.pp.gossiphub.Guard.d(new byte[]{-73,-115,113,14,92,63,19,-27,-46,-65,-41,104,94,56,16,-70,-29,-69,-97,117}, 195)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-82,-48,-51,-79,-98,51,72,63,21,-2,-104,-91,-127,117,71,39,2}, 129)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{79,72,56,27,-14,-60,-123,-99,119,8}, 27))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{-62,-57,-75,-112,119,67,0,6,-22,-105}, 150).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-100,-94,-125,127,76,97,30,-23,-57,-84,-58,101,70,54,22}, 179)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{92,43,17,-13,-41}, 58))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{57,8,-15,-106,-80,-118,53,91,57,26,-28}, 94))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-24,-33,-95,-98,105,79}, 144))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-25,-39,-71,-121,116,67,33}, 139))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{88,56,3,-22,-42,-85,-110,114}, 61))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{76,86,60,14,-23,-39,-87,-115,106,86,34,16}, 32))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-90,-128,106,84,39,11,-32,-53,-83,-114,107}, 202))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-71,-99,113,66,56,30,-22}, 213))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-28,-124,-87,35,21}, 177));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-40,-85,-124,115,65,39,92,-28,-97,-76,-114,122}, 185));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{12,44,-47,-101,-19}, 89)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-34,-77,-107,124,80,63,89,-4,-58,-69,-99}, 189));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-40,-30,-120,-59,53,19,115}, 139));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-1,-99,-82,42,30}, 170)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-24,-110,-72,53,5,99,67}, 187));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{-44,-7,-108,-118}, 153).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-35,-13,-128,-56,60}, 136)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-97,-101,116,87,0,58,-48,-126,-6,-40}, 215));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{5,1,-22,-55,-102,-96,70,20,112,82}, 77)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-25,-128,-73,44,97,3,35,80,-50,-10,-97,-88,47,105,57,19,-14,-36,-70,-108}, 166));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{104,13,52}, 41)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{99,1,50,-66,-118}, 54));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{-28,-97,-76,-114,122}, 146))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-28,-124,-87,35,21}, 177));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{66,47,49,24,-12,-37,-11,-112,106,87,57}, 33));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{63,-35,-18,-22,-34}, 106)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{119,65,58,30,-11,-17,-90,-118}, 21), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-78,-120,110,74,44,21,-17}, 199);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-41,-10,-119,-84,83,16,61}, 135) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-43,-53,-8,-16,-60}, 128)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-52,-41,-18,-16}, 128));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{7,113,82,39}, 34), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{-39,-4,-125,-33,33,0,127,94,-67,-100,-5,-38,57,24,119,86,-75,-108,-13,-46}, 149);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null || sLiveManifestSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{112,10,32,-83,-83,-117,-21}, 35));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-101,-94,71,105,56}, 200).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-6,-102,-85,33,19}, 175)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(sLiveManifestSha);
            kd.update((byte) '|');
            kd.update(unmask(ENC_VAULT_PEPPER));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{23,50,-55,-60}, 91) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{48,-6,-41,-74,-89,91,115,99,69,-71}, 120));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{115,55,24,-5,-28,-98,-76,38,6,100}, 59)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-22,-118,-69,49,3}, 191)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-30,-42,55,92}, 199), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-93,-126,78,92,39,30,-46,-64,-94,-119}, 211), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-76,-105,112,109,52,29,-18,-57,-95}, 213), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,118,107,38,27,-11}, 215), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-53,-78}, 176) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-12,-41,-80,-83,112,92,35,1,-6,-13,-71,-113,122,77,51}, 149), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{64,35,60,33,-6,-35,-74,-97,70,84,62,21,-16,-38,-96,-105,98,111,37,29,-30,-62}, 33), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-7,-44,-75,-86,103,86,51,29}, 152), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-73,-106}, 204) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-106,-124,111,86,26,8,-22,-63}, 139), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{69,32,1,-34,-59,-46,-65,-108,112}, 36), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-50,-83,-114,83,94,35,13}, 175), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-17,-50,-81,-76,109,72,37,2,-39,-55,-83,-128,103,79,51,58,13,-62,-42,-88,-107,119}, 142), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{84,55,16,-51,-48,-68,-125,97,90,19,25,-17,-38,-83,-109}, 53), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-55,-68,-103,123}, 62), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{29,-4,-12,-90,-127,120,120,42,12,-25}, 109), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{116,87,48,45,-12,-35,-82,-121,97}, 21), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-23,-46,-66}, 32), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{58,25,-6,-25,-80,-105,120,81,12,30,-8,-45,-86,-128,126,73,56,53,-29,-37,-88,-120}, 91), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-21,-54,-85,-72,103,73,40,12,-11,-2,-78,-70,-115,120,72}, 138), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{116,87,48,45,-30,-43,-82,-126}, 21), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{98,2,51,-71,-117}, 55));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-46,-14,-125,-55,59}, 135));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-76,-105,112,109,52,29,-18,-57,-95}, 213))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-69,-88,99,92,48}, 154))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,98,127,81,63,16,-7}, 195))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{123,90,59,40,-1,-47,-117,-121,125,90,53,1}, 26))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{120,91,52,41,-25,-47,-75,-128,116,67,39,49,-7,-61,-96,-113,103}, 25))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-88,-117,100,121,49,11,-24,-57,-81,-65,-102,102,77}, 201))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-47,-84,-115,82,75,42,7,-20,-9,-85,-113,102,65,45,17,-28,-45,-32,-76,-114,115,85}, 176))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{118,85,54,43,-14,-34,-67,-97,120,113,63,9,-8,-49,-67}, 23))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-7,-44,-75,-86,103,86,51,29}, 152))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-59,-95,-124,99,75,55,6,-35,-54,-91,-90}, 169))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{99,81,33,27,-9,-39,-86,-118,82,77,63}, 21))
                .apply();
    }

    public static boolean isDeviceResetAllowed(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verifySignedAccountPrefs(ctx)) return false;
        return ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-39,-72,-72,106,77,52,60,-18,-56,-93}, 169), Context.MODE_PRIVATE)
                .getBoolean(com.pp.gossiphub.Guard.d(new byte[]{33,60,29,-62,-35,-73,-106,118,79,8,4,-16,-57,-74,-122}, 64), false);
    }

    public static boolean isSignedGameLicensed(Context ctx, String gameId) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verifySignedAccountPrefs(ctx) || gameId == null || gameId.trim().isEmpty()) return false;
        try {
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{74,41,39,-5,-34,-91,-85,127,91,50}, 58), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{24,-5,-44,-119,-110,117,94,55,46,-4,-58,-83,-120,98,88,47,26,-41,-51,-75,-118,106}, 121), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-36,-82,-112,96}, 106), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-53,-75,-100,98,88,44,27,-40,-57,-79}, 174), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-86,-58,-94,-116,111,69,91,1,25,-7,-51,-77,-102,125,68,121}, 133) + devId + com.pp.gossiphub.Guard.d(new byte[]{-77,-42,-88,-107,119}, 157), tok), com.pp.gossiphub.Guard.d(new byte[]{90,121,15}, 29), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-71,109,80,55,18,-93}, 199))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-5,-39,-71,-104,112,80}, 153), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{73,63,24,-21,-40,-72}, 59), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{13,16,-2,-59,-11,-112,118,68,56,19,-22,-114,-92,-97,43,90,44,26,-22,-57,-85,-127,109,86,45,25,95,-4,-36,-78,-107,127,93,120,21,-17,-107,-107,-105,127,88,62,65}, 89) : (com.pp.gossiphub.Guard.d(new byte[]{7,7,-9,-55,-36,-69,-35,94,90,52,23,-3,-45,-20,-43}, 67) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{13,61,-49,-7,-111}, 93).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{100,28,33,-59}, 52));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{75,31,25,36,-37,-2,-32,-95,110,94,33,7,-29,-117,-118,-110,102,80,51,9,27,-5}, 19), com.pp.gossiphub.Guard.d(new byte[]{119,7,49,-57,-21}, 39));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{50,-15,-46,-75,-97,122}, 115), com.pp.gossiphub.Guard.d(new byte[]{-19,-37,-70,-123,97,68,39,17,-19,-52,-84,-50,106,108,81,51}, 140));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-31,-96,-105,99,29,14,9,-24,-62,-65}, 180), com.pp.gossiphub.Guard.d(new byte[]{-126,-95,92,103,30,64,-49,-57,-93,-116,102,83,105,84,-86,-109}, 210));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-116,-127,99,88,46,4,-3,-123,-109,-97,117,65}, 207), com.pp.gossiphub.Guard.d(new byte[]{11,-7,-40,-85,-113,102,69,55,11,-18,-50,-112,-76,-114,115,85,97,89,-5,-33,-73,-121,103,86,38,76,-59,-5,-120,-64,52}, 106));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{20,52,57,-77,-123}, 65)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{-10,-114,-108,-126,125,92,55,68,-65}, 141) + code + com.pp.gossiphub.Guard.d(new byte[]{-5,-44,112,70,33,29,-29,-110,-11,-52,69,120,31,58,-87}, 215) + code + com.pp.gossiphub.Guard.d(new byte[]{61,67}, 31);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{101,27,40,-96,-108}, 48)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-125,-109,110,77,40,85}, 189))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{40,80,-50,-40,-69,-102,125,14,113}, 83) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{69,63,5,-28}, 43).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-68,-112}, 213))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-48,-68}, 185), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{78,59,25,-28,-106}, 47) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{-2,-98,-81,37,31}, 171));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{12,-6,-43,-87,-105}, 105))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{82,36,7,-5,-63}, 55));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{-91,-126,117,86,37,4,-25}, 200), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-117,-92,77,111,29,36,-40,-42,-19,-119,-81}, 167))) return com.pp.gossiphub.Guard.d(new byte[]{-108,-99,110,71,33,76,-22,-58,-69,-115,102,66,60,68,-26,-38,-88,-109,-117,109,19,124,40,-19,-48,-84,-108,126,21,32,28,-78,-30,-71,-120,96,13,5,5,-92}, 209);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-16,-103,-78,91,125,15,33,-63,-7,-109,-83,69,124,6,35}, 181)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{0,38,-47,-25,-119,-83,71,125,13,47,56,-41,-13,-125,-72,72,124,28,50,-40,-31,-99,-78,94,98}, 73)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{114,20,47,-39,-5,-97,-79,75,99,19,34,-61,-8,-127,-65,72}, 59))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{46,-24,-45,-91,-113,107,69,96,58,19,-4,-43,-73,-38,118,74,119,6,-12,-57,-96,-123,126,66,43,64}, 103);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{32,-45,-12,-97,-84,66,112,3,60,-39,-30,-98,-81}, 119))) return com.pp.gossiphub.Guard.d(new byte[]{2,16,-29,-36,-71,-126,126,79,106,4,-3,-44,-78,-59,102,70,98,0,-12,-65,-46,-72,-99,104,78,121,78,-73,-43,-67,-107,97,83,50,4,-22,-36,-66,-62}, 82);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-24,-114,-119,-65,81,117,31,37,-36,-11,-106,-65,89}, 161))) return com.pp.gossiphub.Guard.d(new byte[]{71,90,48,21,-32,-41,-15,-107,97,90,40,30,-85,-53,-23,-98,102,74,44,0,-93,-57,-84,-127,-106,114,29,61,31,-2,-53,-67,-124,101,27}, 23);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{33,-37,-4,-115,-68,81,97,23,50,-51,-1,-98,-84,69,119,18,54}, 117))) return com.pp.gossiphub.Guard.d(new byte[]{54,-18,-49,-97,-77,-100,114,66,122,24,-20,-61,-77,-104,100,71,33,95,-80,-8,-81,-124,120,11,43,73,-27,-50,-88,-112,112,70,98,0,-18,-5,-98,-87,-114,98,26,56,31,-10,-33,-69,-38}, 98);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{106,92,42,26,-1,-58,-89,-102,125,95,112,11,-21,-61,-91,-114,110}, 26))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{94,94,36,16,-10,-46,-95,-108,48,125,26,41,-50,-117,-70,-116,122,74,47,22,-9,-54,-83,-113,32,123,91,51,21,-2,-34,-9,-40,71,67,55,24,-6,-63,-71,-48,95,126,109,32,-61,-6,-23,-70,83,98,7,68,-15,-41,-83,-123,-116,62,84,50,91,-36,-48,-86,-110,116,84,39,22,-78,-14,-65,-127,125,66,32,14,-92}, 24);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{3,35,-43,-10,-122,-95,64,116,122,26}, 71);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{31,26,-19,-121,-89,-122,103,76,55,15,-12,-65,-46,-78,-101,114,84,121,94,-73,-60,-80,-112,118,87,60,94}, 74);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-83,-66,-105,115,72,62,20,-8,-42,-76,-109,74,89,60,22,-12}, 192), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{63,16,-7,-63,-70,-120,98,74,36,10,-19,-8,-85,-128,119,80,35,6,-27}, 82), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{0,16,15,-66,-44,-81,-37,121,76,42,5,-13,-37,-96,-97,107,17,37,1,-22,-56,-66,-53,103,72,33,9,-14,-64,-86,-126,108,66,37,113,94,-51,-48,-66,-101,106,93,119,2,-25,-51,-13,-109,118,81,38,0,-83,-33,-93,-123,123,92,43,31,-85}, 65);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{57,-46,-5,-97,-92}, 116), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-21,-57,-79,-127,112,86,30,22,26,-20,-50,-75,-108,116,102,59,24,-14,-48}, 135), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{11,-20,-54,-100,-112,100,81,74,55,15,-7,-33,-123,-113,125,69,37,28,-5,-35,-115,-110,127,75,43}, 102), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{7,-2,-13,-83,-123,123,75,34,57,-16,-44,-89,-125,117,69}, 110), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-81,-125,117,69,76,42,34,-2,-50,-77,-107,124,104,63,17}, 195), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-22,-34,-84,-101,115,121,51,1,-15,-47,-88,-113,-111,65,83,61,22,-1}, 108), com.pp.gossiphub.Guard.d(new byte[]{99,94,-65}, 81)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-22,-46,-70,-112,117,64,55,46,-2,-64,-70,-120,127}, 152), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{55,29,-26,-34,-93,-127,108,72,20,31,-5,-60}, 83), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-107,-113,-70,92,104,30}, 192), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{-68,-109,-104,-116,113,91,50,85}, 156) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-26,-52,-96,-126,-109,123,89}, 131), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{-57,-96,-122,88,80,32,22,-16,-53,-82,-114,-96,125,82,56,30}, 170), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{15,-13,-51,-76,-110}, 123), com.pp.gossiphub.Guard.d(new byte[]{-39,-36,-79,-98}, 158));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-108,-80,-69,95,105,25}, 193), title + com.pp.gossiphub.Guard.d(new byte[]{-70,-53,-67,-122,99,92,38,22,-31,-111,-110,-102,103,65,40,75}, 154) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{124,91,7,19,-12}, 26), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-117,-92,-125,108,69,76,112,23,-17,-44,-76}, 164), tok), com.pp.gossiphub.Guard.d(new byte[]{-110,-79,71}, 213), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-81,-2,-50,-83,-93,110,74,61,25,-29,-45,-5,-98,96,93,63}, 128), tok), com.pp.gossiphub.Guard.d(new byte[]{-60,-25,-107}, 131), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{60,25}, 83), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-79,-108,121,86,33}, 214), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{74,-40,-50,-79,-112,115,0}, 104))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{55,5,-28,-20,-89,-127,116,78,58,8}, 86), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{21,-29,-62,-114,-123,127,74,44,24,-18}, 116))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-18,-55,-86,-125,118}, 137));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{72,39,41,-7,-36,-93,-83,125,89,44}, 56), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-73,-84,123,85,15,27,-31,-58,-87,-123}, 150), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-59,-96,-127,94,82,90,56,15,-7,-56,-78,-90,108,88,61,16,-6}, 164), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-126,95,107,81,54,25,-11,-27,-68,-128,103}, 163), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-5,-34,-124,-114,118,83}, 157), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{3,-26,-4,-87,-124,121}, 101), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-40,-84,-100,114,79,5,13,-31,-57,-77}, 191), com.pp.gossiphub.Guard.d(new byte[]{-46,-38,-72,-113,121,72,50,38,-20,-40,-67,-112,122}, 160));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{106,82,48,7,-15,-64,-70,-82,100,64,37,8,-30}, 24), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{8,61,16,-19,-114}, 55) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{58,-58,-5,-109}, 106), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{22,-6,-30,-88,-108,113,92,54}, 127), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{64,52,22,-3,-53,-66,-124,84,94,38,3,-30,-56}, 50), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{32,28,-13,-53,-77,-123,-116,65,84,50}, 69), com.pp.gossiphub.Guard.d(new byte[]{19,9,110,77}, 32))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{76,47,8,-43,-64,-84,-72,114,74,47,6,-20}, 45), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-56,-68,-98,101,83,38,28,-52,-58,-66,-101,106,64}, 62), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-99,103,76,35,11,-37,-58,-70,-111}, 109), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{11,118,71}, 57);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-55,-90,-117,96,68}, 172), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{11,-12,-40}, 126), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{84,38,29,-3,-64,-86,-109,86,70,38,11,-32}, 48), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-90,-116,119,79,36,0,26,-8,-54,-78,-103,124,103,62,18}, 196), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{55,25,-8,-36,-91,-82,98,74,61,8,-8}, 86), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-57,-84,-73,107,79,38,1,-19,-47,-92,-109}, 108));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{90,61,22,-1,-26,-79,-109}, 61), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-57,-82,-109}, 172), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-29,-35,-76,-118,112,68,51,0,31,-23}, 134), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-6,-56,-82,-102,110,80,55,25,-55,-47,-75,-118,97}, 158), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{84,55,7,-5,-57,-75}, 53), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-87,-62,-91,-114,103,82,110,53,13,-14,-46}, 134), tok), com.pp.gossiphub.Guard.d(new byte[]{-127,-96,80}, 198), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{52,91,41,8,-56,-61,-91,-112,114,70,52,94,-27,-35,-94,-126}, 27), tok), com.pp.gossiphub.Guard.d(new byte[]{82,113,7}, 21), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{100,58,-20,-41,-74,-111,34}, 70))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-23,-61,-85,-116,106,124,54,4,-20,-6,-39,-81,-99,118}, 136), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{8,63,-38,-25,-111,-73,92,120}, 91);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{50,-12,-51,-67,-112,100,92,32,10,-78,-63,-94,-128,122,72,47,31,-29,-58,-90,-57,114,87,45,4,-27,-60,-78,-70,-102,51}, 123);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-50,-10,-125,-71,64,108,20,48,-39,-29}, 152);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{21,0,-25,-42,-80,-120,116,102,30,43,29,-18,-42,-83,-40,123,89,54,31,-10,-42,-1}, 70);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{59,30,-60,-37,-84,-116,127}, 93), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-18,-69,-118,119}, 115), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{85,48,46,-12,-51}, 51), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-101,-79,81,106,17,33,-64}, 216);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-1,-79,-123,115,87,53,0,-9,-111,-77,-128,96,75,37,12,-1,-37,-87,-109,111,74,42,67,-17,-56,-77,-84,-105,115,91,117}, 185);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{67,38,9,-29,-39,-69}, 48).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{51,90,57,26,-9,-62,-72,-127,103,9,33,24,-9,-63,-101,-99,51,64,47,16,-75}, 28) : com.pp.gossiphub.Guard.d(new byte[]{101,8,-21,-60,-87,-112,106,87,49,91,-13,-10,-39,-77,-75,117,109,48,12,-1,-26,-76,-121,96,69,62,2,-21,-111,-90,-119,114,23}, 74);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{125,90,55,28,-8}, 24), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{63,15,-2,-33,-68,-123,123,76}, 79), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-32,-44,-92,-102,124,67,31,14,-23,-36,-70,-126,82,74,47,6,-20}, 146), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-18,-110,-81,79}, 190), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{77,47,60,31,-15,-11,-65}, 33), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{82,62,45,-9,-36,-77,-101}, 59), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{21,-29,-61,-74,-122,113,73,20,48,21,-8,-46}, 103), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{39,25,-16,-10,-52,-72,-113,82,84}, 66), com.pp.gossiphub.Guard.d(new byte[]{21,115,84,-77}, 38))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-107,-90,70,121,15,42,-36,-1}, 212);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{-64,-43,-53,-74,-104,114,79,51,26,-7,-61,-65,-102,122,19,52,16,-7,-61,-85,-119,34}, 129));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-79,-98,115,88,60}, 212), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-24,-114,-68,64,107,2,57,-57,-27,-115,-84,68,100}, 172);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{2,57,24,-17,-37,-69,-56}, 45) + uid + com.pp.gossiphub.Guard.d(new byte[]{52,83,43,24,-8}, 26), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-125,-90,86}, 196), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{72,-42,-64,-77,-110,117,6}, 106))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-29,-124,-85,76,114,9,57,-40}, 177);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{-128,-102,114,80,61,21,-81,-38,-94,-52,106,73,42,13,-12,-43,-27,-111,112,71,51,64,27,-1,-55,-67,-103,123,74,61,89}, 213));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{9,-13,-55,-88}, 103).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{73,50,30}, 60), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-34,-73,-104,113,91}, 187), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{86,56,3,-1,-62,-84,-107,84,68,40,5,-30}, 50), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{10,-24,-45,-85,-128,92,70,36,22,22,-3,-40,-125,-110,126}, 104), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{95,63,15,-15,-44,-77,-86,121,92,54,20,-4}, 59), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-43,-93,-126,78,70,42,28,-2,-59,-92,-124}, 180), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-107,105,105,91}, 163), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{82,46,0,-29,-55,-81}, 48), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-33,-67,-107,69,75,61,22,-27,-38,-70}, 189), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-9,-39,-72,-100,101,110,34,10,-3,-56,-72}, 150), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-47,-93,-107,110,90,40,8,-44,-53,-67}, 178), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{59,23,-26,-64,-116,-98,126,87,38,0}, 87), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{12,-21,-60,-83,-72,106,76,39,6,-20,-46,-91,-84}, 107), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{51,-41,-11}, 99), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{13,17,5,-8,-33,-70,-53}, 47))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{30,63,-50,-21,-105,-80,84,108,16,38,-35,-28,-110,-115}, 76);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{121,63,20,-16,-34,-66,-39,108,88,118,6,-11,-59,-73,-47,116,74,56,4,-17,-50,-22,-117,97,73,34,12,-22,-60,-20}, 63));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{37,0,-10,-56,-74,-70}, 68), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{88,56,22,-7,-45,-79}, 58), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{30,-6,-44,-122,-118,114,87,38,27,-3}, 124), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{8,43,-60,-23,-112,-86,87,125,3,33,49,-48,-8,-104}, 73);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-51,-48,-66,-123,53,85,48,17,-2,-59,-95,-102,45,68,42,25,-87,-54,-94,-125,107,4,33,3,-17,-50,-38,-70,-46,120,82,41,24,-6,-37,-77,-111,52,81,43,81,-47,-53,-93,-124,98,5}, 153) : (com.pp.gossiphub.Guard.d(new byte[]{13,8,-23,-58,-67,-119,114,5,6,2,-20,-49,-91,-69,-60,61}, 76) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{69,41,16,-22,-57,-99,-123,101,105,87,62,25,-60,-45,-67}, 39), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-73,-105,103,89,44,11,-46,-63,-92,-114,108,68}, 211), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-57,-26,-121,-84,87,111,20,0,58,-40,-22,-110,-71,92,103,27,57,-42,-1,-106,-74}, 134);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-128,-125,-100,113,72,50,15,-70,-43,-73,-108,125,80,48,83,-26,-34,-16,-114,96,66,56,3,-17,-37,-24,-125,99,83,45,0,-25,-127,-24}, 193) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{-30,-60,41,101,50,10,-15,-51,-18,-122,100,86,86,61,24,-68,-41,-75,-98,113,89,118,28,-25,-109,-68,-98,100,15,47,1,-32,-60,-67,-116,108,9,102,38,-21,-51,-74,-128,99,107,30,60,24,-10,-45,-73,-40,99,89,117,1,-3,-48,-72,-98,107,0}, 203);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{79,10,-19,-40,-82,-120,53}, 96) + uid + com.pp.gossiphub.Guard.d(new byte[]{83,-7,-43,-84,-106,115,105,49,17,-27,-37,-78,-107,80,71,41,66,-31,-39,-90,-122}, 124), idTok), com.pp.gossiphub.Guard.d(new byte[]{-20,-114,-82}, 188), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{74,-15,-48,-89,-109,115,48}, 101) + uid + com.pp.gossiphub.Guard.d(new byte[]{92,-10,-44,-90,-122,109,72,19,6,-27,-51,-83,-117,40,79,55,12,-20}, 115), idTok), com.pp.gossiphub.Guard.d(new byte[]{56,-46,-14}, 104), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{9,48,23,-26,-48,-78,-49}, 38) + uid + com.pp.gossiphub.Guard.d(new byte[]{-112,-65,-115,108,100,44,28,-22,-60,-65,-102,122,29,56,2,-1,-63}, 191), idTok), com.pp.gossiphub.Guard.d(new byte[]{41,-51,-29}, 121), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{118,13,-28,-45,-89,-121,60}, 89) + uid + com.pp.gossiphub.Guard.d(new byte[]{-127,-95,-115,120,94,22,4,-24,-63,-84,-118,45,72,50,15,17}, 174), idTok), com.pp.gossiphub.Guard.d(new byte[]{-128,-70,90}, 208), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{30,37,28,-21,-33,-65,-60}, 49) + uid + com.pp.gossiphub.Guard.d(new byte[]{86,-3,-38,-73,-100,120,29,56,2,-1,-63}, 121), idTok), com.pp.gossiphub.Guard.d(new byte[]{66,100,4}, 18), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-98,-69}, 209);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-19,-121,-75,95,90,108,15}, 163);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{109,57,23,-9,-40,-74,-46,101,95,111,13,-30,-62,-91,-113,106,92,103,18,-22,-124,-123,-117,115,69,93,63,14,-7,-107,-6,-70,112,82,53,30,-76,-38,-68,-123,117,93,32,8,-8,-117,-87,-122,102,73,35,6,-16,-54,-83,-113,46}, 56);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-14,-46,-69,-110,116}, 158), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{95,34,13,-25,-35,-73}, 44), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{4,51,-42,-21,-107,-77,88,124}, 87);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{126,56,1,-15,-44,-96,-104,100,86,110,29,-2,-60,-66,-116,107,83,47,10,-22,-125,-74,-109,105,120,89,56,14,-2,-34,-9}, 55);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-5,-115,-66,70,125,23,33,-57,-20,-120}, 173);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{54,-31,-64,-73,-109,105,107,71,125,10,-6,-49,-75,-116,55,90,58,23,-8,-41,-75,-34}, 101);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-22,-55,-107,-115,106}, 140), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{99,66,14,28,-25,-34,-110,-128,98,73}, 19), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{125,88,57,38,-19,-34,-78}, 28), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-27,-123,-67,87,107,9,34,-61,-26,-122,-66,73,81}, 171);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-62,-35,-75,-114,125,72,108,24,-29,-50,-90,-57,111,75,100,2,-27,-64,-87,-79,-48}, 146);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{96,27,-2,-55,-71,-103,38}, 79) + uid + com.pp.gossiphub.Guard.d(new byte[]{14,85,45,18,-14}, 32), tok), com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-118}, 160), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-2,-118,-70,82,105,25,56}, 176);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{27,17,-25,-59,-66,-126,100,14,56,2,-22,-36,-88,-127,107,71,39,8,-26,-116}, 85);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{110,52,-30,-35,-68,-105,36}, 76))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{4,26,12,-9,-42,-79,-62,-59,42,13,109}, 38))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-114,-69,89,100,20,47,-47,-8,-114,-76,64,96}, 207);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{15,30,-23,-54,-79,-104,120,21,49,11,-30,-40,-94,-118,106,13,35,25,-86,-51,-87,-109,103,71,37,16,-25,-127,-78,-86,-110,120,79,123,30,-4,-42,-66,-109,113,26}, 92);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{8,32,-48,-4,-121,-77,82}, 70);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{11,18,-28,-61,-79,-127,50,82,56,10,-19,-58,-20,-115,107,64,36,2,-30,-117}, 88));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-36,-92,-100,99}, 178).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-128,-93,-68,81,104,18,47,-59,-9,-105,-93,73,115,27,38,-36,-11}, 193);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-44,-41,-80,-99,100,94,59,78,-1,-55,-88,-123,123,76,103,20,-32,-55,-84,-108,100,68,31,60,4,-68,-6,-66,-108,113,89,120}, 149);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{90,120,10,50,-39,-4,-121,-75,87,123,26,54,-42}, 30);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-25,-58,-80,-118,116,68}, 134), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-89,-123,109,76,36,4}, 197), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-120,102,120,52,0,-27,-48,-83,-113}, 202), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-121,-90,71,108,23,47,-44,-64,-4,-100,-78,85,127,29}, 198);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{59,-26,-60,-65,-53,107,74,43,8,-13,-53,-80,-61,107,82,96,61,31,-13,-46,-66,-98,54,92,62,5,-12,-42,-65,-105,117,16,45,23,-83,-19,-81,-121,96,70,105}, 111) : (com.pp.gossiphub.Guard.d(new byte[]{25,20,-11,-38,-95,-99,102,17,18,14,-32,-61,-87,-113,48,9}, 88) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-18,-43,-47,-70,-94,120,94,44,16,-5,-46,-119,-100,112}, 98), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-122,-85,86,108,21,63,59,-37,-21,-107,-72,95,102,20,56,-43,-2,-111,-73}, 135);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-28,-38,-88,-108,127,94,122,12,-10,-43,-71,-128,122,87,124,81,-64,-61,-85,-116,127,78,106,26,-31,-64,-88,-59,109,77,98,0,-25,-2,-41,-77,-46}, 160) : com.pp.gossiphub.Guard.d(new byte[]{7,6,-25,-52,-73,-113,116,63,87,46,92,-7,-43,-84,-106,115,22,33,27,-77,-45,-65,-97,123,70,40,30,-85,-50,-84,-98,110,69,32,74,-93,-31,-82,-114,-117,127,94,40,91,-37,-35,-75,-98,120,21,32,28,-78,-60,-66,-115,103,67,40,69}, 70);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{2,-31,-62,-97,-70,-109,124,85,55}, 99), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-35,-6}, 146);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{108,4,52,32,-37,-17,-114}, 34);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{11,19,-3,-39,-74,-100,56,67,57,85,-25,-54,-68,-110,48,88,39,25,-28,-117,-116,-128,122,66,36,4,-9,-58,-20}, 94);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-128,-73,82,111,9,47,-60,-32}, 211);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{80,86,35,19,-14,-58,-70,-122,104,16,63,28,-30,-40,-82,-119,125,65,40,8,-91,-48,-79,-117,102,71,90,44,24,-8,-107}, 25);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{61,-53,-4,-124,-77,89,99,5,42,-50}, 107);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-34,-55,-88,-97,123,65,51,31,-91,-46,-94,-105,109,84,31,50,18,-1,-48,-65,-99,54}, 141);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{57,28,-62,-40,-71}, 95), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{10,46,-50,-125,-105,-36,38,19,22,69,-38}, 81), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{39,-50,-13,-106,-70,66,119,16,45,-47,-25,-123}, 108);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-60,-33,-73,-112,99,74,110,8,-30,-33,-81,-101,40,70,102,19,-27,-49,-85,-123,32,109,91,57,25,-2,-41,-7,-109,114,79,123}, 148);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{71,38,42,-8,-37,-94,-82,124,70,45}, 55), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-112,109,71}, 105), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-55,-23,-111,-69,79,109,6,39,58,-38,-30,-107,-75}, 135);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{127,34,8,-19,-40,-81,-55,123,78,33,11,-92,-54,-84,-63,102,118,76,46,8,-75}, 47);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-74,-51,-92,-109,103,71,124}, 153) + uid + com.pp.gossiphub.Guard.d(new byte[]{-121,-94,-108,105,75}, 169), tok), com.pp.gossiphub.Guard.d(new byte[]{-54,-23,-97}, 141), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{10,-10,-50,-83}, 100).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-66,-28,-78,-115,108,71,116}, 156))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{96,3,28,49,-56,-14,-113,-91,80,118,1,55,-39,-3,-105}, 33);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{17,12,-19,-62,-71,-123,126,9,43,15,-29,-58,-81,-61,100,64,41,51,27,-7,-110,-5,-87,112,95,57,86,-4,-38,-13,-109,118,81,38,0,-93}, 80));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{24,62,-52,-16,-101,-78,73,119,21,61,-36,-12,-108}, 92);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-59,-71,-103,107}, 115), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{51,17,-31,-64,-88,-120}, 81), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{82,46,0,-46,-34,-82,-117,122,71,41}, 48), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{98,1,34,-49,-54,-16,-119,-93,89,123,23,54,-46,-14}, 35);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-34,-63,-95,-108,38,68,39,0,-19,-44,-82,-85,-34,116,79,123,24,-8,-42,-71,-109,113,27,55,27,-30,-47,-83,-126,104,72,101}, 138) : (com.pp.gossiphub.Guard.d(new byte[]{-25,-90,-121,108,87,47,20,95,-36,-36,-78,-107,127,93,98,87}, 166) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-41,-69,-122,124,85,15,11,-21,-37,-91,-120,111,118,33,3}, 181), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-123,-96,65,110,21,17,42,-62,-8,-98,-84,80,123,18,41,-39,-5,-112,-71,84,116}, 196);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{4,7,-32,-51,-76,-114,-117,62,84,47,91,-10,-42,-69,-100,115,81,116,7,-3,-111,-79,-127,97,89,36,14,-8,-119,-84,-126,112,76,39,6,-84}, 69);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{59,95,59,18,-11,-63,-67,-120,127,4}, 20) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{2,33,25,-26,-58}, 44), tok), com.pp.gossiphub.Guard.d(new byte[]{-53,-18,-98}, 140), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-44,-84,-108,123}, 186).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{100,11,52,-45,-27,-123,-67,87,97,9,48,-54,-25}, 47);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{107,61,19,-13,-48,-71,-45,113,94,52,10,-82,-61,-93,-97,42,79,39,18,-24,-63,-22,-61,65,73,37,60,21,-67,-33,-76,-98,124,24,56,4,-75,-41,-68,-100,101,81,44,26,-83,-19,-81,-121,96,70,105}, 57);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{92,-62,-44,-81,-114,105,26}, 126))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{1,38,-43,-14,-112,-85,95,126}, 83);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{-63,-57,-84,-120,102,70,97,20,16,-66,-53,-71,-119,115,95,33,87,-11,-38,-80,-106,60}, 135));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-40,-69,-125,127,67,49}, 185), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{89,116,9,48,-36,-24,-102,-92,65,108,12}, 18);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-18,-79,-111,100,22,39,17,-9,-41,-76,-99,47,77,34,8,-18,-118,-95,-119,116,6,39,1,-26,-52,-31,-124,-106,109,92,62,23,-1,-35,-10}, 186);
                return out;
            }
            if (lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{41,31,-3,-35,-78,-101,112,80}, 91), false)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-114,-95,90,125,0,44,45,-37,-4,-104,-94,69,107,29,51,-45,-16,-103,-74,86}, 197);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{2,29,-3,-64,-14,-125,117,75,43,8,-31,-117,-87,-122,108,66,102,13,-27,-48,-30,-128,108,109,91,60,24,-30,-102,-69,-99,114,88,117,1,-32,-41,-75,-34}, 86);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{127,86,59,16,-53,-38,-74}, 24), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-81,-127,96,68,61,12,-20,-8,-95,-124,105,70,49}, 206));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{41,11,-22}, 72).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{109,106,18,41,-43,-28,-99,-72,85,114,9,49,-35,-32,-109,-77,92,106,10}, 32);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-128,-118,106,70,34,14,-95,-121,-2,-78,-111,60,124,59,20,-3,-60,-15,-43,127,86,43,2,-80,-50,-68,-120,44,79,35,26,-23,-59,-86,-128,96,13,98,46,-18,-13,-57,-3,-116,126,72,116,8,-27,-39,-79,-127,112,70,113,27,-22,-41,-66,-52,106,88,44,72,-15,-57,-87,-115,103,12}, 199);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-15,-108,-71,86,109,28,57,-36,-29,-116,-72,72,98}, 182);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-3,-96,-114,117,5,47,6,-5,-127,-87,-84,-34,123,83,41,90,-66}, 169) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-123,-19,-64,-111,113,73,124,92}, 162) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{-28,-52}, 195);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-51,-67,-107,103,81,45,12,-20,-2,-92,-66,-121,110}, 169), 0);
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-65,-106,123,80,11,31,-5,-46,-75,-127,125,72,63}, 216));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{-35,-81,-122,124,70,54,1,-50,-47,-69}, 184), 0L);
            }
            long newExp = 0L;
            if (durDays > 0) {
                long baseTs = (curExp > nowSec) ? curExp : nowSec;
                newExp = baseTs + ((long) durDays * 86400L);
            }

            JSONObject entry = new JSONObject();
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{23,-18,-61,-88,-77,98,78}, 112), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{125,79,38,28,-26,-42,-95,-82,113,91}, 24), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{76,50,20,-28,-48,-86,-115,111,127,91,63,4,-17}, 40), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{73,36,25}, 34), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-77,-123,-101,123,88,49,30,-2,-26,-71,-125}, 193), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-73,-106,96,90,36,20}, 214), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-111,-88,-113,126,72,42,87}, 190) + uid + com.pp.gossiphub.Guard.d(new byte[]{-81,-8,-33,-80,-103,68,86,48,27,-14,-40,-90,-111,96,29}, 128) + licGame + com.pp.gossiphub.Guard.d(new byte[]{27,62,0,-3,-33}, 53), tok), com.pp.gossiphub.Guard.d(new byte[]{-27,-127,-89}, 181), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-74,-20,-70,-123,100,95,108}, 148))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-32,-108,-76,74,107,0,51,-51,-21,-128,-92}, 178);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{31,25,-2,-38,-80,-112,51,70,62,80,-18,-51,-71,-123,125,75,61,13,-89,-63,-92,-119,102,2,46,14,95,-1,-34,-65,-108,111,87,44,89}, 89));
                return out;
            }

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{5,-13,-47,-79,-106,127,84,52}, 119), true);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-8,-52,-84,-126,99,72,33,7,-35,-61,-71}, 138), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-23,-33,-67,-99,114,91,48,16,-52,-41,-68,-111,102,66}, 155), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{45,10,-25,-52,-88}, 72), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{26,-30,-62,-96,-127,110,71,37,63,27,-5,-53,-75,-104,127}, 104), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{14,-2,-34,-68,-99,122,83,49,43,-14,-58}, 124), nowSec);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-128,-94,-124,111,78,36,26,-19,-44,-23}, 175) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-126,-95,-103,102,70}, 172), tok), com.pp.gossiphub.Guard.d(new byte[]{-127,-79,91,109,5}, 209), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{27,7,31,-30,-63,-92,-47}, 57))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{27,45,-61,-29,-128,-87,92,100,0,41,51}, 73);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{122,58,19,-11,-35,-77,-42,97,91,115,31,-16,-62,-92,-50,102,73,50,74,-5,-51,-93,-125,96,73,38,6,-81}, 60));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-91,-36,-69,-126,116,86,107}, 138) + uid + com.pp.gossiphub.Guard.d(new byte[]{82,-15,-55,-74,-106}, 124), tok), com.pp.gossiphub.Guard.d(new byte[]{-17,-126,-78}, 168), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-31,-50,-93,-120,108}, 132), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{44,-55}, 99);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-34,-22,-102,-78,73,121,24}, 144);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{64,90,50,16,-3,-43,-17,-102,98,12,57,15,-19,-51,-94,-117,37,79,38,27,-81,-128,-4,-74,-104,127,80,122,16,-10,-61,-77,-121,122,86,38,81,-13,-64,-96,-125,105,72,62,0,-25,-55,-24}, 21);
            return out;
        }
    }
}
