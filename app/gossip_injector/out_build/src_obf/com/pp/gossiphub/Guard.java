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
    private static final byte XOR_MASK = (byte) 21;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-37,-49,67,-11,124,83,-118,-22,94,2,5,-70,-11,-113,12,78,-66,37,-64,-25,19,24,-62,-17,-18,71,1,-114,97,-99,-15,-58};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{78,71,75,-5,59,113,-67,-85,-123,-119,-92,-88,-124,-80,-116,-79,96,108,20,9,70,-74,-85,25,-117,101,-22,98,-79,37,43,48};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{96,117,-77,87,94,-46,86,-24,-58,-125,-121,10,-122,-42,29,-30,-31,-107,50,53,28,-81,-124,36,59,57,-128,-41,75,31,-75,19};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{118,115,78,4,65,72,17,33,34,39,40,11,25,24,2,28,-85,-19,-9,-9,-56,-58};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{79,-71,-8,-70,93,-51,94,84,26,-25,104,9,85,60,-62,-90,23,-81,-6,-3,-9,67,-95,23};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-97,-93,75,4,122,82,-80}, 204)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{10,4,-19,-38,-88,-113,97,105,34,12,-24,-58,-38,-83,-119,50,67,55,21}, 75));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-57,-68,-121,99,83,42,29,-93,-51,-71,-103,106}, 118));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-28,-33,-66,-103,38,87,52,10,-4,-38,-118,-114,115,107}, 140));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-50,-79,-112,115,81,111,16,13,-15,-59,-91,-77,117,74,44}, 166));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{45,-48,-9,-110,-66,80,77,113,5,37}, 101));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-112,-93,66,101,7,44,-62,-29,-97,-73,87}, 216));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{39,7,99,93,-94,-97,-32,-63,63}, 22), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{48,22,-68,-61,-65,-115,120,3,45,5,-18,-37,-89,-114,98,11,60,19,-19,-46,-91,-69,-48,69,76,52,9,-4,-36,-107,-124,124,80,52,23}, 84),
                com.pp.gossiphub.Guard.d(new byte[]{40,14,-92,-37,-89,-123,112,11,37,13,-26,-45,-81,-74,-102,51,68,43,21,-22,-35,-77,-40,77,68,60,1,-12,-44,-121,-117,97,92,46,24,-6}, 76),
                com.pp.gossiphub.Guard.d(new byte[]{63,20,-9,-105,-85,-106,99,71,61,24,-68,-62,-91,-115,125,89,62,10,-2,-52,-26,-86,85}, 92),
                com.pp.gossiphub.Guard.d(new byte[]{-91,-124,36,78,33,19,-18,-48,-90,-51,110,82,48,48,13,-8,-40,-11,-106,106,72,51,88,-10,-37,-95,-105,63,125,46,7,-29}, 204),
                com.pp.gossiphub.Guard.d(new byte[]{76,33,0,-94,-40,-67,-128,110,83,104,22,-27,-51,-90,-119,111,112,85,115,47,-6,-44,-67,-80,120,89,62}, 47),
                com.pp.gossiphub.Guard.d(new byte[]{-69,-127,125,2,40,11,-25,-47,-82,-125,43,84,42,12,-28,-114,-17,-73,-109,121}, 207)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{121,5,-26,-36,-79,-34,99,74,34,11,-93,-40,-66,-120,124,82,53}, 86)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-126,-121,117,80,55,3,-64,-58,-86,-41}, 214))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{20,45,31,-2,-39,-87,-86,112,92,109}, 64).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{21,41,10,-8,-43,-6,-121,118,94,55,95,-30,-49,-67,-97}, 58)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-86,-98,114,84}, 185))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-31,-48,-87,-50,104,82,109,51,17,-14,-52}, 134))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-34,-75,-117,112,71,37}, 166))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-17,-47,-79,-113,-116,123,89}, 131))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-95,-100,115,77,50,5,27}, 166))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{32,2,-24,-38,-67,-123,117,81,54,2,-10,-60}, 76))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{90,60,22,-32,-45,-65,-108,103,65,34,7}, 54))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{20,-2,-44,-91,-99,125,87}, 120))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{48,-48,-27,-17,-39}, 101));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{68,55,16,-25,-43,-77,-16,-120,51,88,58,14}, 37));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{77,99,16,88,-84}, 24)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{72,37,7,-18,-50,-95,-53,110,80,45,15}, 43));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-13,-9,-97,-48,46,14,108}, 160));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{62,-34,-17,-27,-33}, 107)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{120,2,40,-91,-107,-13,-45}, 43));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{-118,-89,70,88}, 199).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-22,-118,-69,49,3}, 191)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{126,56,21,-16,-31,-103,-79,61,27,123}, 54));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{35,-25,-56,-85,-76,78,100,118,86,-76}, 107)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-15,-118,-67,34,111,9,41,-90,-8,-116,-91,86,17,19,3,-27,-60,-42,-80,-102}, 176));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{58,-33,-22}, 123)), new IvParameterSpec(iv));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{-24,-109,-72,-102,110}, 158))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{108,12,49,-69,-115}, 57));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{26,-9,-39,-80,-100,115,29,56,2,-1,-63}, 121));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{120,24,45,-89,-111}, 45)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-13,-59,-90,-126,105,115,34,14}, 145), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{108,86,60,24,-6,-61,-67}, 25);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{121,24,43,-50,-11,-10,-97}, 41) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-111,-73,68,12,120}, 196)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-118,-44}, 156));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-91,-81,-116,-123}, 128), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{-108,-65,70,24,100,67,-94,-127,-32,-33,62,29,124,91,-70,-103,-8,-41,54,21}, 216);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{18,40,62,-77,-113,-23,-51}, 65));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-7,-116,-87,75,121,19,86,-1}, 170).getBytes(com.pp.gossiphub.Guard.d(new byte[]{77,99,16,88,-84}, 24)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{43,-55,-6,-10,-62}, 126)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{60,-57,-2,-79}, 112) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-43,-47,-70,-103,74,112,22,68,-96,-126}, 157));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{-99,-103,114,81,2,56,-50,-100,-8,-38}, 213)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{116,20,25,83,-91}, 33)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-126,-10,-41,124}, 167), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{69,36,44,-2,-39,-96,-80,98,68,47}, 53), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{78,45,14,-45,-50,-89,-120,97,75}, 47), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-126,95,106,87,57}, 163), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{61,24}, 70) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-68,-95,124,80,55,21,-18,-25,-91,-109,102,81,39}, 161), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{114,81,50,47,-24,-49,-96,-119,84,70,32,11,-30,-56,-74,-127,112,125,43,19,16,-16}, 19), cleanGl)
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
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{66,37}, 57) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{15,-18,-30,-80,-109,106,102,52,30,-11}, 127), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-33,-76,-103,126,90}, 62), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-49,-80,-100}, 62), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-101,72,81,52,25,-10,-19,-67,-103,108,75,35,31,-18,-39,-106,-126,116,73,43}, 186), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{74,41,10,-41,-58,-86,-119,107,84,29,19,-27,-20,-37,-87}, 43), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-51,-110,-97,110,75,37}, 112), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-44,-77,-67,109,72,79,1,17,-11,-40}, 164), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-7,-42,-69,-112,116}, 32), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-93,-126,99,64,75,52,24}, 194), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{76,47,8,-43,-50,-87,-118,99,122,40,10,-31,-60,-82,-84,-101,110,99,49,9,-10,-42}, 45), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{59,26,-5,-24,-73,-103,120,92,37,46,-30,-54,-67,-120,120}, 90), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{59,26,-5,-24,-91,-112,117,95}, 90), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{9,47,-36,-108,-32}, 92));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-35,-13,-128,-56,60}, 136));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{53,16,-15,-18,-75,-126,111,68,32}, 84))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-95,-66,117,118,90}, 132))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-68,-95,115,93,54,31}, 161))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-20,-49,-88,-75,96,76,24,18,-22,-49,-90,-116}, 141))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-50,-83,-114,83,89,47,15,-6,-62,-75,-115,91,87,45,10,-27,-15}, 175))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{50,17,-14,-17,-69,-127,102,73,37,53,-20,-48,-73}, 83))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-39,-76,-107,74,83,50,31,-12,-17,-93,-121,110,73,37,25,-20,-37,-104,-116,118,75,45}, 184))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{66,33,2,-33,-2,-46,-79,-109,108,101,43,29,-28,-45,-95}, 35))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-102,71,68,51,20,-8}, 187))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{91,63,22,-15,-35,-95,-108,79,68,43,20}, 55))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-29,-47,-95,-101,119,89,42,10,-46,-51,-65}, 149))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-70,-103,87,75,46,21,-37,-49,-85,-126}, 202), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{34,1,-30,-1,-40,-65,-112,121,100,54,16,-5,-46,-72,-122,113,64,13,27,-29,-64,-96}, 67), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-60,-89,-105,107,87,37}, 165), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-44,-88,-97,103,95,41,24,-43,-56,-68}, 177), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{10,-23,-25,-69,-98,101,107,63,27,-14}, 122), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-51,-110,-117,106,71,44,55,-21,-49,-90,-127,109,81,36,19,32,-12,-50,-77,-107}, 112), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-28,-57,-73,-117,119,69}, 133), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-50,-78,-103,97,85,35,22,-37,-62,-74}, 171), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-67,-45,-79,-127,96,72,40,52,-18,-52,-66,-114,101,64,55,76}, 146) + devId + com.pp.gossiphub.Guard.d(new byte[]{93,-8,-62,-65,-127}, 115), tok), com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-88}, 190), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-110,-112,-122,121,88,59,72}, 176))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{3,-31,-15,-48,-72,-104}, 97), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-21,-52,-65,-124,100}, 111), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-21,-74,-108,111,27,62,28,-18,-34,-75,-112,52,90,33,81,-32,-54,-68,-128,109,69,47,7,-4,-53,-65,-59,102,66,44,15,-27,-5,-98,-65,-123,59,123,61,21,-2,-40,-5}, 191) : (com.pp.gossiphub.Guard.d(new byte[]{-117,-117,123,69,40,15,-87,-22,-90,-120,107,65,39,88,-95}, 207) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{45,-35,-17,-103,-79}, 125).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{12,52,-55,-19}, 92));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{123,111,41,-44,-53,-18,-16,-79,126,78,49,23,-13,-101,-102,-126,118,64,35,25,-21,-53}, 35), com.pp.gossiphub.Guard.d(new byte[]{105,25,35,-43,-3}, 57));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-54,-55,-86,-115,119,82}, 139), com.pp.gossiphub.Guard.d(new byte[]{33,47,14,-15,-43,-72,-101,109,81,56,24,-70,-34,-96,-99,127}, 64));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{104,47,30,-24,-108,-103,-112,115,91,32}, 61), com.pp.gossiphub.Guard.d(new byte[]{40,-57,-6,-99,-92,62,113,61,25,-22,-64,-71,-61,58,4,121}, 120));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{21,26,-6,-57,-73,-97,100,2,26,20,-4,-50}, 86), com.pp.gossiphub.Guard.d(new byte[]{125,75,42,21,-15,-44,-73,-127,125,92,60,94,-6,-36,-95,-125,55,11,41,1,-23,-43,-75,-128,112,30,23,53,-58,-78,-122}, 28));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-110,-78,67,9,123}, 199)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{-58,-2,-92,114,77,44,7,-76,-113}, 189) + code + com.pp.gossiphub.Guard.d(new byte[]{-85,-124,-96,-106,113,77,51,66,69,-68,-11,-120,-81,74,25}, 135) + code + com.pp.gossiphub.Guard.d(new byte[]{127,1}, 93);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{11,41,-38,-106,-30}, 94)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{25,5,17,-20,-61,-90,-41}, 59))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{-52,-12,-86,124,71,38,1,-78,-107}, 183) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-10,-62,-70,-103}, 152).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-67,-105}, 212))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-90,-118}, 207), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{74,63,29,-32,-102}, 43) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{25,63,-52,-124,-16}, 76));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-63,-79,-112,110,82}, 164))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{88,46,9,-11,-53}, 61));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{86,63,10,-21,-42,-79,-112}, 59), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{46,-57,-24,-127,-85,89,96,28,42,-47,-11,-109}, 107))) return com.pp.gossiphub.Guard.d(new byte[]{-14,-69,-108,125,95,114,16,-4,-35,-85,-116,104,82,106,12,-16,-50,-75,-111,119,13,98,50,-9,-10,-54,-66,-108,59,78,54,88,-60,-33,-78,-102,51,123,63,94}, 183);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-60,-19,-2,-105,-79,67,117,21,45,-57,-15,-103,-96,90,119}, 129)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{125,29,36,-48,-4,-122,-86,82,96,4,45,-64,-26,-104,-91,87,97,7,39,-49,-12,-10,-97,-79,79}, 52)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{117,21,44,-40,-12,-98,-78,74,100,18,33,-62,-25,-128,-68,73}, 60))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-114,-120,115,69,47,11,-27,-128,-38,-77,-100,117,87,122,22,-22,-105,-90,-108,103,64,37,30,-30,-53,-32}, 199);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{75,126,27,50,-57,-25,-105,-90,71,100,29,35,-44}, 28))) return com.pp.gossiphub.Guard.d(new byte[]{19,3,-14,-45,-56,-79,-113,120,27,55,12,-21,-61,-10,-105,113,19,51,5,-80,-61,-85,-116,127,95,106,95,-88,-60,-82,-124,118,66,33,21,-27,-19,-51,-13}, 67);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{98,4,63,-55,-21,-113,-95,91,102,15,32,-55,-45}, 43))) return com.pp.gossiphub.Guard.d(new byte[]{43,-10,-36,-71,-124,115,21,49,29,-26,-44,-94,-49,111,13,58,10,-26,-64,-84,-57,99,72,37,10,-18,-127,-95,-69,-102,111,89,40,9,-73}, 123);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{53,-49,-48,-31,-112,-67,85,99,6,57,-61,-30,-112,-71,67,102,2}, 97))) return com.pp.gossiphub.Guard.d(new byte[]{77,87,56,86,-8,-43,-67,-117,49,81,59,26,-24,-63,-69,-98,122,6,103,49,-28,-51,-73,-62,96,0,82,55,19,-23,-49,-65,-39,121,89,50,85,-32,-63,-85,-47,113,72,47,4,-30,-123}, 25);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{49,5,13,-13,-44,-81,-120,115,86,54,87,-14,-48,-70,-102,119,85}, 65))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{83,93,33,23,-13,-47,-68,-117,45,126,31,46,-53,-120,-73,-125,119,73,42,17,-14,-55,-48,-80,-35,120,94,52,16,-3,-45,-8,-43,68,70,48,29,-7,-36,-90,-51,92,123,106,37,-64,-9,-26,-73,80,103,0,65,-14,-22,-46,-72,-113,59,83,55,88,-47,-33,-89,-111,113,83,34,21,-81,-19,-94,-126,120,69,37,13,-87}, 21);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{-18,-116,-72,85,99,6,37,-41,-25,-123}, 170);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{96,39,22,-78,-48,-77,-116,97,88,34,31,-86,-59,-89,-128,111,75,100,69,-94,-45,-91,-69,-101,120,81,117}, 53);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{57,18,-5,-33,-92,-118,96,76,34,8,-17,-10,-91,-120,98,64}, 84), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-92,-119,110,72,49,1,-19,-61,-81,-125,-102,65,80,57,8,-23,-40,-65,-110}, 201), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{-16,-96,-97,46,68,63,75,-23,-36,-70,-107,99,75,48,15,-5,-127,-75,-79,-102,120,78,123,23,-8,-47,-71,-126,112,90,50,28,-14,-43,-31,-50,93,64,46,11,-6,-51,-25,-110,119,93,99,3,-26,-63,-42,-80,-35,111,83,53,11,-20,-37,-81,-37}, 177);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-116,-95,-74,80,105}, 193), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{72,34,22,-28,-45,-53,-127,-117,121,73,41,16,-9,-39,-119,-106,123,87,55}, 36), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-57,-96,-122,88,84,32,21,-10,-53,-77,-123,-101,65,75,57,9,-23,-48,-73,-103,73,86,59,23,-9}, 170), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{63,6,-53,-43,-67,-125,115,74,17,24,-4,-49,-85,-99,109}, 86), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-10,-40,-84,-110,101,65,11,17,-25,-40,-68,-117,81,68,40}, 154), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{70,40,28,-30,-43,-79,-69,117,71,51,19,22,-15,-45,-125,-107,123,84,61}, 42), com.pp.gossiphub.Guard.d(new byte[]{91,-90,-105}, 105)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{35,21,-29,-53,-84,-97,110,117,39,7,-13,-61,-74}, 81), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{73,35,28,-28,-59,-89,-122,98,122,49,17,-18}, 45), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-59,-1,-118,-84,88,110}, 144), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{53,28,17,7,-8,-36,-85,-50}, 21) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{9,-27,-53,-85,-124,98,66}, 108), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{23,-16,-42,-120,-128,112,70,32,27,-2,-34,-112,-115,98,72,46}, 122), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{-29,-33,-95,-104,118}, 151), com.pp.gossiphub.Guard.d(new byte[]{93,88,53,18}, 26));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-48,-12,-121,-93,85,101}, 133), title + com.pp.gossiphub.Guard.d(new byte[]{-20,-103,111,88,61,14,-12,-64,-73,-61,64,84,41,51,26,-67}, 204) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-92,-125,95,123,92}, 194), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{59,84,51,28,-11,-36,-32,-121,127,68,36}, 20), tok), com.pp.gossiphub.Guard.d(new byte[]{-59,-28,-108}, 130), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-27,-120,120,87,25,16,-12,-57,-93,-107,101,49,84,46,19,-11}, 202), tok), com.pp.gossiphub.Guard.d(new byte[]{6,37,43}, 65), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{116,81}, 27), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-52,-85,-124,109,84}, 171), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{93,-63,-43,-88,-113,106,27}, 127))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-78,-126,97,111,58,30,-23,-51,-65,-113}, 211), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{20,-28,-61,-115,-124,96,75,47,25,-23}, 117))) return wrap.toString();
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-51,-84,-92,118,81,40,40,-6,-36,-73}, 189), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-68,-95,116,88,4,14,-10,-45,-78,-104}, 161), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-95,-66,114,122,88,47,25,-24,-46,-122,-116,120,93,48,26}, 132), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,97,91,56,23,-1,-17,-86,-106,125}, 153), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{6,29,-63,-55,-77,-112}, 96), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-59,-96,-66,107,122,71}, 163), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{5,-13,-63,-47,-86,-94,104,66,42,28}, 98), com.pp.gossiphub.Guard.d(new byte[]{-8,-52,-82,-107,99,86,44,60,-10,-50,-85,-70,-112}, 138));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{60,8,-22,-39,-81,-102,96,120,50,10,-17,-58,-84}, 78), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{28,41,4,-7,-94}, 35) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-100,-92,89,125}, 204), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-49,-95,-69,119,77,42,5,17}, 166), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-29,-43,-87,-100,104,95,35,53,-3,-57,-84,-125,107}, 145), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{62,2,-23,-47,-91,-109,102,107,58,28}, 91), com.pp.gossiphub.Guard.d(new byte[]{88,-68,-103,-8}, 107))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{56,27,-12,-23,-68,-112,76,70,62,27,-22,-64}, 89), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{27,-6,-37,-120,-124,112,82,33,23,-30,-40,-112,-102,98,71,46,4}, 122), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{-48,-77,-116,81,89,35,0,-17,-57,-105,-126,126,85}, 177), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{3,126,95}, 49);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{8,-31,-54,-93,-123}, 109), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{28,-31,-61}, 105), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{45,1,-12,-42,-87,-123,122,125,47,1,18,-5}, 73), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-37,-73,-126,120,81,11,23,-9,-57,-71,-116,107,114,37,15}, 185), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-51,-89,-122,102,95,24,20,-32,-41,-90,-106}, 172), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-74,-111,98,75,18,0,-30,-55,-84,-122,116,67,54}, 209));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{92,59,20,-3,-24,-65,-111}, 59), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-37,-86,-105}, 176), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{22,-22,-63,-71,-99,107,94,19,10,-2}, 115), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-6,-56,-82,-102,110,80,55,25,-55,-47,-75,-118,97}, 158), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{40,11,-13,-49,-77,-127}, 73), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{67,-20,-53,-92,-115,116,8,47,23,-20,-52}, 108), tok), com.pp.gossiphub.Guard.d(new byte[]{84,119,5}, 19), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-102,-75,-125,98,110,37,31,-22,-52,-72,-114,36,67,59,8,-24}, 181), tok), com.pp.gossiphub.Guard.d(new byte[]{-38,-7,-113}, 157), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-69,-25,-65,-126,97,68,113}, 153))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{71,33,9,-22,-52,-98,-108,-102,114,88,59,9,-5,-44}, 38), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{11,50,-43,-22,-110,-78,91,125}, 88);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-106,100,71,77,55,9,-27,-101,-86,-117,119,67,51,22,-32,-38,-67,-97,48,91,60,4,-21,-52,-81,-101,109,67,104}, 164);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{115,5,54,-50,-11,-97,-103,-65,84,112}, 37);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-50,-39,-72,-113,107,81,35,15,-75,-62,-78,-121,125,68,111,2,-30,-49,-96,-113,109,6}, 157);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{45,8,-42,-55,-78,-110,109}, 75), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,78,91,42,23}, 211), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{37,0,-34,-60,-35}, 67), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-9,-107,-75,78,117,29,60}, 180);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{60,-16,-54,-78,-108,116,71,54,82,-14,-33,-95,-120,100,75,62,24,-24,-36,-82,-119,107,4,46,11,-14,-45,-42,-80,-102,50}, 122);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{21,-20,-61,-83,-105,113}, 102).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{-98,-79,-116,109,66,57,5,-2,-38,-14,-108,111,66,42,54,-14,-98,-85,-70,-121,32}, 177) : com.pp.gossiphub.Guard.d(new byte[]{6,41,4,-27,-54,-79,-115,118,82,122,44,23,-6,-46,-110,-108,78,81,35,30,-59,-43,-96,-127,102,95,61,10,-78,-57,-82,-109,52}, 41);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{127,84,57,30,-6}, 26), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-54,-72,-117,100,65,58,6,-9}, 186), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{78,62,14,-20,-54,-71,-91,112,87,38,0,-12,-28,-96,-123,104,66}, 60), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-18,-110,-81,79}, 190), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-23,-53,-96,-125,109,105,91}, 133), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{22,-6,-23,-77,-112,127,87}, 127), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-79,-121,103,82,90,45,21,-56,-44,-79,-100,118}, 195), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{49,11,-30,-40,-94,-118,125,100,34}, 84), com.pp.gossiphub.Guard.d(new byte[]{87,-75,-110,-15}, 100))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{111,24,56,-61,-11,-116,-70,85}, 46);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{91,76,44,31,-13,-37,-96,-102,113,80,36,6,-31,-61,-20,-115,107,64,36,2,-30,-117}, 26));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-26,-49,-96,-119,-109}, 131), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-4,-110,-96,92,119,22,45,-45,-15,-127,-96,72,104}, 184);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-21,-106,113,68,50,44,81}, 196) + uid + com.pp.gossiphub.Guard.d(new byte[]{-23,-116,118,75,45}, 199), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{29,60,-52}, 90), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{17,13,25,-28,-37,-66,-49}, 51))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{58,-45,-30,-121,-69,70,112,19}, 104);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{39,-1,-47,-83,-126,104,12,63,5,-87,-55,-92,-123,96,87,48,66,-12,-45,-38,-84,-35,120,90,46,24,-6,-42,-91,-112,58}, 114));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{42,22,-18,-51}, 68).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-93,-100,112}, 214), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-40,-75,-102,126}, 150), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-115,112,82,45,1,6,-63,-45,-67,-106,127}, 197), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{94,52,15,-9,-36,-120,-110,112,66,58,17,-12,-17,-90,-118}, 60), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{23,-9,-57,-71,-116,107,114,33,4,-18,-52,-92}, 115), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{125,75,42,38,-18,-46,-92,-122,125,92,60}, 28), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{50,17,-27,-39,-71,-117}, 83), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-79,-109,127,94,42,10}, 211), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{8,-24,-58,-104,-108,96,69,48,13,-17}, 106), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{15,-31,-64,-92,-99,86,90,34,21,-32,-48}, 110), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-85,-107,99,68,48,6,-26,-2,-95,-85}, 200), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-73,-122,96,108,62,30,-9,-58,-96}, 183), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-111,98,75,18,0,-30,-55,-84,-122,116,67,54}, 209), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{26,60,-36}, 74), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{75,-41,-49,-78,-111,116,1}, 105))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-125,-92,75,108,18,59,-39,-29,-99,-83,88,99,23,54}, 209);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{85,83,56,28,-22,-54,-19,-104,100,10,58,9,-15,-61,-27,-128,102,84,40,3,26,-66,-33,-75,-107,126,80,54,16,-72}, 19));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-83,-120,126,64,62,2}, 204), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-56,-88,-122,105,67,33}, 170), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{35,1,17,-63,-49,-71,-102,105,86,54}, 65), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-3,-104,-71,86,109,25,34,-54,-10,-110,-68,95,117,11}, 188);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-102,-123,101,88,106,8,-21,-60,-87,-112,106,87,98,9,-31,-20,-98,-65,-103,126,84,121,26,-10,-40,-69,-111,119,29,53,25,-4,-49,-81,-128,110,78,105,10,-2,-122,-124,-128,110,75,47,78}, 206) : (com.pp.gossiphub.Guard.d(new byte[]{-128,-125,-100,113,72,50,15,-70,-5,-71,-103,120,80,48,73,-78}, 193) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-47,-67,-124,126,75,17,9,-23,-35,-93,-118,109,120,47,1}, 179), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{32,6,-12,-56,-93,-70,-95,112,83,63,31,-11}, 68), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{120,27,52,-39,-32,-102,-89,77,117,21,57,-57,-18,-119,-76,70,102,11,44,-61,-31}, 57);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{56,-5,-44,-71,-128,122,71,114,29,-1,-52,-91,-120,104,11,62,6,-88,-58,-88,-118,112,75,39,19,-96,-5,-37,-85,-107,120,95,121,80}, 121) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{-84,-118,-29,-81,116,76,75,55,80,-8,-34,-84,-112,123,82,118,25,-5,-44,-69,-97,48,70,61,77,-30,-60,-66,-55,105,75,42,10,-13,-58,-90,-49,32,92,81,51,8,-6,-39,-83,-40,118,82,56,29,-3,-110,-91,-97,47,91,35,14,-30,-60,-83,-58}, 133);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{75,-10,-47,-92,-110,-116,49}, 100) + uid + com.pp.gossiphub.Guard.d(new byte[]{14,34,48,11,-13,-40,-124,-98,124,78,62,21,-16,-21,-70,-106,63,90,60,1,-29}, 33), idTok), com.pp.gossiphub.Guard.d(new byte[]{61,-39,-1}, 109), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-26,-99,116,67,55,23,-84}, 201) + uid + com.pp.gossiphub.Guard.d(new byte[]{51,95,63,15,-15,-44,-77,-86,121,92,54,20,-4,-127,-92,-98,99,69}, 28), idTok), com.pp.gossiphub.Guard.d(new byte[]{-21,-113,-83}, 187), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-19,-108,115,122,76,46,83}, 194) + uid + com.pp.gossiphub.Guard.d(new byte[]{52,91,41,8,-56,-64,-80,-122,96,91,62,30,-95,-60,-66,-125,101}, 27), idTok), com.pp.gossiphub.Guard.d(new byte[]{47,-53,-23}, 127), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-18,-107,-116,123,79,47,84}, 193) + uid + com.pp.gossiphub.Guard.d(new byte[]{-119,-87,-123,112,86,30,12,16,-7,-44,-78,-43,112,74,55,25}, 166), idTok), com.pp.gossiphub.Guard.d(new byte[]{97,5,59}, 49), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{119,2,-27,-48,-90,-128,61}, 88) + uid + com.pp.gossiphub.Guard.d(new byte[]{88,-13,-40,-75,-102,126,31,58,28,-31,-61}, 119), idTok), com.pp.gossiphub.Guard.d(new byte[]{-125,-89,69}, 211), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-97,-92}, 208);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-64,-24,-104,-76,79,123,26}, 142);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{53,17,-1,-33,-80,-98,58,77,55,87,-11,-38,-70,-99,119,82,36,79,-6,-62,-20,-83,99,91,45,5,-25,-42,-95,-51,34,98,40,58,29,-10,-100,-78,-108,109,93,37,24,-16,-64,-13,-111,126,94,33,11,-18,-40,-94,-123,103,6}, 96);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-47,-77,-100,115,87}, 189), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-67,-124,107,69,63,25}, 206), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-15,-112,-83,87,113,6,34}, 149);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{112,54,3,-13,-46,-90,-102,102,72,112,31,-4,-62,-72,-114,105,93,33,8,-24,-123,-80,-111,107,70,39,58,12,-8,-40,-11}, 57);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-123,-77,68,124,27,49,-53,-19,-126,-90}, 211);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{10,29,-12,-61,-89,-99,103,75,113,6,-18,-37,-95,-104,43,70,38,11,-20,-61,-95,-54}, 89);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-58,-35,-127,-103,126}, 160), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{25,-8,-8,-86,-115,116,124,46,8,-29}, 105), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-26,-59,-90,-69,118,75,37}, 135), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{107,11,55,-35,-19,-113,-104,-71,88,120,4,51,-41}, 37);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-62,-35,-75,-114,125,72,108,24,-29,-50,-90,-57,111,75,100,2,-27,-64,-87,-79,-48}, 146);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-29,-98,121,76,58,20,-87}, 204) + uid + com.pp.gossiphub.Guard.d(new byte[]{-23,-116,118,75,45}, 199), tok), com.pp.gossiphub.Guard.d(new byte[]{40,-53,-7}, 111), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-26,-126,-78,90,97,17,48}, 168);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-23,-93,-111,115,76,48,10,-96,-22,-48,-68,-118,122,83,53,25,-11,-38,-80,-38}, 167);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-32,-66,104,107,74,45,94}, 194))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-84,-14,-92,-97,126,89,106,93,-78,-107,-11}, 142))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-123,-74,86,105,31,26,38,-51,-11,-119,-65,93}, 196);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{21,0,-9,-48,-85,-114,110,63,91,37,12,-14,-56,-68,-100,55,89,39,84,-9,-45,-91,-111,109,79,62,9,-85,-40,-68,-124,98,85,101,0,-26,-52,-88,-123,-101,48}, 70);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-61,-23,-97,-75,76,122,21}, 141);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{4,19,-25,-62,-74,-128,49,83,39,11,-18,-57,-21,-116,104,65,43,3,-31,-118}, 87));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{48,8,-16,-41}, 94).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{22,53,-42,-5,-122,-68,69,111,1,33,-39,-13,-115,-91,92,102,3}, 87);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-108,-105,112,93,36,30,-5,-114,-65,-119,104,69,59,12,-89,-44,-96,-119,108,84,36,4,95,-4,-60,-4,-70,126,84,49,25,-72}, 213);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-29,-125,-77,77,96,7,62,-62,-34,-16,-109,-71,95}, 167);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{49,12,-6,-60,-70,-114}, 80), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-78,-114,96,67,41,15}, 208), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{39,5,-19,-3,-77,-123,-98,109,82,50}, 69), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-21,-118,-85,72,115,11,48,-36,-32,-128,-82,-79,91,121}, 170);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{98,61,29,-32,-110,-80,-109,108,65,56,2,-1,-118,-96,-101,39,68,36,10,-19,-57,-91,-49,-101,119,78,61,25,-10,-36,-68,-41,116,76,116,50,-10,-36,-71,-127,32}, 54) : (com.pp.gossiphub.Guard.d(new byte[]{121,52,21,-6,-63,-67,-122,49,114,46,0,-29,-55,-81,-48,41}, 56) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{35,15,10,-16,-39,-125,-97,127,79,49,20,-13,-22,-67,-105}, 65), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-6,-101,-72,67,123,0,44,-42,-12,-122,-90,77,104,19,39,-59,-22,-125,-94,66}, 154);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-14,-80,-126,122,81,52,80,-6,-64,-81,-125,126,68,45,70,-89,-10,-87,-127,98,81,36,64,12,-9,-38,-78,-37,115,87,120,22,-15,-44,-67,-99,60}, 182) : com.pp.gossiphub.Guard.d(new byte[]{28,31,-8,-43,-84,-106,99,22,60,7,-77,-48,-66,-123,97,74,109,24,-28,-118,-88,-122,104,82,45,1,-15,-126,-91,-123,-119,119,94,57,85,-70,-6,-73,-103,98,84,55,7,-78,-16,-76,-126,103,67,108,31,-27,-119,-67,-119,100,76,42,7,-84}, 93);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,53,2,-17,-60,-96}, 212), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{110,11}, 33);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{14,26,42,-62,-7,-119,-88}, 64);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{112,42,2,-32,-51,-91,-1,-118,114,28,40,3,-9,-37,-9,-127,124,64,59,82,-41,-39,-67,-117,111,77,56,15,-89}, 37);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{115,122,29,34,-38,-6,-109,-75}, 32);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{115,55,12,-14,-47,-89,-99,103,75,113,0,-3,-63,-71,-119,104,94,32,7,-23,-122,-79,-106,106,69,38,5,13,-5,-39,-14}, 58);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-15,-121,-80,72,119,29,39,-63,-42,-14}, 167);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{2,21,-20,-37,-65,-123,127,83,105,30,-26,-45,-87,-112,35,78,46,3,20,-5,-39,-14}, 81);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{41,12,-46,-56,-87}, 79), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{25,63,-63,-78,-28,-19,-47,34,101,116,37}, 66), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-15,-100,-95,72,100,16,37,-58,-5,-125,-75,75}, 186);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{120,43,3,-28,-41,-90,-62,100,78,75,59,15,-68,-38,-6,-113,121,91,63,17,-76,-63,-73,-107,117,74,35,77,-25,-50,-77,-57}, 40);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-18,-51,-125,-105,114,73,7,27,-1,-42}, 158), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{43,10,-21,-8,-77,-116,96}, 74), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{101,5,61,-41,-21,-119,-94,67,102,6,62,-55,-47}, 43);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{7,26,-16,-43,-96,-105,49,67,38,9,-29,-116,-94,-124,41,78,46,20,-10,-48,-19}, 87);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{99,30,-7,-52,-70,-108,41}, 76) + uid + com.pp.gossiphub.Guard.d(new byte[]{84,-13,-53,-72,-104}, 122), tok), com.pp.gossiphub.Guard.d(new byte[]{26,57,-49}, 93), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{52,12,-12,-37}, 90).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{13,17,5,-8,-33,-70,-53}, 47))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{99,2,35,48,-53,-13,-120,-92,83,119,14,54,-38,-4,-112}, 34);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{86,85,54,27,-26,-36,-91,-48,108,70,40,15,-32,-118,-81,-119,110,74,32,0,-83,-126,-110,-119,-104,112,29,53,21,-70,-40,-65,-106,127,91,122}, 23));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-28,-106,-106,-67,88,99,25,59,-41,-10,-110,-78}, 130);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-40,-69,-125,127,67,49}, 185), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-73,-107,125,92,52,20}, 213), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-95,-125,111,127,77,59,28,-17,-44,-76}, 195), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{59,-38,-5,-104,-93,91,96,12,48,-48,-2,-127,-85,73}, 122);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-47,-52,-86,-111,33,65,92,61,18,-23,-43,-82,-39,113,68,118,23,-11,-35,-68,-108,116,0,42,4,-1,-54,-88,-123,109,67,104}, 133) : (com.pp.gossiphub.Guard.d(new byte[]{127,62,31,-12,-49,-73,-116,55,116,52,26,-3,-41,-75,-54,47}, 62) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{56,22,-19,-39,-78,-86,112,86,36,24,-13,-54,-111,-124,104}, 90), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{109,8,41,-58,-3,-119,-78,90,96,6,52,-56,-29,-6,-127,-79,83,120,17,60,-36}, 44);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-59,-64,-95,-114,117,113,74,125,21,-24,-102,-75,-105,116,93,48,16,-77,-58,-66,-48,110,64,34,24,-29,-49,-69,-56,99,67,51,13,-32,-57,-17}, 132);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{1,33,5,-24,-49,-89,-101,98,85,106}, 46) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{98,1,-7,-58,-90}, 76), tok), com.pp.gossiphub.Guard.d(new byte[]{-128,-93,81}, 199), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{55,13,-5,-38}, 89).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-115,-96,93,124,12,46,-44,-64,-8,-110,-87,85,126}, 198);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{107,61,19,-13,-48,-71,-45,113,94,52,10,-82,-61,-93,-97,42,79,39,18,-24,-63,-22,-61,65,73,37,60,21,-67,-33,-76,-98,124,24,56,4,-75,-41,-68,-100,101,81,44,26,-83,-19,-81,-121,96,70,105}, 57);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{48,110,56,27,-6,-35,-18}, 18))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-36,-7,-120,-87,85,108,26,53}, 142);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{-4,-72,-111,123,83,49,84,-25,-35,-15,-122,106,92,36,10,-14,-118,-86,-121,99,67,107}, 186));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{120,91,35,31,-29,-47}, 25), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{54,-39,-30,-123,-85,93,97,25,62,-47,-9}, 125);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-104,-125,99,90,104,21,-29,-63,-95,-122,111,1,35,48,26,-8,-100,-77,-101,106,24,53,19,-16,-38,-13,-106,120,67,46,12,-31,-55,-81,-60}, 204);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{2,-17,-43,-109,-113,111,95,33,4,-29,-42}, 111), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{37,28,-21,-55,-109,-113,111,95,33,4,-29,-42}, 80));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{21,-29,-63,-95,-122,111,68,36,0,26,-8,-54,-78,-103,124}, 103), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-18,-34,-66,-100,125,90,51,17}, 156), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-45,-93,-99,112,87,14,25,-21}, 151), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{58,7,-23}, 79), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-16,-60,-92,-70,-101,112,89,63,37,-5,-63}, 130), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{7,-20,-63,-42,-78}, 98), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{12,-8,-40,-66,-97,116,93,51,41,-16,-39,-78,-101,125}, 126), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{70,54,22,-12,-43,-94,-117,105,115,42,30}, 52), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{51,5,27,-5,-40,-79,-98,126,102,57,3}, 65), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{112,31,32,-57,-10,-102,-89,81,114,22,40,-49,-6,-99,-88,72,116,14,44,-34,-18,-123,-96}, 59);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{7,26,-8,-61,-17,-126,100,79,46,4,-6,-51,-25,-115,96,93,99,11,-14,-128,-34,-78,-113,121,90,62,0,-72,-42,-75,-127,125,69,51,5,-11,-53,-18,-126,98,11,62,1,-31,-44,-26,-127,97,85,43,2,-27,-79}, 83);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-68,-101,98,66,26,7,-20,-41,-81,-108}, 201), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{93,43,9,-23,-50,-89,-116,108}, 47), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-47,-4,-127,-88,87,121,6,54,-45,-11,-119,-80,92,104,8,46,-49,-28,-115,-93}, 154);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{59,-26,-60,-65,-53,97,76,49,71,-18,-60,-73,-61,112,68,33,60,22,-8,-40,-5,-109,109,75,119,27,-12,-52,-70,-97,100,93,111,10,-24,-38,-94,-119,108,8,43,15,-24,-51,-73,-62,41}, 111) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{96,59,27,-21,-43,-72,-97,106,17,121}, 64);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-35,-86,-79,100,72}, 114), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-11,-33,-66,-98,103,74,42,50,-21,-54,-89,-116,123}, 148));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-96,-116,-109}, 193).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-124,-67,75,114,12,59,-60,-29,-116,-91,-96,90,116,15,58,-40,-11,-99,-77}, 201);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-11,-67,-97,109,79,33,76,-84,-21,-91,-124,39,97,36,9,-26,-47,-26,-64,-108,123,68,47,91,-5,-53,-67,-41,114,92,39,18,-16,-35,-75,-117,32,13,3,5,-26,-48,-24,-105,99,87,105,19,-16,-50,-92,-86,-99,105,28,48,31,-32,-53,-9,-105,103,81,115,4,-16,-36,-90,-118,35}, 178);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-123,-96,77,90,97,16,53,-56,-9,-104,-84,84,126}, 194);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-25,-70,-104,99,15,37,8,-11,-117,-93,-102,40,65,41,23,-92,-124}, 179) + licGame + com.pp.gossiphub.Guard.d(new byte[]{20,126,81,-2,-64,-70,-51,43}, 51) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{-16,-40}, 215);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-48,-90,-128,112,68,38,1,-29,-13,-81,-117,112,91}, 180), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{50,14,-27,-35,-95,-105,98,111,46,26}, 87), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-22,-62,-72,-102,124,120,52,0,-32,-58,-89,-116,101,123,97,60,8}, 140), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{22,57,-62,-27,-100,-96,71,127,7,49,-41}, 93);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-27,-72,-122,125,13,32,2,-23,-52,-90,-108,99,5,47,6,-5,-127,-88,-66,-115,61,93,55,8,-4,-39,-77,-113,53,81,43,2,-8,-62,-86,-118,35}, 177);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{87,46,3,-24,-13,-89,-125,106,77,41,21,-32,-41}, 48));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{73,51,26,-32,-38,-94,-107,90,69,55}, 44), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-92,-125,108,69,96,55,25}, 195), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{68,56,47,23,-17,-39,-88,-91,120,76}, 33), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{79,63,27,-23,-45,-81,-118,106,124,38,0,-7,-20}, 43), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-36,-77,-116}, 183), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{8,-4,-36,-78,-109,120,81,55,45,-16,-60}, 122), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-52,-81,-97,99,95,45}, 173), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-70,-63,-96,-105,99,67,96}, 149) + uid + com.pp.gossiphub.Guard.d(new byte[]{90,-13,-46,-65,-108,79,67,39,14,-23,-59,-71,-116,123,8}, 117) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-81,-54,-52,-79,-109}, 129), tok), com.pp.gossiphub.Guard.d(new byte[]{-107,-79,87}, 197), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-95,-3,-87,-108,-117,110,31}, 131))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{0,52,-44,-22,-117,-96,83,109,11,32,-60}, 82);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{2,2,-21,-51,-91,-69,-34,105,83,123,27,-6,-52,-66,-128,116,64,54,82,-10,-47,-94,-117,45,67,37,74,-24,-53,-92,-119,112,74,55,76}, 68));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-50,-84,-98,110,69,32,59,-22,-58}, 170), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-33,-96,-116}, 170), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{15,-28,-55,-82,-118}, 106), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-92,-115,-98,119,81}, 193), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{79,57,31,-1,-36,-75,-110,114,106,53,7}, 61), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-14,-43,-96,-128,92,70,36,22,22,-3,-40,-81}, 135), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{24,-1,-50,-82,-74,107,72,51,11,-16}, 109), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{47,0,-8,-64,-38,-72,-118,114,89,60,11}, 66), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{17,-25,-59,-91,-70,-109,120,88}, 99), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{77,59,25,-7,-34,-73,-100,124,104,52,12}, 63), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{16,-28,-60,-38,-69,-112,121,95,5,28,-11,-42,-65,-103}, 98), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{14,-25,-56,-95,-117}, 107), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-65,-119,111,79,44,5,-30,-62,-102,-128,102,84,40,3,26}, 205), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-91,-109,113,81,54,31,-12,-44,-112,-113,121}, 215), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{92,48,10,-28,-62,-118,-122,118,86,52,21,-30,-53,-87,-77,106,94}, 58), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{54,10,-31,-39,-67,-117,126,115,42,30}, 83), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-110,-80,-110,121,92,54,4,-13,-58,-5}, 189) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{112,23,-17,-44,-76}, 94), tok), com.pp.gossiphub.Guard.d(new byte[]{4,50,-58,-14,-104}, 84), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{-12,-86,124,71,38,1,-78}, 214))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{111,25,63,-33,-4,-107,-88,80,116,29,63}, 61);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{55,-15,-58,-94,-120,104,11,62,6,-88,-54,-89,-105,111,3,41,4,-7,-65,-52,-72,-104,126,95,52,29,-13,-104}, 113));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{55,66,37,16,-26,-64,-3}, 24) + uid + com.pp.gossiphub.Guard.d(new byte[]{28,59,3,-32,-64}, 50), tok), com.pp.gossiphub.Guard.d(new byte[]{21,52,-60}, 82), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-58,-81,-128,105,115}, 163), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-51,-22}, 130);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{103,13,51,-39,-32,-106,-79}, 41);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{126,36,8,-22,-53,-93,-59,112,76,98,19,-27,-5,-37,-72,-111,59,81,60,1,-71,-106,-106,-100,118,81,58,80,-26,-64,-71,-119,121,68,44,28,-89,-59,-86,-118,109,71,34,20,22,-15,-45,-14}, 43);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-9,-33,-78,-127,121}, 149), com.pp.gossiphub.Guard.d(new byte[]{5,101,69,-90,-122,-25,-34,60,31,124,93}, 53));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{114,90,61,24,-4}, 28), com.pp.gossiphub.Guard.d(new byte[]{47,15,107,72,-84,-115,-24,-54,37,6,99}, 31));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-58,-68,-111,122,85,59}, 180), com.pp.gossiphub.Guard.d(new byte[]{-110,-16,-42,-53,41,10,109,73,-88,-119,-18}, 162));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-86,-107,116,111,77,103,83,-76,-36,-80,-118,114,69,33,27,-31,-41,-1,-105,96,65,42,0,-18,-53,-71,-127,116,8,38,11,-18,-115,-73,-47,-48,110,79,51,17,-1,-38,-84,-124,57,69,36,30,-3,-43,-31,-64,106,76,56,10,-24,-56,-69,-126,117,10,108,7,-25,-57,-95,-86,-110,105,21,116,30,-10,-37,-94,-101,112,90,39,1,-66,-45,-96,-128,107,69,44,69,-24,-40,-73}, 194), com.pp.gossiphub.Guard.d(new byte[]{-128,-93,81}, 199), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{64,44,1,-17,-58,-78}, 38));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{54,24,-13,-62,-72}, 84), com.pp.gossiphub.Guard.d(new byte[]{5,-21,-50,-87,-125}, 107), com.pp.gossiphub.Guard.d(new byte[]{-93,-97,108,69,40,24}, 209)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{-4,-38,-65,-123,101,77,31,9,-21,-45,-96}, 143), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{123,88}, 20), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{36,18,13,-15,-49}, 65), com.pp.gossiphub.Guard.d(new byte[]{-9,-77,-120,126,93,43,17,-29,-49,-11,-126,118,64,56,22,-26,-51,-84,-104,98,69,39,72,-31,-57,-84,-120,102,70,111}, 190));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{70,37,43,-1,-38,-95,-81,99,71,46}, 54), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-100,97,67}, 109), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{89,54,27,-16,-44}, 60), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-60,-71,-117}, 177), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-48,-74,-124,120,83,42,49,-28,-56}, 180), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-57,-84,-73,110,66}, 108), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{60,2,-28,-44,-96,-102,125,95,15,11,-17,-44,-65}, 88), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{76,37,43,22,-14,-40}, 33), method == null ? com.pp.gossiphub.Guard.d(new byte[]{24,-46,-39,-92,-98}, 122) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{46,11,-32,-24,-65,-111}, 90), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-4,-57,-90,-127,99,21,97,66,-4,-37,-25,-124,103,67,107,4,-15,-41,-83,-52,113,106,91,46,8,-75,-43,-73,-118,114,88,49,17,-31,-100,-78,-97,98,1,44,28,-30,-123,-91,-128,119,9,39,17,-6,-113,-86,-123,-122}, 148), com.pp.gossiphub.Guard.d(new byte[]{18,46,-45,-53}, 66), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{123,88}, 20), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{55,3,-30,-64,-68}, 82), com.pp.gossiphub.Guard.d(new byte[]{124,58,5,-13,-35,-71,-117,46,94,41,25,-4,-52,-70,-57,116,64,55,19,-19,-49,-77,-70,-48}, 53));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{12,-23}, 99), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-86,-100,127,67,57}, 207), com.pp.gossiphub.Guard.d(new byte[]{116,46,62,28,-15,-39,-5,-114,118,24,37,19,-12,-41,-69,-46,97,81,54,3,-24,-62,-65,-54,110,73,51,3,-14,-59,-70,-62,114,69,77,40,24,-18,-107,-6,-87,116,82,55,6,-15,-109,-90,-125,105,15,47,10,-19,-62,-92,-57}, 33));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
