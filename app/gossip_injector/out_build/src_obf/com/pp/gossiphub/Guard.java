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
    private static final byte XOR_MASK = (byte) 19;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-35,-55,65,-9,98,93,-120,-24,88,4,7,-72,-5,-111,14,76,-72,35,-62,-27,45,22,-64,-19,-24,65,3,-116,111,-93,-13,-60};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{120,-105,-14,-12,-28,-37,31,17,-36,43,123,-20,57,-15,81,-23,17,-4,-21,38,-112,1,63,-94,-85,-102,81,22,87,-89,16,19};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{15,11,64,46,-46,92,-111,42,121,-47,-68,44,-41,50,-27,-15,-74,-26,-71,-8,-91,-86,-126,127,-24,-57,-72,46,36,57,-114,-124};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{112,117,76,6,95,70,19,35,36,33,42,9,23,6,0,30,-83,-21,-11,-11,-10,-56};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{109,-39,16,94,39,124,-100,-72,111,22,-49,-11,-67,-32,-4,60,-107,101,-48,73,-79,-60,-29,104};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-16,-118,-96,45,45,11,107}, 163)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-20,-94,-113,120,70,33,3,-53,-60,-86,-118,100,68,51,43,80,-27,-47,-73}, 173));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-44,-96,-105,108,87,51,3,26,-19,-109,-67,-119,105,90}, 166));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{37,24,-1,-38,-25,-104,117,73,61,29,-53,-51,-78,-108}, 77));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{22,-23,-56,-85,-119,55,72,37,25,-19,-51,-101,-99,98,68}, 126));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{0,51,-46,-11,-101,-77,80,110,24,6}, 72));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{82,109,12,39,-59,-22,-124,-95,93,105,9}, 26));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{100,70,-92,-100,-31,-34,63,0,124}, 85), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{-91,-123,-47,108,82,62,13,-76,-40,-74,-109,100,90,61,23,-68,-55,-96,-128,125,72,40,69,-46,-39,-89,-108,99,65,6,17,-21,-59,-89,-70}, 193),
                com.pp.gossiphub.Guard.d(new byte[]{94,60,86,-27,-39,-73,-126,61,83,63,20,-3,-63,-92,-120,37,82,57,7,-12,-61,-95,-54,91,82,46,19,26,-6,-11,-71,-105,106,92,42,4}, 58),
                com.pp.gossiphub.Guard.d(new byte[]{-44,-71,-104,58,64,51,4,-30,-58,-91,-61,127,94,40,26,-4,-43,-89,-111,97,13,15,50}, 183),
                com.pp.gossiphub.Guard.d(new byte[]{-53,-82,-50,-104,119,73,52,14,-8,-105,-76,-124,102,90,39,22,-10,-97,-68,-100,126,73,98,8,-27,-37,-83,-55,75,68,45,13}, 162),
                com.pp.gossiphub.Guard.d(new byte[]{61,18,-15,-107,-87,-114,113,81,34,91,-25,-46,-68,-107,120,64,33,6,-94,-8,-85,-121,108,111,41,10,-17}, 94),
                com.pp.gossiphub.Guard.d(new byte[]{-50,-74,-120,57,85,52,26,-22,-37,-76,-34,127,71,35,9,-91,-6,-96,-122,98}, 186)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-98,-96,-99,97,78,99,24,-17,-59,-82,-56,117,81,37,23,-9,-46}, 177)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{73,78,58,25,-4,-54,-121,-97,113,14}, 29))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{12,5,-9,-42,-79,-127,66,88,52,85}, 88).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{65,-3,-34,-92,-119,38,91,34,10,-29,-117,-82,-125,113,83}, 110)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{2,-15,-53,-91,-127}, 100))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{35,22,-17,-116,-86,-84,-45,113,83,52,10}, 68))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-46,-71,-121,116,67,33}, 170))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-37,-91,-123,123,64,55,21}, 183))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-31,-57,-70,-111,111,108,91,57}, 132))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-62,-92,-114,120,95,43,27,-13,-44,-92,-112,102}, 174))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{20,-2,-44,-90,-107,125,86,57,31,-32,-59}, 120))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-49,-85,-125,112,118,80,56}, 163))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-21,-119,-70,54,2}, 190));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{21,-32,-63,-76,-124,124,1,59,66,-17,-53,-67}, 116));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{5,59,-56,-128,-12}, 80)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{85,58,26,-11,-37,-74,-34,101,93,34,2}, 54));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{4,62,-44,-103,-31,-57,39}, 87));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{66,98,19,89,-85}, 23)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{99,7,47,-96,-98,-2,-36}, 48));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{101,6,37,-7}, 40).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-7,-97,-84,36,16}, 172)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-47,-43,-74,-107,70,124,18,64,-92,-122}, 153));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{8,50,31,-2,-17,-109,-69,43,13,97}, 64)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{50,-41,-30,-1,-84,76,110,99,59,-63,-22,-101,-46,86,68,32,7,-21,-49,-89}, 115));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{116,17,32}, 53)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{-60,-28,-119,-61,53}, 145));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{105,16,57,29,-17}, 31))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{111,13,62,-70,-114}, 58));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{-26,-53,-83,-124,104,71,17,52,14,-13,-43}, 133));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{-62,-30,-109,-39,43}, 151)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-92,-112,109,79,38,62,-23,-5}, 198), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-52,-74,-100,120,90,35,29}, 185);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-47,-16,-13,-106,-83,46,71}, 129) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{118,22,39,-83,-89}, 35)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{45,-56,-49,-109}, 97));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-121,-15,-46,-89}, 162), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{-5,-98,-91,57,3,98,65,-96,-97,-2,-35,60,27,122,89,-72,-105,-10,-43,52}, 183);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{56,-62,-24,-27,-43,51,19}, 107));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-39,-20,-119,-85,89,115,118,31}, 138).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-25,-123,-74,34,22}, 178)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-32,-128,-75,63,9}, 181)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{-118,-83,84,95}, 198) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-2,-72,-107,112,97,25,49,-67,-101,-5}, 182));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{94,88,53,16,-63,-7,-111,-35,59,27}, 22)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-123,-69,72,0,116}, 208)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{67,-75,-106,-69}, 102), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{85,52,60,-18,-55,-80,-128,-110,116,95}, 37), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-34,-125,-98,119,88,49,27}, 127), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{74,41,10,-41,-46,-81,-127}, 43), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{82,53}, 41) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-93,-128,-97,113,80,52,13,-58,-54,-78,-123,112,64}, 130), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{91,58,27,-56,-47,-76,-103,118,109,61,25,-20,-53,-93,-97,110,89,22,2,-12,-55,-85}, 58), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{116,87,48,45,-30,-43,-82,-126}, 21), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-7,-36}, 130) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{10,-23,-25,-69,-98,101,107,63,27,-14}, 122), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{125,88,57,38,-3,-38,-73,-100,120}, 28), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-79,-116,109,114,57,2,-18}, 208), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{91,58,27,-56,-47,-76,-103,118,109,61,25,-20,-53,-93,-97,110,89,22,2,-12,-55,-85}, 58), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-65,-92,123,85,52,24,-31,-22,-90,-106,97,84,36}, 158), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-20,-49,-88,-75,122,77,38,10}, 141), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-97,-77,-106,109,99,55,19,-6}, 130), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{22,-11,-42,-117,-106,127,80,57,3}, 119), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{60,31,-8,-27,-84,-111,115}, 93), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{9,-28,-59,-102,-125,98,79,36,63,19,-9,-34,-71,-107,105,92,43,40,-4,-58,-69,-99}, 104), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-39,-76,-107,74,85,63,30,-2,-57,-112,-100,104,95,46,30}, 184), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-87,-74,123,66,39,9}, 140), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-104,-72,77,7,113}, 205));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{116,20,25,83,-91}, 33));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-79,-116,109,114,41,6,-21,-64,-92}, 208))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{52,23,-16,-19,-92,-103,107}, 85))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{24,-5,-44,-119,-101,117,94,55}, 121))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,98,127,86,58,34,-24,-44,-79,-100,118}, 195))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,34,10,-24,-33,-87,-104,98,118,60,8,-19,-64,-86}, 212))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-32,-61,-36,-127,-119,115,80,63,23,-57,-46,-82,-123}, 129))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-126,95,120,95,48,25,-60,-42,-80,-101,114,88,38,17,-32,-19,-69,-125,96,64}, 163))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-96,-125,-100,65,92,48,23,-11,-50,-121,-123,115,70,49,7}, 193))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,102,81,50,30}, 153))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{3,-25,-50,-87,-123,121,76,23,12,-29,-36}, 111))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{62,2,-12,-52,-94,-118,103,69,31,62,10}, 72))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-30,-63,-113,-125,102,93,19,7,-29,-54}, 146), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-10,-43,-74,-85,116,83,60,21,-48,-62,-92,-113,110,68,58,13,-12,-7,-81,-105,108,76}, 151), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{55,22,-32,-38,-92,-108}, 86), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{48,12,-29,-37,-93,-107,124,113,44,24}, 85), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{7,-26,-22,-72,-101,98,110,60,6,-19}, 119), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{13,-24,-55,-106,-113,102,75,32,59,-17,-53,-94,-123,-111,109,88,47,36,-16,-54,-73,-103}, 108), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{33,60,10,-12,-54,-66}, 64), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-85,-107,124,66,56,12,-5,-8,-89,-111}, 206), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-112,-68,-100,114,85,63,29,-57,-45,-77,-125,125,80,55,2,-65}, 191) + devId + com.pp.gossiphub.Guard.d(new byte[]{9,44,22,-21,-51}, 39), tok), com.pp.gossiphub.Guard.d(new byte[]{114,17,39}, 53), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-76,-22,-68,-121,102,65,114}, 150))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{69,39,11,-22,-58,-90}, 39), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-58,-74,-109,98,95,33}, 180), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-2,-95,-127,116,6,33,1,-11,-53,-94,-123,-33,119,78,124,11,-1,-53,-75,-106,120,80,58,7,-2,-56,-16,-115,111,67,34,14,-18,-119,-86,-98,38,100,32,14,-21,-49,-18}, 170) : (com.pp.gossiphub.Guard.d(new byte[]{88,94,44,16,-5,-46,-10,-73,117,93,60,20,-12,-107,-18}, 28) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-14,-128,-76,-68,86}, 162).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{-34,-30,-97,-65}, 142));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{120,18,22,41,-56,-21,-9,-76,125,67,62,26,-16,-98,-99,-121,117,93,60,4,-24,-50}, 32), com.pp.gossiphub.Guard.d(new byte[]{16,30,42,-34,-12}, 64));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{8,11,-28,-61,-75,-112}, 73), com.pp.gossiphub.Guard.d(new byte[]{66,50,17,-20,-10,-35,-68,-120,114,85,55,87,-3,-59,-70,-102}, 35));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-3,-76,-125,119,9,2,5,-28,-50,-53}, 168), com.pp.gossiphub.Guard.d(new byte[]{127,30,33,-60,-5,-25,-86,100,78,35,11,-16,-116,-13,-49,48}, 47));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-112,-99,127,68,42,0,-7,-127,-97,-109,121,77}, 211), com.pp.gossiphub.Guard.d(new byte[]{85,35,2,-3,-39,-84,-113,121,69,36,4,-90,-62,-76,-119,107,31,99,1,-23,-63,-51,-83,-104,104,6,15,45,-34,-102,-18}, 52));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-105,-75,70,50,6}, 194)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{50,74,-40,-50,-79,-112,115,0,123}, 73) + code + com.pp.gossiphub.Guard.d(new byte[]{-126,-17,-119,121,88,38,26,-91,-100,-25,-84,87,118,17,64}, 174) + code + com.pp.gossiphub.Guard.d(new byte[]{96,28}, 66);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{74,106,27,81,-93}, 31)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-74,-20,-70,-123,100,95,108}, 148))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{99,21,9,29,-32,-57,-94,-45,42}, 24) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-48,-88,-112,119}, 190).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-36,-80}, 181))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-8,-44}, 145), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{123,76,44,31,-85}, 26) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{-108,-76,-71,51,5}, 193));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{16,-26,-63,-67,-125}, 117))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{91,47,14,-12,-56}, 62));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{32,9,-8,-39,-88,-113,98}, 77), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{96,9,34,-53,-19,-97,-102,-90,84,111,15,41}, 37))) return com.pp.gossiphub.Guard.d(new byte[]{117,34,15,-28,-64,-21,-117,101,90,34,7,-31,-35,-29,-121,121,73,76,42,14,-78,-101,-119,-114,113,67,53,29,-76,-57,-67,-47,67,70,41,3,-84,-30,-92,-57}, 48);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-38,-13,-100,-75,87,101,23,55,-61,-23,-109,-69,70,124,21}, 159)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-28,-126,-67,75,101,1,35,-39,-23,-117,-92,75,111,31,28,44,-40,-8,-98,-76,77,113,22,58,-58}, 173)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{110,8,51,-59,-17,-117,-91,95,79,127,14,47,-52,-11,-117,-68}, 39))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{107,47,22,30,-14,-44,-72,-37,127,84,57,30,-6,-107,-69,-127,50,65,49,28,-3,-38,-93,-103,110,7}, 34);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-6,-97,-74,67,107,27,42,-53,-32,-103,-89,80}, 160))) return com.pp.gossiphub.Guard.d(new byte[]{-39,-55,-76,-107,114,75,49,6,-95,-51,-54,-83,-119,60,89,63,89,-7,-61,-10,-103,113,82,33,5,-80,-103,-18,-114,100,74,56,8,-21,-45,-93,-105,119,13}, 137);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-54,-20,-105,-95,-77,87,121,3,62,-41,-8,-111,-69}, 131))) return com.pp.gossiphub.Guard.d(new byte[]{3,30,-12,-47,-68,-117,45,73,37,30,-20,-38,-25,-121,37,82,34,14,-24,-60,-97,-69,-112,125,82,54,89,-7,-45,-78,-121,113,64,33,95}, 83);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{102,30,63,-48,-29,-116,-94,82,117,8,60,-45,-29,-120,-76,87,113}, 50))) return com.pp.gossiphub.Guard.d(new byte[]{-1,-91,-122,40,74,39,11,-3,-125,-93,-107,116,122,83,45,8,-24,-108,-7,-81,118,95,33,84,-14,-110,-68,-103,97,91,57,9,-85,-53,-89,-116,39,82,55,29,-93,-61,-90,-127,-106,112,19}, 171);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{7,-13,-57,-71,-102,97,66,57,0,-32,-115,-88,-114,100,64,45,3}, 119))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{97,47,23,-31,-63,-93,-110,101,63,108,9,56,-39,-102,-87,-99,101,91,60,7,-32,-37,-66,-98,47,74,40,2,-30,-49,-83,-58,39,118,48,6,-17,-53,-78,-120,-33,78,109,124,55,-46,-23,-8,-91,66,113,22,83,-32,-60,-68,-118,125,13,37,5,-86,-17,-95,-107,99,71,37,16,-25,-127,-125,-80,-112,110,83,55,31,-73}, 39);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{85,117,31,60,-56,-17,-118,-66,76,108}, 17);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{110,41,28,-72,-42,-75,-106,123,70,60,5,-80,-61,-95,-118,101,69,106,79,-88,-43,-93,-127,97,70,47,79}, 59);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{84,57,30,-8,-63,-79,-99,115,95,51,10,-47,-64,-93,-113,111}, 57), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{117,86,63,27,-32,-42,-68,-112,126,76,43,50,-31,-50,-71,-102,105,64,35}, 24), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{-53,-39,-72,-57,111,86,100,0,-9,-45,-78,-70,-112,105,80,34,90,-20,-42,-77,-109,103,20,62,19,-8,-34,-69,-117,99,77,37,9,-20,-122,-25,-74,105,65,34,17,-28,-128,-53,-84,-124,60,90,61,24,-15,-39,-10,-122,124,92,32,5,-4,-42,-32}, 138);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{62,-45,-8,-98,-69}, 115), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-72,-110,102,84,35,27,-47,-37,-87,-103,121,64,39,9,-39,-58,-85,-121,103}, 212), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{11,-20,-54,-100,-112,100,81,74,55,15,-7,-33,-123,-113,125,69,37,28,-5,-35,-115,-110,127,75,43}, 102), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-81,-106,91,69,45,19,-29,-6,-31,-88,-116,127,91,45,29}, 198), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{32,10,-2,-52,-69,-109,89,71,49,10,-18,-59,-97,-74,-102}, 76), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-32,-54,-66,-116,123,83,25,19,-31,-47,-79,-120,111,113,97,51,29,-10,-33}, 140), com.pp.gossiphub.Guard.d(new byte[]{-108,-21,-44}, 166)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-23,-33,-75,-99,118,69,48,43,-3,-35,-91,-107,124}, 155), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-84,-120,113,75,40,12,-29,-59,-97,-86,-116,113}, 200), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-5,-99,-88,74,126,12}, 174), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{20,123,48,-28,-39,-93,-118,45}, 52) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{28,-10,-42,-76,-103,113,87}, 121), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{120,93,61,45,-25,-43,-67,-99,100,67,37,53,-22,-57,-93,-125}, 21), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{-95,-99,103,94,52}, 213), com.pp.gossiphub.Guard.d(new byte[]{-39,-36,-79,-98}, 158));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-110,-74,65,101,23,39}, 199), title + com.pp.gossiphub.Guard.d(new byte[]{7,52,0,-11,-42,-85,-109,101,108,30,31,9,-14,-42,-67,-40}, 39) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-42,-83,-79,105,78}, 176), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-105,-80,-105,120,81,32,92,-5,-61,-96,-128}, 184), tok), com.pp.gossiphub.Guard.d(new byte[]{32,-61,-15}, 103), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-17,-66,-114,109,99,46,10,-3,-39,-93,-109,59,94,32,29,-1}, 192), tok), com.pp.gossiphub.Guard.d(new byte[]{51,-42,-26}, 116), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-81,-76}, 192), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-48,-73,-104,113,64}, 183), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{16,14,24,-5,-38,-67,-50}, 50))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{61,11,-22,-26,-83,-121,114,84,32,22}, 92), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{90,42,9,-57,-62,-90,-111,117,71,55}, 59))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{26,-3,-42,-65,-118}, 125));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,94,76,87,46,34,-16,-46,-71}, 195), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{44,15,-24,-11,-96,-116,88,82,42,15,-26,-52}, 77), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{74,41,10,-41,-43,-93,-125,118,70,49,9,-33,-21,-47,-74,-103,117}, 43), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-78,-81,123,65,38,9,-27,-11,-84,-112,119}, 147), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-15,-44,-118,-128,124,89}, 151), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-73,-110,80,69,40,21}, 209), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-20,-40,-88,-122,115,121,49,29,-13,-57}, 139), com.pp.gossiphub.Guard.d(new byte[]{-16,-60,-90,-83,-101,110,84,4,14,-10,-45,-78,-104}, 130));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{32,20,-10,-35,-85,-98,100,116,62,6,-29,-62,-88}, 82), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{-121,-68,-109,108,9}, 184) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{2,62,-61,-5}, 82), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-94,-114,86,92,40,13,-32,-54}, 203), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-27,-45,-77,-122,118,65,57,47,-5,-63,-90,-119,101}, 151), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{86,42,1,-7,-35,-85,-98,83,66,36}, 51), com.pp.gossiphub.Guard.d(new byte[]{124,88,-67,-100}, 79))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-44,-73,-112,77,88,52,48,-6,-62,-89,-114,100}, 181), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{33,60,29,-62,-50,-66,-100,107,93,36,30,-54,-64,-68,-103,116,94}, 64), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-34,-125,-113,117,82,61,25,-55,-48,-84,-125}, 127), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{-22,-39,38}, 216);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-127,-106,114}, 162), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{54,11,-27}, 67), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{86,56,3,-1,-62,-84,-107,84,68,40,5,-30}, 50), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-34,-76,-113,119,92,8,18,-16,-62,-70,-111,116,111,38,10}, 188), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{62,18,-15,-45,-84,-91,107,93,36,19,-31}, 95), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-46,-75,-98,119,110,60,6,-19,-56,-94,-104,111,90}, 181));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-113,100,127,86,58}, 164), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{65,44,17}, 42), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{75,53,28,-30,-40,-84,-101,88,71,49}, 46), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{66,48,22,-30,-42,-88,-113,-111,65,89,61,2,-23}, 38), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{114,81,37,25,-7,-53}, 19), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{64,-23,-52,-95,-114,121,7,34,20,-23,-53}, 111), tok), com.pp.gossiphub.Guard.d(new byte[]{30,61,-61}, 89), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-78,-35,-85,-118,70,77,39,18,-12,-64,-74,-36,123,67,32,0}, 157), tok), com.pp.gossiphub.Guard.d(new byte[]{16,51,-63}, 87), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-81,103,90,57,28,-87}, 209))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-106,124,89,33,49,-7,-55,-89,-113,110,90,38,11}, 211), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{109,24,63,-60,-4,-104,-79,91}, 62);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{104,46,43,27,-6,-50,-78,-114,96,24,39,4,-6,-64,-74,-111,101,89,32,0,-83,-40,-71,-125,110,79,34,20,-32,-64,-19}, 33);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{61,-53,-4,-124,-77,89,99,5,42,-50}, 107);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{126,41,8,-1,-37,-95,-109,127,5,50,2,-9,-51,-76,-1,-110,114,95,48,31,-3,-106}, 45);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{36,3,-33,-2,-53,-87,-108}, 66), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-94,119,94,35}, 191), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{56,31,-61,-33,-72}, 94), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{88,124,30,39,-46,-28,-121}, 27);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-60,-56,-78,-70,-100,124,79,62,90,-6,-41,-71,-112,124,83,38,0,-16,-60,-90,-127,99,12,38,3,-6,-37,-82,-120,98,10}, 130);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-91,-100,115,93,39,1}, 214).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{23,54,21,-10,-37,-90,-100,101,67,117,29,-28,-53,-91,-65,121,23,44,3,-4,-103}, 56) : com.pp.gossiphub.Guard.d(new byte[]{10,37,0,-31,-50,-75,-79,-118,110,6,40,19,-2,-42,-98,-104,66,93,39,26,-63,-47,-68,-99,122,67,57,14,-74,-61,-94,-97,56}, 37);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-29,-56,-91,-118,110}, 134), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{81,33,44,13,-22,-45,-87,-98}, 33), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-5,-51,-77,-109,119,74,16,7,-30,-43,-51,-69,-87,115,80,63,23}, 137), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{98,30,35,-37}, 50), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-26,-58,-85,-122,106,108,32}, 138), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{92,48,39,-3,-38,-75,-127}, 53), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{42,18,-16,-57,-79,-128,122,101,63,4,-21,-61}, 88), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{65,59,18,-24,-46,-38,-83,-76,114}, 36), com.pp.gossiphub.Guard.d(new byte[]{-81,-115,-22,-55}, 156))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{97,106,10,53,-61,-2,-120,-85}, 32);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{20,1,-25,-38,-76,-98,123,71,46,13,-1,-61,-90,-122,39,64,36,13,-17,-57,-91,-50}, 85));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{91,48,29,-14,-42}, 62), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{115,19,35,-35,-16,-105,-82,82,110,0,35,-55,-17}, 55);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-70,-63,-96,-105,99,67,96}, 149) + uid + com.pp.gossiphub.Guard.d(new byte[]{5,32,26,-25,-55}, 43), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-112,-77,65}, 215), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-13,-81,103,90,57,28,-87}, 209))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-39,-2,-115,-86,88,99,23,54}, 139);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{110,52,24,-6,-37,-77,-43,96,92,114,16,-13,-52,-85,-98,127,11,63,26,-19,-43,-26,-127,101,87,35,3,-31,-20,-37,-13}, 59));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{23,-19,-37,-70}, 121).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{35,28,-16}, 86), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-11,-62,-81,-124,96}, 144), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{66,44,23,-13,-50,-96,-103,-96,112,92,49,30}, 38), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{93,49,8,-14,-33,-123,-99,125,65,63,22,-15,-20,-69,-107}, 63), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-86,-120,122,66,41,12,-41,-54,-87,-127,97,79}, 206), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-27,-45,-78,-66,118,122,76,46,21,-12,-44}, 132), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{78,45,25,-27,-35,-81}, 47), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-41,-75,-99,124,84,52}, 181), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{117,87,59,43,-31,-41,-80,-125,96,64}, 23), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{9,-21,-54,-86,-109,92,80,36,19,26,-22}, 104), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-17,-39,-81,-120,124,66,34,58,-27,-41}, 140), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-34,-80,-125,123,113,33,3,-20,-61,-89}, 178), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-111,126,101,53,17,-12,-45,-69,-121,118,65}, 190), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{68,102,6}, 20), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{73,-43,-63,-68,-109,118,7}, 107))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{107,12,51,-44,-22,-125,-95,91,101,21,48,-53,-1,-98}, 57);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{-1,-71,-98,122,80,48,83,-26,-34,-16,-100,111,91,41,75,-18,-52,-66,-114,101,64,100,1,-21,-49,-92,-74,-112,122,18}, 185));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{50,17,-27,-39,-71,-117}, 83), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-58,-94,-116,111,69,91}, 164), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{56,24,-10,-24,-92,-112,117,64,61,31}, 90), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-75,86,123,6,60,-59,-17,-115,-81,67,98,14,46}, 215);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{37,-8,-58,-67,-51,109,72,41,6,-3,-55,-78,-59,108,66,49,65,-30,-6,-37,-77,-36,121,91,55,22,-14,-46,-6,-112,122,65,48,18,-29,-53,-87,-52,105,83,105,41,-29,-53,-84,-118,45}, 113) : (com.pp.gossiphub.Guard.d(new byte[]{-128,-125,-100,113,72,50,15,-70,-5,-71,-103,120,80,48,73,-78}, 193) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-122,125,73,34,58,-32,-58,-76,-120,99,122,97,52,24}, 202), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{16,-10,-60,-72,-109,106,113,32,3,-17,-49,-91}, 116), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-43,-16,-111,-66,69,97,26,50,-56,-18,-100,-96,75,98,25,41,-53,-32,-119,-92,68}, 148);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{32,-29,-4,-47,-88,-110,111,26,53,23,-12,-35,-80,-112,51,70,62,80,-18,-64,-94,-104,99,79,59,72,-29,-61,-77,-115,96,71,97,72}, 97) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{5,101,74,-60,-35,-85,-110,108,9,39,7,-9,-55,-36,-69,-35,112,84,61,16,-10,-105,-65,-122,52,93,61,5,-80,-50,-94,-127,99,92,47,13,-90,-121,-123,-118,106,87,35,2,-12,-65,-33,-71,-111,114,84,121,12,-8,-106,-96,-102,113,91,63,20,-95}, 44);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{67,-2,-39,-84,-102,116,9}, 108) + uid + com.pp.gossiphub.Guard.d(new byte[]{79,29,-15,-56,-78,-97,69,93,61,1,-1,-42,-79,-84,123,85,126,5,-3,-62,-94}, 96), idTok), com.pp.gossiphub.Guard.d(new byte[]{-58,-32,-128}, 150), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{13,52,19,26,-20,-50,-13}, 34) + uid + com.pp.gossiphub.Guard.d(new byte[]{-97,-85,-117,123,69,40,15,-42,-59,-88,-126,96,72,109,8,-14,-49,-47}, 176), idTok), com.pp.gossiphub.Guard.d(new byte[]{-125,-89,69}, 211), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{84,-17,-54,-67,-123,101,26}, 123) + uid + com.pp.gossiphub.Guard.d(new byte[]{-94,-51,-69,-102,86,94,34,20,-10,-51,-84,-116,47,74,76,49,19}, 141), idTok), com.pp.gossiphub.Guard.d(new byte[]{27,63,-35}, 75), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{27,38,1,-12,-62,-68,-63}, 52) + uid + com.pp.gossiphub.Guard.d(new byte[]{-100,-66,-112,99,91,17,1,-29,-52,-93,-121,38,77,53,10,-22}, 179), idTok), com.pp.gossiphub.Guard.d(new byte[]{-51,-23,-113}, 157), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{8,51,22,-31,-47,-79,-50}, 39) + uid + com.pp.gossiphub.Guard.d(new byte[]{21,60,21,-10,-33,-71,-38,121,65,62,30}, 58), idTok), com.pp.gossiphub.Guard.d(new byte[]{10,44,-52}, 90), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-41,-4}, 152);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{15,37,43,-63,-8,-114,-87}, 65);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{115,43,5,-31,-50,-92,-64,-117,113,29,63,20,-12,-41,-67,-108,98,21,32,28,-78,-9,-71,-99,107,79,45,24,-17,-121,-24,-92,110,64,39,8,-94,-56,-82,-85,-101,111,82,62,14,-71,-37,-72,-104,123,81,48,6,-8,-33,-95,-64}, 38);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-36,-96,-119,100,66}, 176), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{21,-20,-61,-83,-105,113}, 102), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{99,10,45,-46,-22,-118,-93,69}, 48);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-126,-124,125,77,32,20,-20,-48,-70,-62,113,82,80,42,24,-1,-49,-77,-106,118,23,34,7,-3,-44,-75,-108,98,74,42,67}, 203);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{20,32,-43,-45,-22,-126,-70,90,115,21}, 66);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{2,21,-20,-37,-65,-123,127,83,105,30,-26,-45,-87,-112,35,78,46,3,20,-5,-39,-14}, 81);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{19,-10,-20,-74,-109}, 117), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,91,79,42,17,-33,-13,-41,-66}, 198), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-51,-110,-103,98,78}, 112), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-49,-17,-21,-127,-79,83,124,29,60,-36,-24,-97,-69}, 129);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-11,-88,-122,99,82,37,127,13,-12,-37,-75,-38,112,86,119,23,-14,-43,-70,-100,63}, 165);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{110,21,12,-5,-49,-81,-44}, 65) + uid + com.pp.gossiphub.Guard.d(new byte[]{-127,-92,-98,99,69}, 175), tok), com.pp.gossiphub.Guard.d(new byte[]{-122,-91,-85}, 193), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{62,-54,-6,-110,-87,89,120}, 112);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{27,17,-25,-59,-66,-126,100,14,56,2,-22,-36,-88,-127,107,71,39,8,-26,-116}, 85);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{12,18,4,-1,-34,-71,-54}, 46))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{119,43,-5,-58,-91,-128,45,20,121,92,-70}, 85))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{47,-40,-8,-125,-75,76,112,23,47,-41,-31,-121}, 110);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-2,-87,-104,121,64,39,9,-90,-64,-68,-109,107,83,37,59,94,-14,-50,-5,-98,120,76,54,20,-12,-57,-74,-46,99,69,35,11,-2,-116,-81,-113,103,65,34,2,-85}, 173);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{82,126,14,38,-35,-27,-124}, 28);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{-45,-6,-52,-85,-103,105,26,58,16,-14,-43,-66,-44,117,83,56,28,-22,-54,-29}, 128));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{92,36,28,-29}, 50).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-17,-114,-81,68,127,7,60,-40,-24,-118,-80,92,100,14,53,49,-38}, 174);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{51,-14,-45,-96,-101,99,88,107,24,-20,-53,-88,-108,97,4,49,7,-20,-49,-55,-69,-103,60,89,35,89,-39,-45,-69,-100,122,29}, 114);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-18,-116,-66,78,101,0,59,-63,-29,-113,-82,-70,90}, 170);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{71,38,16,-22,-44,-92}, 38), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{19,-15,-63,-96,-120,104}, 113), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-23,-53,-89,-73,117,67,36,23,-20,-52}, 139), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{97,124,29,50,-55,-11,-114,-90,90,118,24,59,-47,-9}, 32);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{111,50,16,-21,-105,-73,-106,119,92,39,31,-28,-113,-89,-98,44,73,43,7,-26,-62,-94,-54,96,74,49,0,-30,-13,-37,-71,-36,121,67,121,57,-13,-37,-68,-102,61}, 59) : (com.pp.gossiphub.Guard.d(new byte[]{-127,-68,-99,114,73,53,14,-71,-6,-74,-104,123,81,55,72,-79}, 192) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{52,26,-31,-35,-74,-82,116,74,56,4,-17,-50,-107,-128,108}, 86), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-16,-109,-84,65,120,2,63,-43,-19,-115,-79,79,102,1,60,-50,-18,-125,-108,-69,89}, 177);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{119,55,7,-7,-52,-85,-51,121,69,40,6,-3,-55,-94,-53,36,115,46,4,-31,-20,-37,-3,-113,114,93,55,88,-2,-40,-11,-107,116,83,56,30,-95}, 51) : com.pp.gossiphub.Guard.d(new byte[]{87,86,55,28,-25,-33,-92,-49,103,94,108,9,-27,-36,-90,-125,38,81,43,67,-29,-49,-81,-85,-106,120,78,123,30,-4,-50,-66,-107,112,26,115,49,-2,-34,-69,-113,110,88,107,43,-19,-59,-82,-120,37,80,44,66,-12,-50,-35,-73,-109,120,21}, 22);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{50,17,-14,-17,-86,-125,108,69,39}, 83), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-27,-126}, 170);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-15,-121,-83,84,98,29}, 149);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-48,-54,-94,-128,109,69,31,42,18,-68,-56,-93,-105,123,23,33,28,-32,-37,-14,-73,121,93,43,15,-19,-40,-81,-57}, 133);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{8,63,-38,-25,-111,-73,92,120}, 91);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{48,-10,-61,-77,-110,102,90,38,8,-80,-33,-68,-126,120,78,41,29,-31,-56,-88,-59,112,81,43,6,-25,-6,-52,-72,-104,53}, 121);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{35,-43,-26,-98,-91,79,105,15,36,-64}, 117);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-49,-34,-71,-116,106,94,34,12,-76,-59,-77,-124,124,91,110,1,-29,-56,-95,-116,108,9}, 156);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{76,43,55,-29,-60}, 42), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{103,5,59,-76,-30,-25,-37,44,107,126,47}, 60), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{2,45,-34,-7,-105,-95,82,119,8,50,58,-38}, 73);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{48,19,-5,-36,-81,-98,58,92,54,3,-13,-57,-12,-110,50,71,49,3,-25,-55,-20,-103,111,77,45,2,-21,-123,-81,-122,123,15}, 96);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{62,29,-45,-57,-94,-103,87,75,47,6}, 78), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{75,42,11,-40,-45,-84,-128}, 42), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{110,112,10,34,-48,-12,-99,-66,93,115,9,60,-38}, 32);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-23,-76,-110,119,70,49,83,-31,-40,-73,-127,46,68,34,75,-20,-64,-70,-108,114,11}, 185);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-89,-46,-75,-128,118,80,109}, 136) + uid + com.pp.gossiphub.Guard.d(new byte[]{-84,-53,-77,-80,-112}, 130), tok), com.pp.gossiphub.Guard.d(new byte[]{-117,-82,94}, 204), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{28,-28,-36,-93}, 114).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-125,-97,-73,-118,105,76,121}, 161))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{10,41,-54,-25,-110,-88,81,123,10,44,-41,-31,-13,-105,-71}, 75);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{112,51,12,-31,-40,-94,-97,42,74,32,2,-27,-50,-28,-123,99,72,44,58,26,-77,-100,-120,-109,126,86,119,31,-5,-108,-78,-107,112,89,33,64}, 49));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-24,-114,-68,64,107,2,57,-57,-27,-115,-84,68,100}, 172);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-76,-74,-120,120}, 130), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-27,-57,-85,-118,102,70}, 135), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{85,55,27,-53,-63,-73,-112,99,64,32}, 55), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{54,-43,-10,-101,-90,92,101,15,45,-49,-29,-126,-82,78}, 119);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{34,-3,-35,-96,-46,112,83,44,1,-8,-62,-65,-54,96,91,103,4,-28,-54,-83,-121,101,15,91,55,14,-3,-39,-74,-100,124,25}, 118) : (com.pp.gossiphub.Guard.d(new byte[]{103,38,7,-20,-41,-81,-108,-33,92,92,50,21,-1,-35,-30,-41}, 38) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{64,46,21,17,-6,-30,-72,-98,108,80,59,18,-55,-36,-80}, 34), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-57,-26,-121,-84,87,111,20,0,58,-40,-22,-110,-71,92,103,27,57,-42,-1,-106,-74}, 134);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{120,59,20,-7,-64,-70,-121,50,88,35,79,-30,-62,-81,-128,111,77,104,19,-23,-123,-91,-115,109,85,40,58,12,-67,-40,-66,-116,112,91,50,88}, 57);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{104,10,-20,-57,-90,-116,114,69,76,113}, 71) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{77,-24,-46,-81,-79}, 99), tok), com.pp.gossiphub.Guard.d(new byte[]{-116,-81,93}, 203), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{73,51,9,-24}, 39).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-44,-5,-124,-93,85,117,13,39,-47,-7,-128,-70,87}, 159);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-5,-83,-125,99,64,41,67,-31,-50,-92,-70,-34,115,83,47,90,-1,-41,-94,-104,113,26,115,49,-7,-43,-84,-123,45,79,36,14,-20,-120,-88,-108,37,71,44,12,-11,-63,-36,-86,-35,93,95,55,16,-10,-103}, 169);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-83,-15,-91,-104,127,90,107}, 143))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{111,8,63,-40,-26,-99,-91,68}, 61);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{2,2,-21,-51,-91,-69,-34,105,83,123,12,-4,-54,-66,-112,108,20,48,29,-11,-43,-31}, 68));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-100,110,80,32}, 170), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-109,-78,79,106,6,54,-60,-2,-101,-86,74}, 216);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-60,-57,-89,-98,44,89,47,13,-19,-62,-85,-59,103,76,38,4,-96,-9,-33,-82,-36,121,95,60,22,-73,-46,-68,-121,114,80,61,21,-21,-128}, 144);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-22,-57,-67,-69,103,71,55,9,28,-5,-50}, 135), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{94,57,12,-20,-8,-94,-128,114,74,33,4,-13}, 43));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-25,-47,-73,-105,116,93,42,10,-46,-56,-82,-100,96,75,34}, 149), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{49,7,-27,-59,-38,-77,-104,120}, 67), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{119,87,39,25,-20,-53,-110,-123,111}, 19), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{1,-6,-42}, 116), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{74,50,18,-16,-47,-66,-105,117,111,45,23}, 56), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{82,59,20,-3,-33}, 55), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-21,-55,-87,-114,103,76,44,56,-29,-56,-91,-118,110}, 111), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-94,-118,106,72,41,6,-17,-51,-105,-122,114}, 208), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-54,-78,-110,112,81,62,23,-11,-17,-82,-102}, 184), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{23,62,-61,-26,-103,-69,68,112,21,55,-53,-18,-123,-68,75,105,19,47,-49,-1,-127,-92,67}, 92);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{103,58,24,-29,-113,-94,-124,111,78,36,26,-19,-121,-83,-128,125,3,43,18,-96,-2,-46,-81,-103,122,94,32,88,-10,-43,-95,-99,101,83,37,21,-21,-114,-94,-126,43,94,33,1,-12,-122,-95,-127,117,75,34,5,81}, 51);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-7,-40,-81,-115,87,68,41,16,-22,-41}, 140), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{105,95,61,29,-14,-37,-80,-112}, 27), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{98,13,62,-39,-28,-120,-79,71,96,4,6,33,-49,-7,-97,-65,92,117,18,50}, 41);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-45,-50,-84,-105,35,73,36,25,95,-10,-36,-81,-37,104,92,57,20,-2,-48,-80,-45,123,69,35,79,-29,-52,-76,-126,103,92,37,71,-30,-64,-78,-118,97,68,96,51,23,-16,-43,-81,-38,49}, 135) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-19,-120,110,92,32,11,-30,-43,-20,-54}, 205);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-76,-109,124,85,16,7,-23}, 211), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-50,-94,-127,99,92,47,13,-41,-64,-89,-120,97,80}, 175));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{57,27,-6}, 88).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-18,-105,-83,84,86,97,26,61,-42,-1,-122,-68,94,101,20,54,-33,-9,-107}, 163);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-119,-127,99,73,43,5,-88,-128,-121,-119,104,3,5,0,-19,-6,-51,-6,-36,112,95,32,11,-73,-41,-89,-111,51,86,56,3,-18,-52,-95,-119,111,4,105,39,-23,-54,-68,-60,115,71,51,77,15,-20,-46,-72,-114,121,77,120,28,-13,-52,-89,-45,115,67,53,79,-8,-52,-96,-126,110,7}, 206);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{116,19,60,-43,-16,-125,-92,95,102,11,61,-53,-17}, 51);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{44,-1,-33,-90,-44,120,87,40,80,-26,-35,-19,-118,100,88,105,79}, 120) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-32,-54,37,74,44,22,-95,-121}, 199) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{84,-68}, 115);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-29,-45,-73,-123,119,75,46,14,32,-6,-36,-91,-120}, 135), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{41,19,-6,-64,-70,-126,117,122,37,23}, 76), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{61,19,-21,-53,-93,-87,103,81,55,23,-12,-35,-86,-118,82,77,63}, 91), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-21,-6,-121,-94,89,99,10,48,-54,-14,-110}, 160);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{115,46,12,-9,-125,-82,-120,99,122,80,46,25,-69,-47,-68,-127,55,94,52,7,-77,-45,-67,-126,106,79,41,21,-85,-49,-79,-104,110,84,32,0,-83}, 39);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{3,-30,-49,-92,-65,-109,119,94,57,21,-23,-36,-85}, 100));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{29,-17,-58,-68,-122,118,65,14,17,-5}, 120), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{43,10,-25,-52,-105,-114,98}, 76), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-30,-34,-75,-115,113,71,50,63,30,-22}, 135), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-20,-46,-76,-124,112,74,45,15,-33,-5,-33,-92,-113}, 136), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-51,-96,-99}, 166), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{64,52,20,-22,-53,-96,-119,111,117,40,28}, 50), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-124,102,88,40}, 178), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{23,34,5,-16,-58,-96,-35}, 56) + uid + com.pp.gossiphub.Guard.d(new byte[]{-107,-66,-103,122,83,10,24,-6,-47,-76,-98,124,75,62,67}, 186) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-112,-73,-113,116,84}, 190), tok), com.pp.gossiphub.Guard.d(new byte[]{127,27,57}, 47), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-107,-119,-99,96,71,34,83}, 183))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-124,-80,80,118,23,60,-49,-23,-113,-92,64}, 214);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{-26,-34,-73,-111,121,95,122,13,-9,-105,-73,-106,96,90,36,16,-28,-54,-18,-118,109,70,47,73,-25,-55,-26,-124,103,64,45,20,-18,-21,-112}, 160));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{65,33,21,-21,-62,-91,-128,-105,121}, 37), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{90,39,9}, 47), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{88,49,26,-13,-43}, 61), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{44,5,-26,-49,-87}, 73), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{15,-7,-33,-65,-100,117,82,50,42,-11,-57}, 125), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{8,-17,-34,-66,-90,124,82,32,28,-9,-42,-95}, 125), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{26,-3,-56,-88,-76,105,70,61,9,-14}, 111), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{113,90,34,38,-4,-46,-96,-100,119,86,33}, 28), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-83,-125,99,64,41,6,-26}, 169), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{85,35,1,-31,-58,-81,-124,100,64,92,36}, 39), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-12,-64,-96,-122,103,76,37,59,33,-8,-47,-70,-109,117}, 134), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{5,18,-1,-44,-80}, 96), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{105,95,61,29,-14,-37,-80,-112,76,86,52,6,-26,-51,-88}, 27), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{13,-5,-39,-71,-98,119,92,60,40,-9,-63}, 127), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{18,-6,-64,-94,-124,80,92,40,8,-18,-49,-92,-115,99,121,36,16}, 116), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{116,72,63,7,-1,-55,-72,-75,104,92}, 17), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-81,-13,-41,-66,-103,117,73,60,11,-72}, 128) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{115,22,-24,-43,-73}, 93), tok), com.pp.gossiphub.Guard.d(new byte[]{111,31,41,-33,-13}, 63), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-128,-106,105,72,43,88}, 192))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-11,-125,-95,65,102,15,62,-58,-34,-9,-111}, 167);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{-122,-66,-105,113,89,63,90,-19,-41,-9,-101,116,70,56,82,-6,-43,-74,-50,127,73,47,15,-20,-59,-94,-126,43}, 192));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-1,-102,125,72,62,24,-91}, 208) + uid + com.pp.gossiphub.Guard.d(new byte[]{-72,-33,-89,-100,124}, 150), tok), com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-88}, 190), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{65,46,3,-24,-52}, 36), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{107,8}, 36);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{7,45,-45,-7,-128,-74,81}, 73);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{47,-9,-39,-75,-102,112,20,39,29,-79,-62,-86,-118,104,73,38,74,-30,-51,-66,-56,37,103,43,7,-30,-53,-97,-73,-109,104,94,40,23,-3,-61,-10,-106,123,93,60,20,-13,-37,-89,-126,98,5}, 122);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-44,-65,-114,116}, 160), com.pp.gossiphub.Guard.d(new byte[]{109,77,-83,-114,-18,-49,38,4,103,68,-91}, 93));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-5,-43,-76,-109,117}, 149), com.pp.gossiphub.Guard.d(new byte[]{77,-83,-115,-18,-50,47,6,100,71,-92,-123}, 125));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-47,-66,-105,126,78}, 159), com.pp.gossiphub.Guard.d(new byte[]{70,-92,-126,-25,-59,38,1,125,92,-67,-102}, 118));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-50,-79,-112,115,81,123,79,80,-8,-44,-82,-98,105,77,55,5,-13,-101,-77,-100,125,86,60,10,-17,-35,-91,-104,36,74,39,10,-87,-45,-11,-52,114,83,47,53,27,-2,-56,-88,-43,105,72,58,25,-15,-123,-4,-106,112,68,46,12,-20,-33,-82,-103,38,0,35,3,-29,-59,-74,-114,117,9,16,58,18,-1,-50,-73,-100,118,67,37,90,-9,-36,-68,-105,121,72,97,12,-4,-37}, 166), com.pp.gossiphub.Guard.d(new byte[]{92,127,13}, 27), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{6,22,-5,-47,-72,-120}, 96));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{77,37,12,-1,-61}, 47), com.pp.gossiphub.Guard.d(new byte[]{127,81,40,15,-23}, 17), com.pp.gossiphub.Guard.d(new byte[]{10,-8,-43,-66,-111,103}, 120)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{9,-19,-54,-66,-104,114,98,50,30,-28,-43}, 122), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-39,-66}, 182), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{89,41,8,-10,-54}, 60), com.pp.gossiphub.Guard.d(new byte[]{-60,-62,-65,-113,110,90,46,18,-4,-124,-75,-121,115,73,89,55,30,-3,-49,-77,-106,118,23,48,20,-3,-33,-73,-107,62}, 141));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{77,44,36,-10,-47,-88,-88,122,92,55}, 61), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{120,91,52,41,-32,-35,-73}, 25), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{121,86,59,16,-12}, 28), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-78,-113,97}, 199), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-28,-6,-56,-76,-97,126,101,48,28}, 128), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-33,-74,-101,112,107,58,22}, 184), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{124,66,36,20,-32,-38,-67,-97,79,75,47,20,-1}, 24), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{46,7,-11,-56,-48,-70}, 67), method == null ? com.pp.gossiphub.Guard.d(new byte[]{70,8,3,-14,-56}, 36) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{51,20,-3,-5,-86,-122}, 71), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{78,49,16,-13,-47,-5,-49,-48,110,77,113,22,-11,-35,-11,-106,99,65,59,94,-29,-60,-75,-100,122,3,35,5,-8,-52,-90,-125,99,87,106,0,-19,-52,-17,-66,-114,116,19,55,18,-23,-105,-75,-125,108,25,56,23,-24}, 38), com.pp.gossiphub.Guard.d(new byte[]{41,-41,-28,-126}, 121), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-33,-92}, 176), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-76,-105,107,81}, 167), com.pp.gossiphub.Guard.d(new byte[]{42,-20,-41,-95,-77,-105,121,28,40,31,-21,-50,-78,-124,53,70,54,1,-31,-33,-95,-99,104,2}, 99));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{6,-29}, 105), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{1,-15,-48,-82,-110}, 100), com.pp.gossiphub.Guard.d(new byte[]{70,92,48,18,-29,-53,-19,-104,100,10,59,13,-26,-59,-83,-60,115,67,56,13,26,-16,-55,-4,-100,123,77,61,0,-9,-52,-12,-128,119,67,38,10,-4,-125,-20,-69,102,76,41,20,-29,-123,-80,-111,123,1,33,56,31,-12,-46,-11}, 19));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
