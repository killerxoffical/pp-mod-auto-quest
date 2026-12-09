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
    private static final byte XOR_MASK = (byte) 94;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-112,-74,12,-84,55,-22,61,35,-123,-53,-6,115,46,70,-69,-9,-11,124,-113,-98,88,65,-107,-90,85,-114,-34,71,-102,84,38,31};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{-81,36,-102,17,63,74,-30,-29,-49,107,56,-85,54,-65,28,-52,58,-56,61,-120,86,41,93,115,25,-26,-96,102,-128,16,53,46};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{43,12,-4,14,21,107,-31,33,29,74,120,-61,93,31,-86,91,-86,-52,125,76,87,-10,-45,109,-128,-16,95,30,-80,-42,98,-54};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{61,10,1,93,10,-15,-90,-24,-7,-18,-41,-62,-62,-47,-75,-91,-32,-76,-72,-114,-125,-97};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-21,-26,-55,7,28,81,-21,122,18,115,38,-128,24,93,20,-6,-122,104,-104,37,-17,-71,-66,-84};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-59,-3,-107,-34,32,4,102}, 150)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-107,-99,118,67,63,6,-22,-32,-83,-123,99,79,45,20,-14,-117,-68,-114,110}, 212));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-57,-79,-128,125,68,34,12,-21,-34,-30,-118,120,90,43}, 181));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-39,-92,-101,126,3,60,25,-27,-47,-79,-81,105,86,48}, 177));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{54,9,-24,-53,-87,-41,104,69,57,13,-19,-5,-67,-126,100}, 94));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-26,-103,-72,91,117,25,58,-56,-2,-100}, 174));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-25,-102,-71,92,120,21,57,-38,-24,-98,-68}, 175));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{-31,-35,57,3,124,69,-70,-121,-7}, 208), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{4,26,-80,-49,-77,-103,108,23,57,25,-14,-57,-69,-102,118,31,40,31,-31,-34,-87,-113,36,113,56,8,-11,-64,-96,-95,112,72,36,56,27}, 96),
                com.pp.gossiphub.Guard.d(new byte[]{33,1,-83,-48,-82,-126,-119,48,92,50,31,-24,-42,-79,-109,56,77,36,28,-31,-44,-76,-63,86,93,35,24,-17,-51,-128,-126,106,85,33,17,-15}, 69),
                com.pp.gossiphub.Guard.d(new byte[]{-92,-119,104,10,48,3,-12,-46,-42,-75,-45,111,78,56,10,-20,-59,-73,-127,113,29,31,34}, 199),
                com.pp.gossiphub.Guard.d(new byte[]{0,-25,-119,-95,-116,112,75,55,3,-82,-13,-51,-83,-109,104,95,61,86,-5,-59,-91,-112,61,81,62,2,-22,-128,-128,-115,98,68}, 105),
                com.pp.gossiphub.Guard.d(new byte[]{-33,-76,-105,55,75,32,31,-13,-64,-3,-127,112,94,43,6,-30,-61,-96,-60,90,73,41,2,-51,-53,-84,-119}, 188),
                com.pp.gossiphub.Guard.d(new byte[]{78,54,8,-71,-43,-76,-102,106,91,52,94,-1,-57,-93,-119,37,122,32,6,-30}, 58)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-26,-104,117,73,38,75,-16,-57,-83,-122,-48,109,73,61,15,-17,-54}, 201)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-53,-52,-68,-97,126,72,9,17,-13,-116}, 159))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{-33,-40,-88,-117,98,84,21,13,-25,-104}, 139).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-128,-66,-97,99,72,101,26,-19,-53,-96,-54,105,66,50,18}, 175)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{80,39,29,-9,-45}, 54))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{44,31,-28,-123,-83,-107,40,72,44,13,-15}, 75))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-86,-106,107,82,50}, 187))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{29,-29,-33,-95,-98,105,79}, 113))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{26,-6,-59,-84,-108,105,92,60}, 127))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{21,-15,-43,-91,-128,118,64,38,3,-15,-37,-85}, 121))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-3,-39,-83,-99,108,66,47,2,-26,-57,-84}, 145))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-26,-64,-86,-105,111,75,33}, 138))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{5,59,-56,-128,-12}, 80));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{60,15,-24,-33,-83,-117,56,64,123,16,-14,-58}, 93));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{51,-47,-30,-18,-38}, 102)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{21,-6,-38,-75,-101,118,30,37,29,-30,-62}, 118));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{17,41,-63,-78,-116,-24,-54}, 66));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{1,39,-44,-100,-24}, 84)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{106,16,54,-69,-121,-31,-59}, 57));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{20,57,-44,-54}, 89).getBytes(com.pp.gossiphub.Guard.d(new byte[]{123,25,42,-90,-110}, 46)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{106,44,1,28,-51,-11,-99,-55,47,15}, 34));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{-52,-50,-93,-126,83,87,127,111,73,-83}, 132)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{22,51,-58,-101,-112,-80,82,31,31,37,-50,-1,-2,-70,104,76,35,15,-21,-61}, 87));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{102,3,54}, 39)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{59,-39,-22,-26,-46}, 110));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{51,74,-25,-61,-75}, 69))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-3,-109,-96,40,28}, 168));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{-4,-47,-77,-102,114,93,119,18,-28,-39,-69}, 159));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{39,-59,-10,-30,-42}, 114)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-100,97,75,34,58,-19,-57}, 202), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-50,-76,-110,118,88,33,27}, 187);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{111,14,49,-44,-21,-24,-123}, 63) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{53,43,-40,-112,-28}, 96)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{31,58,-63,-99}, 83));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-113,-7,-38,95}, 170), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{41,-52,-13,-17,-47,48,47,14,109,76,-85,-118,-23,-56,39,6,101,68,-93,-126}, 101);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-54,-16,-106,-37,39,1,101}, 153));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-8,-113,-88,68,120,16,87,-8}, 171).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-43,-53,-8,-16,-60}, 128)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-53,-23,-102,-42,34}, 158)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{84,127,6,9}, 24) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{2,4,-23,-60,-107,-83,69,17,119,87}, 74));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{12,14,-29,-62,-109,-105,-65,47,9,109}, 68)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-27,-101,-88,32,20}, 176)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-74,-126,-29,-120}, 147), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{56,23,-39,-55,-84,-109,93,77,41,60}, 72), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{19,-14,-45,-112,-117,96,77,34,6}, 114), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-10,-43,-74,-85,102,91,53}, 151), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{25,-4}, 98) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{13,-24,-55,-106,-119,107,74,42,19,-36,-48,-92,-109,-102,106}, 108), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-30,-63,-94,-65,-104,127,80,57,36,-10,-48,-69,-110,120,70,49,0,-51,-37,-93,-128,96}, 131), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-43,-80,-111,78,67,42,15,-31}, 180), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-33,-66}, 164) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-82,124,71,62,50,-32,-62,-87}, 179), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{61,24,-7,-26,-67,-102,119,92,56}, 92), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-95,-68,-99,66,73,50,30}, 192), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{41,4,-27,-6,-93,-126,111,68,31,51,23,-2,-39,-75,-119,124,75,8,28,-26,-37,-67}, 72), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-122,91,66,46,13,-17,-24,-31,-81,-103,104,95,45}, 167), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-3,-40,-71,-90,107,82,55,25}, 156), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-110,-128,99,90,22,4,-18,-59}, 143), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{118,85,54,43,-10,-33,-80,-103,99}, 23), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-100,97,67}, 109), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{52,23,-16,-19,-74,-111,98,75,18,0,-30,-55,-84,-122,116,67,54,59,-23,-47,-82,-114}, 85), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{15,-18,-49,-108,-117,101,68,40,17,-38,-42,-90,-111,100,84}, 110), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-105,76,65,52,17,-29}, 182), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-106,-74,71,13,7}, 195));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{72,104,29,87,-95}, 29));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-40,-69,-108,73,80,57,18,-5,-35}, 185))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-67,-94,105,82,62}, 160))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-87,-124,101,122,42,2,-17,-60}, 200))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-44,-73,-112,77,88,52,48,-6,-62,-89,-114,100}, 181))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{20,-9,-48,-115,-125,117,73,60,8,-1,-61,-107,-99,103,76,35,11}, 117))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{1,28,-3,-30,-88,-108,113,92,54,40,-13,-51,-92}, 96))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{112,83,44,49,-22,-51,-90,-113,86,68,46,5,-32,-54,-80,-121,114,127,85,45,18,-14}, 17))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-23,-60,-91,-70,101,79,46,14,-9,-64,-52,-72,-113,126,78}, 136))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{114,81,50,47,-4,-53,-84,-128}, 19))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-6,-36,-73,-106,124,66,53,48,-27,-56,-75}, 150))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{84,36,18,22,-8,-44,-71,-97,69,88,44}, 34))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{79,46,34,-16,-45,-86,-90,116,94,53}, 63), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{34,1,-30,-1,-40,-65,-112,121,100,54,16,-5,-46,-72,-122,113,64,13,27,-29,-64,-96}, 67), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{78,45,25,-27,-35,-81}, 47), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-33,-95,-120,126,68,48,7,-52,-45,-91}, 186), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-39,-72,-72,106,77,52,60,-18,-56,-93}, 169), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-5,-38,-73,-100,71,91,63,22,-15,-35,-95,-108,99,112,36,30,-29,-59}, 32), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-107,105,105,91}, 163), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-84,-112,119,79,55,1,-16,-3,-96,-108}, 201), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-109,-71,-101,119,86,50,18,-54,-48,-74,-124,120,83,42,29,-94}, 188) + devId + com.pp.gossiphub.Guard.d(new byte[]{4,35,27,-24,-56}, 42), tok), com.pp.gossiphub.Guard.d(new byte[]{56,-37,-23}, 127), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{12,18,4,-1,-34,-71,-54}, 46))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-63,-93,-113,110,122,90}, 163), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-52,-72,-99,104,85,55}, 190), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{106,53,21,-24,-102,-67,-99,97,95,54,17,-77,-37,-94,-48,127,75,63,1,-22,-60,-84,-122,115,74,60,68,-31,-61,-81,-114,-102,122,29,62,2,-70,-8,-68,-102,127,91,122}, 62) : (com.pp.gossiphub.Guard.d(new byte[]{35,-29,-45,-83,-128,103,1,2,62,16,-13,-39,-65,-64,57}, 103) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-62,-16,-124,-84,70}, 146).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{-64,-32,-99,-71}, 144));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{112,106,46,-47,-16,-109,-49,76,69,75,54,18,-8,-106,-107,-113,125,69,36,28,-16,-42}, 40), com.pp.gossiphub.Guard.d(new byte[]{65,113,27,45,-59}, 17));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{94,93,62,25,-21,-50}, 31), com.pp.gossiphub.Guard.d(new byte[]{85,35,2,-3,-39,-84,-113,121,69,36,4,-90,-62,-76,-119,107}, 52));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-103,-104,111,91,101,38,-31,-64,-86,-105}, 204), com.pp.gossiphub.Guard.d(new byte[]{34,-63,-4,-121,-66,32,111,39,3,-20,-58,-77,-55,52,10,115}, 114));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{25,22,-10,-61,-77,-101,96,30,6,8,-32,-54}, 90), com.pp.gossiphub.Guard.d(new byte[]{18,-30,-63,-68,-122,109,76,56,2,-27,-57,-25,-115,117,74,42,88,-94,-62,-88,-66,-116,110,89,47,71,-52,-20,-111,-37,45}, 115));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{29,51,-64,-120,-4}, 72)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{-11,-113,-109,-125,126,93,56,69,-68}, 142) + code + com.pp.gossiphub.Guard.d(new byte[]{-26,-53,109,85,52,10,-10,-127,-8,-61,72,75,106,13,92}, 202) + code + com.pp.gossiphub.Guard.d(new byte[]{54,78}, 20);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{15,45,-34,-102,-18}, 90)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-72,110,81,48,19,-96}, 200))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{66,122,40,-2,-63,-96,-125,48,11}, 57) + code + "," + s.substring(1);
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-40,-76}, 177))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-2,-46}, 151), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{36,17,-9,-54,-4}, 69) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{-102,-70,75,1,115}, 207));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-57,-77,-110,-112,108}, 162))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{-41,-93,-126,96,92}, 178));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{-64,-87,-104,121,72,47,2}, 173), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-55,-26,-117,-96,68,120,3,61,-51,-16,-106,-78}, 140))) return com.pp.gossiphub.Guard.d(new byte[]{-24,-95,-118,99,69,104,6,-22,-41,-95,-126,102,88,96,58,6,-12,-49,-81,-119,55,24,4,1,-4,-64,-80,-102,49,68,32,78,-34,-59,-84,-124,41,97,41,72}, 173);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{53,-62,-17,-124,-96,84,100,6,60,-40,-32,-118,-79,77,102}, 112)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{63,-37,-30,-110,-66,88,116,16,34,-62,-21,-126,-92,86,107,21,35,-63,-31,-115,-74,72,97,115,13}, 118)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{122,28,39,-47,-29,-121,-87,83,123,11,58,-37,-16,-119,-73,64}, 51))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{102,32,27,-19,-57,-93,-115,40,66,43,4,-19,-49,-30,-114,114,63,78,60,15,-24,-51,-74,-118,115,24}, 47);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{102,21,46,-59,-14,-100,-86,89,122,31,40,-44,-31}, 49))) return com.pp.gossiphub.Guard.d(new byte[]{-122,-108,103,64,37,30,-30,-53,-18,-128,121,88,62,73,-22,-62,-26,-124,112,3,46,4,-31,-20,-54,-3,-54,59,89,49,25,-27,-41,-74,-128,118,64,34,94}, 214);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-58,-32,-101,-83,71,99,13,55,-62,-21,-124,-83,79}, 143))) return com.pp.gossiphub.Guard.d(new byte[]{36,-1,-41,-80,-125,106,14,40,2,-1,-49,-69,-56,102,6,51,5,-17,-53,-91,-64,-102,115,92,53,23,-70,-40,-68,-109,100,80,39,0,-68}, 116);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-6,-126,-93,84,103,8,38,-34,-7,-124,-80,87,103,12,48,43,-51}, 174))) return com.pp.gossiphub.Guard.d(new byte[]{56,-28,-59,-23,-123,102,72,60,68,-30,-42,-75,-123,-110,110,73,47,85,-70,-18,-71,-98,98,21,53,83,-1,-40,-66,-102,122,72,108,10,-28,-51,-24,-109,116,92,100,2,-27,-64,-87,-79,-48}, 108);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-79,-123,-115,115,84,47,8,-13,-42,-74,-41,114,80,58,26,-9,-43}, 193))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-28,-88,-110,-102,124,92,47,30,-70,-21,-116,-77,84,21,36,22,-32,-36,-71,-100,125,68,35,5,-86,-51,-83,-119,111,64,32,77,-94,-15,-75,-67,-110,116,79,51,90,-55,-24,-9,-70,93,100,115,32,-59,-12,-115,-50,127,89,39,15,-6,-120,-82,-120,37,98,42,16,-28,-62,-34,-83,-104,60,120,53,23,-21,-40,-70,-112,58}, 162);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{54,-44,-32,-99,-85,78,109,31,47,-51}, 114);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-111,-112,103,1,33,60,29,-14,-55,-75,-114,57,84,56,17,-4,-38,-13,-44,49,66,42,10,-24,-55,-90,-60}, 196);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-43,-74,-97,123,64,54,28,-16,-34,-84,-117,82,65,36,14,-20}, 184), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-75,-106,127,91,32,22,-4,-48,-66,-116,107,114,33,14,-7,-38,-87,-128,99}, 216), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{122,42,9,-72,-34,-91,-43,119,70,32,3,-11,-63,-70,-127,117,11,63,7,-20,-62,-76,-59,105,66,43,15,-12,-6,-48,-68,-110,120,95,119,88,-57,-38,-80,-107,96,87,113,4,-3,-41,-19,-115,108,75,32,6,-89,-43,-83,-117,113,86,45,25,81}, 59);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{107,4,45,-51,-10}, 38), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{30,-16,-60,-86,-99,121,115,61,15,-5,-37,-82,-119,107,123,32,13,-27,-59}, 114), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{45,54,16,-62,-50,-66,-117,108,81,37,19,-15,-21,-91,-105,99,67,38,1,-29,-13,-88,-123,109,77}, 64), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{43,18,-33,-7,-47,-81,-97,126,101,44,8,-13,-41,-95,-111}, 66), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{44,62,10,-8,-49,-81,-91,123,77,62,26,-15,-21,-70,-106}, 64), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-58,-88,-100,98,85,49,59,-11,-57,-77,-109,-106,113,83,3,21,-5,-44,-67}, 170), com.pp.gossiphub.Guard.d(new byte[]{-84,-109,-20}, 158)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-10,-58,-82,-124,97,108,91,2,18,-12,-50,-68,-117}, 132), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{81,59,4,-4,-35,-65,-114,106,114,57,25,-26}, 53), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{75,109,24,58,-50,-4}, 30), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{-8,-33,84,64,61,31,-10,-111}, 216) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{18,-8,-44,-74,-97,119,85}, 119), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{94,59,31,-49,-39,-85,-97,127,66,37,7,-41,-60,-87,-127,97}, 51), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{-93,-97,97,88,54}, 215), com.pp.gossiphub.Guard.d(new byte[]{63,-10,-37,-80}, 120));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-57,-31,-108,-82,90,104}, 146), title + com.pp.gossiphub.Guard.d(new byte[]{84,-31,-41,-96,-123,102,92,40,31,-85,-24,-68,-127,107,66,101}, 116) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{17,-12,-22,-80,-111}, 119), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-96,-55,-84,-127,110,89,103,2,-12,-55,-85}, 143), tok), com.pp.gossiphub.Guard.d(new byte[]{89,120,8}, 30), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-87,-60,-76,-109,93,84,48,59,31,-23,-39,-11,-112,106,87,57}, 134), tok), com.pp.gossiphub.Guard.d(new byte[]{-26,-123,-117}, 161), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-42,-77}, 185), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{47,6,-21,-64,-73}, 72), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{11,23,15,-14,-47,-76,-63}, 41))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{119,69,36,44,-25,-63,-76,-114,122,72}, 22), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{-19,-37,-70,-74,125,87,34,4,-16,-58}, 140))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{22,-15,-62,-85,-98}, 113));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-43,-76,-68,110,73,48,0,18,-12,-33}, 165), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-116,96,124,54,14,-21,-6,-48}, 105), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{115,82,51,48,-4,-56,-86,-103,111,90,32,56,-14,-54,-81,-122,108}, 18), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{51,18,-13,-16,-70,-126,103,78,36,54,-19,-33,-74}, 82), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{25,-4,-30,-88,-108,113}, 127), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-44,-77,-81,100,75,52}, 178), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{82,38,18,-4,-59,-113,-101,119,93,41}, 53), com.pp.gossiphub.Guard.d(new byte[]{-17,-39,-67,-120,124,75,63,41,-31,-37,-72,-105,127}, 157));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-75,-119,124,72,63,3,-43,-35,-89,-116,99,75}, 177), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{43,88,55,8,-83}, 20) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-50,-14,-113,-81}, 158), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-5,-43,-113,-101,97,70,41,5}, 146), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{82,90,56,15,-7,-56,-78,-90,108,88,61,16,-6}, 32), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{42,22,-3,-59,-71,-113,122,119,46,8}, 79), com.pp.gossiphub.Guard.d(new byte[]{113,87,-80,-81}, 66))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{45,8,-23,-10,-95,-125,89,81,43,8,-25,-49}, 76), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{26,-7,-38,-121,-123,115,83,38,22,-31,-39,-113,-101,97,70,41,5}, 123), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{123,90,59,40,-30,-38,-65,-106,124,110,53,23,-2}, 26), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{-117,-10,-57}, 185);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-91,-78,-97,116,80}, 192), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-113,97}, 199), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{42,4,-1,-37,-90,-120,113,120,40,4,-23,-58}, 78), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{68,42,17,-19,-58,-98,-124,-102,104,84,63,30,-59,-48,-68}, 38), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-92,-120,111,77,54,63,13,-5,-50,-71,-113}, 197), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{16,-9,-40,-79,-84,126,88,51,10,-32,-34,-87,-104}, 119));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{33,4,-23,-58,-99,-120,100}, 70), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{18,-3,-50}, 121), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{57,3,-22,-48,-86,-110,101,106,53,7}, 92), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{29,-19,-59,-73,-127,125,92,60,46,-12,-50,-73,-98}, 121), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-84,-113,127,67,63,13}, 205), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{16,57,28,-15,-34,-87,-41,114,68,57,27}, 63), tok), com.pp.gossiphub.Guard.d(new byte[]{-123,-92,84}, 194), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{94,-15,-33,-66,-78,121,91,46,8,-4,-62,-24,-113,119,76,44}, 113), tok), com.pp.gossiphub.Guard.d(new byte[]{80,115,1}, 23), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-81,-13,-93,-98,125,88,101}, 141))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-25,-63,-87,-118,108,126,52,58,18,-8,-37,-87,-101,116}, 134), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{45,-40,-1,-124,-68,88,113,27}, 126);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{81,89,34,16,-13,-63,-69,-123,105,15,62,31,-29,-33,-81,-118,124,78,41,11,-92,-41,-80,-120,103,120,91,47,25,-1,-108}, 24);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-13,-123,-74,78,117,31,25,63,-44,-16}, 165);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-10,-95,-128,119,83,41,43,7,-67,-54,-70,-113,117,76,119,26,-6,-41,-72,-105,117,30}, 165);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-81,-77,106,95,61,0}, 174), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{112,87,11,24,-9,-56}, 22), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-50,-108,-114,107}, 141), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-99,-67,70,125,5,36}, 188);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-63,-49,-73,-127,97,67,50,5,95,-3,-46,-78,-99,115,94,45,5,-9,-63,-67,-100,124,17,61,6,-3,-34,-91,-123,109,7}, 135);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-85,-98,113,91,33,3}, 216).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{16,63,30,-1,-44,-81,-105,108,68,108,6,-3,-44,-68,-92,96,16,37,8,-11,-106}, 63) : com.pp.gossiphub.Guard.d(new byte[]{-110,-67,-104,121,86,45,25,-30,-58,-18,-128,123,86,62,38,-32,-6,-91,-97,98,121,41,20,-11,-46,-85,-111,102,30,43,58,7,-96}, 189);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{23,-4,-47,-90,-126}, 114), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{36,18,-31,-62,-89,-128,124,73}, 84), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-59,-77,-127,97,65,60,34,-11,-52,-69,-97,105,127,37,2,-19,-55}, 183), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{46,-46,-17,-113}, 126), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{55,21,-6,-39,-69,-65,113}, 91), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-72,-108,91,65,38,9,-27}, 209), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-92,-112,114,65,55,2,-8,-5,-95,-122,105,69}, 214), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-93,-118,112,74,50,5,-36,-38}, 188), com.pp.gossiphub.Guard.d(new byte[]{93,-69,-100,-5}, 110))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{105,18,50,-51,-5,-122,-80,83}, 40);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{-24,-67,-109,110,64,42,23,-21,-62,-95,-85,-105,114,82,123,28,-8,-47,-69,-109,113,26}, 169));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{39,12,-31,-10,-46}, 66), cleanEmail).toLowerCase(Locale.US);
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

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-117,-74,-111,100,82,76,113}, 164) + uid + com.pp.gossiphub.Guard.d(new byte[]{-71,-36,-90,-101,125}, 151), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{109,12,60}, 42), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-79,-19,-71,-124,123,94,111}, 147))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{6,39,-42,-13,-113,-86,92,127}, 84);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{-106,-116,96,66,83,59,93,-24,-44,-6,-104,123,84,51,6,-25,-109,-89,-126,117,93,110,9,-19,-33,-85,-117,105,84,35,75}, 195));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{22,-30,-38,-71}, 120).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{62,3,-19}, 75), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{127,84,57,30,-6}, 26), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{28,-2,-59,-91,-104,114,75,14,30,-18,-61,-88}, 120), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{42,8,-13,-53,-96,-68,102,68,54,54,29,-8,-29,-78,-98}, 72), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{85,53,25,-25,-50,-87,-76,103,70,44,2,-22}, 49), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-63,-96,-80,120,72,62,24,-29,-58,-90}, 146), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-114,112,78,50}, 188), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-78,-114,96,67,41,15}, 208), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{3,-31,-15,-31,-81,-103,122,73,54,22}, 97), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{63,17,-16,-44,-83,-90,106,82,37,16,-32}, 94), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-20,-36,-88,-115,127,79,45,55,-26,-46}, 143), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{53,25,-28,-62,-118,-104,124,85,56,30}, 89), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{30,-7,-38,-77,-86,120,90,49,20,-2,-36,-85,-98}, 121), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-11,-111,-73}, 165), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-76,-22,-68,-121,102,65,114}, 150))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{4,33,-48,-15,-115,-90,66,102,26,40,-45,-18,-104,-69}, 86);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{18,18,-5,-35,-75,-117,46,89,35,75,-7,-56,-66,-126,38,65,33,21,-21,-62,-91,-1,-100,116,82,63,19,-9,-33,-7}, 84));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-80,-109,123,71,59,9}, 209), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{11,-23,-55,-88,-128,96}, 105), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-92,-124,106,124,48,4,-31,-20,-47,-77}, 198), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{110,13,46,-61,-2,-124,-67,87,101,7,43,-54,-26,-122}, 47);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{112,43,11,-14,-128,-34,-67,-98,115,78,52,13,-72,-33,-73,-122,52,81,55,20,-2,-113,-84,-116,98,69,47,13,-89,-61,-81,-106,101,65,46,4,-28,-65,-36,-92,-36,90,94,52,17,-7,-104}, 36) : (com.pp.gossiphub.Guard.d(new byte[]{-123,-128,97,78,53,49,10,-67,-2,-70,-108,119,93,51,76,-75}, 196) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{10,-24,-45,-85,-128,92,70,36,22,22,-3,-40,-125,-110,126}, 104), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-85,-117,123,69,40,15,-42,-59,-88,-126,96,72}, 207), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{52,-41,-16,-99,-92,94,123,17,41,-55,-3,-125,-86,77,120,10,42,-57,-24,-121,-91}, 117);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-2,-67,-98,115,78,52,13,-72,-37,-71,-106,127,86,54,81,-28,-64,-18,-116,98,68,62,1,-19,-43,-26,-127,97,85,43,2,-27,-65,-106}, 191) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{29,125,82,-36,-59,-93,-102,100,1,47,15,-1,-63,-92,-125,37,72,44,5,-24,-50,-97,-73,-114,60,85,53,13,-72,-42,-70,-103,123,68,55,21,-66,-113,-115,-126,98,95,43,10,-4,-121,-89,-127,105,74,44,65,-12,-16,-98,-88,-110,121,83,55,28,-71}, 52);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-97,-70,-99,104,94,56,69}, 176) + uid + com.pp.gossiphub.Guard.d(new byte[]{115,25,-11,-52,-74,-109,73,81,49,5,-5,-46,-75,-80,103,73,98,1,-7,-58,-90}, 92), idTok), com.pp.gossiphub.Guard.d(new byte[]{-26,-128,-96}, 182), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-73,-62,-91,-112,102,64,125}, 152) + uid + com.pp.gossiphub.Guard.d(new byte[]{121,17,-15,-59,-69,-110,117,112,35,2,-24,-50,-90,-57,98,84,41,11}, 86), idTok), com.pp.gossiphub.Guard.d(new byte[]{3,39,-59}, 83), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-9,-126,101,80,38,0,-67}, 216) + uid + com.pp.gossiphub.Guard.d(new byte[]{-67,-48,-96,-97,81,91,41,25,-7,-64,-89,-119,40,79,55,12,-20}, 146), idTok), com.pp.gossiphub.Guard.d(new byte[]{67,103,5}, 19), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-91,-36,-69,-126,116,86,107}, 138) + uid + com.pp.gossiphub.Guard.d(new byte[]{126,28,-18,-35,-71,-77,103,69,46,1,-23,-120,-81,-105,108,76}, 81), idTok), com.pp.gossiphub.Guard.d(new byte[]{42,-52,-20}, 122), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-124,-65,-102,109,85,53,74}, 171) + uid + com.pp.gossiphub.Guard.d(new byte[]{72,-29,-56,-91,-118,110,15,42,44,17,-13}, 103), idTok), com.pp.gossiphub.Guard.d(new byte[]{3,39,-59}, 83), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-13,-112}, 188);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-63,-21,-103,-77,78,120,27}, 143);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{75,83,61,25,-10,-36,-8,-125,121,21,55,28,-4,-33,-75,-116,122,13,56,4,-86,-17,-95,-107,99,71,37,16,-25,-113,-32,-100,-106,120,95,48,90,-16,-42,-93,-109,103,90,54,6,-79,-45,-96,-128,99,73,40,30,-32,-57,-87,-56}, 30);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{74,42,3,-22,-52}, 38), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{33,24,-9,-63,-69,-99}, 82), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{31,46,-55,-10,-114,-90,79,105}, 76);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{110,40,17,-31,-60,-80,-120,116,102,30,45,14,-12,-50,-68,-101,99,95,58,26,-77,-58,-93,-103,104,73,40,30,-18,-50,-25}, 39);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-22,-102,-81,85,108,8,48,-44,-3,-97}, 188);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{112,39,2,-11,-19,-41,-87,-123,59,76,56,13,-5,-62,-11,-104,124,81,58,21,-21,-128}, 35);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{27,-2,-28,-66,-101}, 125), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-82,124,71,62,50,-32,-62,-87}, 179), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-39,-122,-115,126,82}, 124), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-97,-69,81,97,3,44,-51,-20,-116,-72,79,107}, 177);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{126,33,9,-22,-39,-84,-56,116,79,34,10,-93,-53,-81,-64,-98,121,92,53,21,-76}, 46);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-102,-95,-128,119,67,35,64}, 181) + uid + com.pp.gossiphub.Guard.d(new byte[]{101,0,-6,-57,-87}, 75), tok), com.pp.gossiphub.Guard.d(new byte[]{-123,-92,84}, 194), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-119,-93,81,123,6,48,-45}, 199);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{103,45,19,-15,-54,-74,-120,34,84,46,62,8,-4,-43,-73,-101,123,84,50,88}, 41);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{15,19,3,-2,-35,-72,-59}, 45))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-116,-110,-124,127,94,57,74,-67,-110,-11,-43}, 174))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-38,-17,-115,-80,72,115,13,36,-38,-32,-108,-76}, 155);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-61,-54,-67,-98,101,68,36,73,-19,-33,-74,-116,118,70,38,65,-17,-19,-98,-71,-99,111,91,59,25,-28,-45,-11,-122,102,94,52,3,-81,-54,-88,-126,98,79,45,70}, 144);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-26,-126,-78,90,97,17,48}, 168);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{56,-17,-37,-66,-126,116,5,39,11,-25,-62,-85,-1,-104,124,85,55,31,-3,-106}, 107));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{113,75,49,16}, 31).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{108,15,40,-59,-4,-122,-77,89,107,11,55,-35,-25,-113,-118,-80,89}, 45);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-61,-62,-93,-80,-117,115,72,123,8,-4,-37,-72,-124,113,20,33,23,-4,-33,-71,-117,105,12,41,19,-87,-23,-93,-117,108,74,109}, 130);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-16,-106,-92,88,115,10,49,-49,-19,-123,-92,76,108}, 180);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-116,126,64,48}, 186), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{122,86,56,27,-15,-41}, 24), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-69,-105,71,69,51,20,-25,-36,-68}, 187), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{84,119,16,61,-60,-2,-101,-79,79,109,5,36,-52,-20}, 21);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{12,31,-1,-58,-12,-110,113,82,63,26,-32,-39,-20,-126,121,9,42,6,-24,-53,-95,-121,45,69,41,44,31,-1,-48,-66,-98,57,90,46,86,-44,-48,-66,-101,127,30}, 88) : (com.pp.gossiphub.Guard.d(new byte[]{-38,-39,-70,-105,98,88,33,84,-47,-45,-65,-98,106,74,119,76}, 155) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-93,-98,100,77,23,3,-29,-45,-83,-128,103,126,41,59}, 173), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{111,14,47,-60,-1,-121,-68,88,98,0,50,-54,-31,-124,-65,-77,81,126,23,62,-34}, 46);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-52,-66,-114,101,64,100,22,-20,-61,-81,-86,-112,121,18,123,42,-11,-35,-74,-123,112,20,32,27,-10,-34,-17,-121,99,12,42,13,-24,-63,-87,-56}, 138) : com.pp.gossiphub.Guard.d(new byte[]{-42,-43,-74,-101,102,92,37,80,-26,-35,-19,-114,100,95,39,12,-89,-46,-86,-60,98,76,46,20,23,-5,-49,-4,-97,127,79,49,20,-13,-101,-12,-80,125,95,36,14,-19,-39,-20,-86,110,68,33,9,-90,-47,-85,-61,119,79,34,54,16,-7,-110}, 151);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,118,107,54,31,-16,-39,-93}, 215), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{6,35}, 73);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-54,-26,-106,-66,69,77,108}, 132);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-12,-82,-66,-100,113,89,123,14,-10,-104,-92,-113,123,87,115,5,-8,-60,-89,-50,75,69,57,15,-21,-55,-76,-125,43}, 161);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-3,-120,-81,84,108,8,33,-53}, 174);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{31,27,-32,-42,-75,-125,121,91,55,77,-4,-39,-91,-99,109,68,50,12,-21,-51,-30,-107,114,118,89,58,25,-23,-33,-67,-42}, 86);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-30,-110,-89,93,100,16,40,-52,-27,-121}, 180);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{127,46,9,-4,-38,-82,-110,124,4,53,3,-12,-52,-53,-2,-111,115,88,49,28,-4,-103}, 44);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-16,-41,-117,-105,112}, 150), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{97,7,57,-70,-20,-27,-39,42,109,124,45}, 58), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-128,-81,80,119,21,35,-44,-15,-118,-80,68,100}, 203);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-122,-103,113,82,33,20,-80,-54,-96,-103,105,89,106,8,-88,-47,-89,-119,109,71,98,19,-27,-5,-37,-72,-111,59,81,60,1,-71}, 214);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{9,-24,-24,-70,-99,100,108,62,24,-13}, 121), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-56,-85,-124,89,80,45,7}, 169), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-72,66,106,24,60,-43,-10,-107,-85,81,100,2}, 216);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-112,-77,-101,124,79,62,90,-22,-47,-80,-104,53,93,61,82,-9,-39,-67,-99,121,2}, 192);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-98,-91,-100,107,95,63,68}, 177) + uid + com.pp.gossiphub.Guard.d(new byte[]{-113,-86,-84,-111,115}, 161), tok), com.pp.gossiphub.Guard.d(new byte[]{106,9,63}, 45), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-63,-69,-127,96}, 175).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-98,-124,-110,109,76,39,84}, 188))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{38,-59,-26,-117,-74,76,117,31,22,48,-53,-3,-105,-77,93}, 103);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{31,30,-1,-44,-81,-105,108,23,53,29,-15,-48,-71,-47,118,78,39,1,-23,-49,-28,-55,91,78,33,11,-92,-54,-84,-63,97,120,95,52,18,-75}, 94));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-53,-21,-101,-91,72,111,22,42,-58,-24,-117,-95,71}, 143);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{77,40,30,-32,-34,-94}, 44), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-29,-63,-47,-80,-104,120}, 129), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{23,-11,-35,-115,-125,117,78,61,2,-30}, 117), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{13,40,-55,-26,-99,-87,82,122,6,34,-52,-17,-123,-101}, 76);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{107,54,20,-17,-101,-69,-102,123,88,35,27,-32,-109,-69,-126,48,77,47,3,-30,-50,-82,-58,108,78,53,4,-26,-49,-89,-123,46}, 63) : (com.pp.gossiphub.Guard.d(new byte[]{23,22,-9,-36,-89,-97,100,15,12,12,-30,-59,-81,-115,50,7}, 86) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-44,-70,-127,125,86,14,20,-22,-40,-92,-113,110,117,32,12}, 182), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{62,-35,-2,-109,-82,84,109,7,51,-45,-29,-99,-80,87,110,28,32,-51,-26,-119,-81}, 127);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{30,29,-2,-45,-82,-108,109,24,62,5,-75,-40,-68,-111,122,85,43,78,-7,-61,-21,-117,103,71,51,14,-32,-42,-29,-122,100,86,86,61,24,-78}, 95);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{102,4,-18,-59,-96,-118,112,71,50,79}, 73) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{80,-9,-49,-76,-108}, 126), tok), com.pp.gossiphub.Guard.d(new byte[]{36,-57,-11}, 99), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{34,30,-26,-59}, 76).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-51,-32,-99,-68,76,110,20,0,56,-46,-23,-107,-66}, 134);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-61,-43,-85,-117,104,65,107,9,-26,-52,-94,-58,107,75,55,66,-25,-49,-54,-80,-103,50,27,25,17,-3,-44,-67,-43,119,92,54,20,-80,-64,-68,-51,111,68,36,29,-23,-60,-78,-59,69,71,47,8,-18,-79}, 145);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{0,30,8,11,-22,-51,-2}, 34))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{79,104,31,56,-58,-3,-123,-92}, 29);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{108,40,1,-21,-61,-95,-60,119,77,97,22,26,-20,-44,-70,-126,58,90,55,19,-13,-101}, 42));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{57,20,-30,-36,-94,-106}, 88), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{112,31,32,-57,-27,-109,-93,91,120,23,53}, 59);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-101,-122,100,95,107,24,-20,-52,-94,-125,104,4,32,13,-27,-59,-97,-74,-100,111,27,56,28,-3,-39,-10,-111,125,64,51,19,-4,-54,-86,-61}, 207);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-53,-92,-100,92,70,36,22,22,-3,-40,-81}, 166), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{41,8,-1,-35,-121,-109,115,67,61,16,-9,-62}, 92));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{70,54,22,-12,-43,-94,-117,105,115,47,15,-1,-63,-92,-125}, 52), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{19,-27,-5,-37,-72,-111,126,94}, 97), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{68,90,40,20,-1,-34,-123,-112,124}, 32), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{98,95,49}, 23), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{89,47,13,-19,-62,-85,-128,96,124,32,24}, 43), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-43,-94,-113,100,64}, 176), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-74,-122,102,68,37,50,27,-7,-29,-66,-105,120,81,59}, 196), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{100,80,48,22,-9,-36,-75,-117,81,76,56}, 22), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{40,28,-4,-46,-77,-104,113,87,13,16,-28}, 90), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-22,-105,-78,77,103,24,44,-55,-29,-97,-70,81,112,7,37,-33,-37,-5,-117,-75,88,127}, 144);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-42,-55,-87,-84,-34,113,85,56,31,-9,-53,-78,-42,126,81,42,82,-8,-61,-17,-113,97,94,46,11,-19,-47,-25,-121,102,80,42,20,-32,-44,-38,-70,-35,115,85,122,13,-16,-34,-91,-43,112,86,36,24,-13,-54,-32}, 130);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-68,-101,98,66,26,7,-20,-41,-81,-108}, 201), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-21,-35,-77,-109,112,89,54,22}, 153), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{100,11,52,-45,-22,-122,-69,77,102,2,60,-37,-15,-121,-91,69,90,115,24,56}, 47);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-31,-68,-102,97,17,59,10,-9,-115,-92,-118,121,9,58,2,-25,-58,-84,-122,102,1,41,43,13,-67,-47,-70,-126,112,85,34,27,-75,-48,-74,-124,120,83,42,78,-31,-59,-90,-125,125,8,111}, 181) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-97,-70,-104,106,82,57,28,-21,-98,-8}, 191);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{81,52,25,-10,-19,-72,-108}, 54), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-61,-83,-116,-112,105,88,56,36,-3,-40,-75,-110,101}, 162));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-19,-57,-90}, 140).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-103,-90,94,101,25,48,-55,-20,-127,-82,85,109,1,52,-57,-25,-120,-90,70}, 212);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{103,83,49,31,-3,-41,-6,-34,89,91,58,85,-45,-46,-65,-108,99,8,110,6,-23,-46,-71,-55,105,85,35,69,-32,-54,-79,-128,98,115,91,57,82,-69,-11,-73,-108,110,22,37,17,-31,-97,-95,-126,96,74,56,15,-1,-118,-94,-115,126,85,101,5,-15,-57,-31,-106,-98,114,84,56,85}, 32);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{34,-59,-18,-121,-66,77,86,109,16,61,-49,-7,-111}, 101);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-30,-67,-99,96,18,58,21,-10,-114,-92,-97,43,76,38,26,-89,-127}, 182) + licGame + com.pp.gossiphub.Guard.d(new byte[]{60,22,121,22,-8,-62,-11,-45}, 27) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{48,24}, 23);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-7,-55,-87,-101,109,81,56,24,-54,-48,-78,-117,98}, 157), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-87,-109,122,64,58,2,-11,-6,-91,-105}, 204), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-55,-89,-97,127,95,21,27,-19,-61,-93,-128,105,70,38,62,-31,-21}, 175), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-109,-78,79,106,17,43,-62,-8,-126,-86,74}, 216);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{15,18,-16,-53,-9,-102,124,87,54,28,-30,-43,-17,-123,104,85,107,2,-24,-37,-25,-121,105,86,38,3,-27,-39,-97,-69,-123,108,82,40,28,-4,-103}, 91);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-65,-106,123,80,11,31,-5,-46,-75,-127,125,72,63}, 216));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{-88,-108,123,67,59,13,-12,-7,-92,-112}, 205), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-57,-84,-73,110,66}, 108), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-51,-92,-102,96,84,35,48,-17,-39}, 150), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{25,-23,-55,-69,-115,113,88,56,42,-16,-46,-85,-126}, 125), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-77,-110,111}, 216), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-1,-55,-81,-113,108,69,34,2,-38,-59,-73}, 141), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-96,-102,100,84}, 150), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{14,53,44,27,-17,-49,-12}, 33) + uid + com.pp.gossiphub.Guard.d(new byte[]{116,29,-8,-43,-78,-87,121,93,48,23,-1,-61,-86,-99,34}, 91) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-7,-100,102,91,61}, 215), tok), com.pp.gossiphub.Guard.d(new byte[]{43,-49,-19}, 123), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{94,-60,-46,-83,-116,103,20}, 124))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-107,-93,65,97,6,47,-34,-26,-2,-105,-79}, 199);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{-40,-36,-75,-105,127,93,120,3,-7,-107,-75,-112,102,88,38,14,-6,-56,-20,-116,107,68,45,71,-23,-53,-28,-126,97,66,47,42,16,-23,-110}, 158));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-2,-36,-82,-98,117,80,11,26,-10}, 154), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-24,-43,-65}, 157), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-57,-84,-127,-106,114}, 162), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{16,-7,-46,-69,-99}, 117), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-53,-67,-109,115,80,57,22,-10,-18,-79,-101}, 185), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{60,27,-30,-62,-102,-128,102,84,40,3,26,-19}, 73), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-90,-111,119,109,50,31,-6,-64,-71}, 182), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{82,63,5,-61,-33,-65,-113,113,84,51,6}, 63), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-94,-118,106,72,41,6,-17,-51}, 208), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-75,-117,107,72,33,14,-18,-10,-86,-98}, 177), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-92,-112,112,86,55,28,-11,-53,-111,-120,97,74,35,5}, 214), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-101,116,93,63}, 215), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-65,-119,111,79,44,5,-30,-62,-102,-128,102,84,40,3,26}, 205), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{72,60,28,-14,-45,-72,-111,119,109,48,4}, 58), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-70,-128,98,68,16,28,-24,-56,-82,-113,100,77,35,57,-28,-48}, 180), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-51,-65,-106,108,86,38,17,-34,-63,-53}, 168), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-87,-55,-83,-128,103,79,51,58,13,-78}, 134) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-103,-68,-122,123,93}, 183), tok), com.pp.gossiphub.Guard.d(new byte[]{-19,-99,-81,89,113}, 189), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{-118,-104,-114,113,80,51,64}, 168))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{41,-33,-3,-99,-78,91,106,18,50,-37,-3}, 123);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{127,57,30,-6,-48,-80,-45,102,94,112,2,-17,-33,-89,-53,97,76,49,71,-12,-64,-96,-122,103,76,37,59,80}, 57));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-1,-102,125,72,62,24,-91}, 208) + uid + com.pp.gossiphub.Guard.d(new byte[]{117,16,-22,-41,-71}, 91), tok), com.pp.gossiphub.Guard.d(new byte[]{-2,-99,-93}, 185), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-92,-119,110,74}, 170), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{61,-38}, 114);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{90,118,6,46,-43,-3,-100}, 20);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-56,-46,-70,-104,117,93,119,2,-6,-108,-95,-105,117,85,42,3,-83,-57,-82,-109,39,8,4,14,-32,-57,-88,-62,104,78,75,59,15,-14,-34,-82,-39,123,88,56,27,-15,-48,-90,-104,127,65,96}, 157);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-90,-120,99,82,40}, 196), com.pp.gossiphub.Guard.d(new byte[]{102,68,-94,-121,-27,-58,33,29,124,93,-70}, 86));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{40,4,-29,-62,-90}, 70), com.pp.gossiphub.Guard.d(new byte[]{-124,-30,-60,37,7,120,95,-65,-98,-5,-36}, 180));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{82,80,61,22,-7,-49}, 32), com.pp.gossiphub.Guard.d(new byte[]{13,109,77,-82,-114,-17,-58,36,7,100,69}, 61));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{121,68,59,30,-2,-106,-28,-59,111,65,53,3,-10,-48,-84,-112,100,14,88,49,18,-5,-41,-65,-104,104,94,37,91,-9,-36,-65,-34,102,30,97,29,-2,-60,-96,-116,107,83,53,74,-12,-45,-81,-114,100,46,17,57,29,-17,-37,-69,-103,100,83,38,91,-69,-42,-76,-106,110,91,33,24,-94,-123,-83,-121,100,83,40,1,-19,-42,-78,-49,-100,113,83,58,18,-3,-106,-71,-121,102}, 17), com.pp.gossiphub.Guard.d(new byte[]{-21,-114,-66}, 172), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-88,-124,105,71,46,26}, 206));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{66,84,63,14,-12}, 32), com.pp.gossiphub.Guard.d(new byte[]{-93,-115,108,75,45}, 205), com.pp.gossiphub.Guard.d(new byte[]{-5,-57,-92,-115,96,80}, 137)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{43,3,-28,-36,-70,-108,68,80,60,26,-21}, 88), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{78,43}, 33), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{62,8,-21,-41,-91}, 91), com.pp.gossiphub.Guard.d(new byte[]{-30,-92,-99,109,64,52,12,-16,-38,-30,-105,101,109,87,59,21,-8,-37,-83,-111,120,88,117,18,-14,-37,-67,-107,107,0}, 171));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{69,36,44,-2,-39,-96,-80,98,68,47}, 53), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-84,-113,104,117,60,1,-29}, 205), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{52,29,-18,-57,-95}, 81), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{2,-1,-47}, 119), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{74,40,26,-30,-55,-84,-73,110,66}, 46), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{64,39,8,-31,-4,-85,-123}, 39), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-20,-46,-76,-124,112,74,45,15,-33,-5,-33,-92,-113}, 136), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-91,-126,114,77,43,7}, 200), method == null ? com.pp.gossiphub.Guard.d(new byte[]{121,113,56,11,-1}, 27) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{84,77,38,34,-11,-33}, 32), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-59,-72,-97,122,90,114,72,-87,-43,-76,-50,111,78,36,114,31,-24,-56,-76,-41,104,77,50,5,-31,-102,-68,-100,99,85,33,10,-24,-34,-27,-119,102,69,104,7,-11,-51,-20,-114,105,80,16,60,8,-27,-106,-79,-100,97}, 173), com.pp.gossiphub.Guard.d(new byte[]{108,20,41,-51}, 60), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-25,-52}, 136), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-21,-33,-66,-124,120}, 142), com.pp.gossiphub.Guard.d(new byte[]{-38,-36,-89,-111,99,71,41,76,-8,-49,-69,-98,98,84,101,22,-26,-47,-79,-113,-111,109,88,114}, 147));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-30,-57}, 141), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{39,19,-14,-16,-52}, 66), com.pp.gossiphub.Guard.d(new byte[]{34,-8,-44,-74,-97,119,17,36,0,-82,-33,-87,-118,105,65,104,23,-25,-36,-87,-122,108,85,96,56,31,-23,-39,-84,-101,96,24,36,19,-25,-62,-74,-128,63,16,31,2,-24,-51,-72,-113,41,92,53,31,-91,-59,-92,-125,104,78,17}, 119));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
