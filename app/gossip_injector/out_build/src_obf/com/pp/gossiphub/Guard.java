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
    private static final byte XOR_MASK = (byte) 116;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-70,-88,-30,86,-35,-4,43,9,-65,-27,-28,25,84,48,-83,-19,-33,66,-95,-124,-78,-73,99,76,79,-96,-32,109,-128,66,80,101};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{71,16,-45,36,109,120,-18,59,58,54,105,-17,-38,27,88,44,108,-42,-94,31,82,-84,120,-45,74,64,73,0,115,19,99,-105};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{1,18,18,-12,-1,125,-9,11,39,100,102,-87,39,105,-68,65,-128,-14,83,86,-67,0,37,-121,-102,-34,97,52,-86,-64,20,-80};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{23,20,-17,-89,-32,-25,-80,-62,-61,-64,-55,-88,-72,-89,-93,-65,-54,-118,-106,-108,105,105};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-13,-29,-76,-4,42,-39,-54,35,-30,100,115,2,60,-101,-90,80,-43,-70,35,35,7,75,44,-68};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-101,-81,71,8,118,86,-76}, 200)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-126,-116,101,82,80,55,25,-47,-38,-76,-112,126,82,37,1,-70,-53,-65,-99}, 195));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{46,30,-23,-42,-83,-123,117,80,39,93,-13,-61,-93,-116}, 92));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-89,-102,121,92,101,26,-5,-57,-65,-97,77,75,48,22}, 207));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{9,-12,-21,-50,-82,-46,107,72,54,0,-18,-2,-70,-121,103}, 97));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{109,16,55,-46,-2,-112,-115,-79,69,101}, 37));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-45,-18,-115,-88,68,105,5,38,-36,-22,-120}, 155));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{9,101,65,-69,-124,-3,-62,63,1}, 56), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{-96,-122,44,83,47,61,8,-77,-35,-75,-98,107,87,62,18,-69,-52,-93,-99,98,85,43,64,-43,-36,-92,-103,108,76,5,20,-20,-64,-92,-121}, 196),
                com.pp.gossiphub.Guard.d(new byte[]{72,46,68,-5,-57,-91,-112,43,69,45,6,-13,-49,-42,-70,-45,100,75,53,10,-3,-45,-8,-83,100,92,33,20,-12,-25,-85,-127,124,78,56,26}, 44),
                com.pp.gossiphub.Guard.d(new byte[]{5,-22,-55,-19,-111,96,85,77,55,22,-78,-56,-81,-101,107,67,36,20,-32,-42,-4,-68,67}, 102),
                com.pp.gossiphub.Guard.d(new byte[]{57,0,-96,-54,-91,-97,98,92,42,73,-22,-42,-76,-116,113,68,36,113,18,-18,-52,-65,-44,122,87,37,19,-69,-7,-78,-101,127}, 80),
                com.pp.gossiphub.Guard.d(new byte[]{70,43,14,-84,-46,-73,-74,-104,105,18,40,27,-9,-36,-65,-103,122,95,125,33,-16,-34,-85,-90,98,67,32}, 37),
                com.pp.gossiphub.Guard.d(new byte[]{94,38,24,-87,-59,-92,-118,122,75,36,78,15,-9,-45,-71,-43,74,80,54,18}, 42)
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
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{97,38,18,-15,-44,-94,-65,103,73,118}, 53))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{-110,-105,101,64,39,19,-48,-10,-38,-25}, 198).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{49,77,46,20,-7,-106,-85,-110,122,83,123,30,-13,-63,-93}, 30)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-56,-65,-123,111,75}, 174))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-82,-99,106,11,47,23,-82,-50,-82,-113,-113}, 201))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{101,76,52,9,-4,-36}, 29))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{67,61,29,-29,-40,-81,-115}, 47))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-42,-74,-119,96,64,61,8,-24}, 179))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-59,-95,-123,117,80,38,16,-10,-45,-95,-85,-101}, 169))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{82,52,30,-24,-37,-73,-100,127,89,58,31}, 62))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{33,5,-23,-38,-96,-122,98}, 77))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{49,-41,-28,-20,-40}, 100));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{7,-10,-41,-90,-106,114,15,73,112,25,-3,-49}, 102));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{9,47,-36,-108,-32}, 92)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-119,96,76,35,77,-24,-46,-81,-79}, 169));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{25,33,-55,-118,-12,-48,50}, 74));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{77,99,16,88,-84}, 24)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-45,-41,-1,-16,-50,46,12}, 128));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{43,-60,-25,-65}, 102).getBytes(com.pp.gossiphub.Guard.d(new byte[]{27,57,-54,-122,-14}, 78)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{1,5,-26,-59,-106,-84,66,16,116,86}, 73));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{-125,-121,104,75,20,46,-60,-106,-10,-44}, 203)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{29,62,-55,-106,-101,-75,85,26,4,56,-47,-30,-27,-65,111,73,40,2,-28,-50}, 92));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{33,58,-51}, 96)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{-1,-99,-82,42,30}, 170));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{56,67,-24,-54,-66}, 78))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{26,58,-53,-127,-13}, 79));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{46,3,-27,-52,-96,-113,41,76,54,11,-19}, 77));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{44,-52,-15,-5,-51}, 121)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-53,-67,-114,106,65,27,10,-26}, 169), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{52,14,20,-16,-46,-85,-107}, 65);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{119,22,41,-52,-13,-16,-99}, 39) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-19,-125,-80,56,12}, 184)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{51,-42,-19,-15}, 127));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-19,-41,52,125}, 200), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{35,-58,-3,-31,-37,58,25,120,87,-74,-107,-12,-45,50,17,112,111,78,-83,-116}, 111);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-26,-100,-78,63,3,101,89}, 181));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-11,-128,-91,79,125,23,82,3}, 166).getBytes(com.pp.gossiphub.Guard.d(new byte[]{74,106,27,81,-93}, 31)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-52,-20,-111,-37,45}, 153)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{97,4,59,-10}, 45) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-11,-79,-102,121,106,16,54,-92,-128,-30}, 189));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{53,-15,-38,-71,-86,80,118,100,64,-94}, 125)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{36,-60,-23,-29,-43}, 113)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-107,-1,-36,117}, 176), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-12,-45,-99,-115,104,111,97,49,21,-8}, 132), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,118,107,54,31,-16,-39,-93}, 215), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-109,80,91,36,8}, 178), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-25,-58}, 156) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-101,72,87,57,24,-4,-59,-114,-126,106,93,40,24}, 186), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-40,-69,-108,73,82,53,30,-9,-18,-68,-122,109,72,34,24,-17,-38,-105,-115,117,74,42}, 185), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-46,-113,-100,107,76,32}, 115), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{102,65}, 29) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-85,127,90,33,47,-29,-57,-82}, 182), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-7,-44,-75,-86,113,94,51,24,-4}, 152), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-46,-113,-102,103,73}, 115), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{9,-28,-59,-102,-125,98,79,36,63,19,-9,-34,-71,-107,105,92,43,40,-4,-58,-69,-99}, 104), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{94,61,30,-61,-38,-74,-107,119,64,9,7,-15,-64,-73,-123}, 63), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-23,-60,-91,-70,119,70,35,13}, 136), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-16,-17,-31,-79,-108,107,101,53,17,-12}, 128), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{7,-26,-57,-100,-121,108,65,86,50}, 102), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-23,-46,-66}, 32), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{44,15,-24,-11,-82,-119,106,67,26,8,-22,-63,-92,-114,-116,123,78,3,17,-23,-42,-74}, 77), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-65,-92,123,85,52,24,-31,-22,-90,-106,97,84,36}, 158), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{63,30,-1,-28,-87,-100,121,91}, 94), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{4,36,-55,-125,-11}, 81));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-63,-25,-108,-36,40}, 148));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{73,36,5,-38,-63,-82,-125,104,76}, 40))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,37,6,-22}, 212))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{15,-18,-49,-108,-124,104,69,34}, 110))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,98,127,86,58,34,-24,-44,-79,-100,118}, 195))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{94,61,30,-61,-55,-65,-97,106,82,37,29,-53,-57,-67,-102,117,65}, 63))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-113,84,94,38,3,-30,-56,-102,-127,123,82}, 174))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-23,-60,-91,-70,99,66,47,4,-33,-13,-41,-66,-103,117,73,60,11,-56,-36,-90,-101,125}, 136))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{26,-7,-38,-121,-106,122,89,59,4,-51,-61,-75,-100,107,89}, 123))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-2,-35,-66,-93,104,95,56,20}, 159))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-46,-76,-97,126,84,42,29,-56,-35,-80,-115}, 190))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-56,-72,-114,114,92,48,29,-13,-23,-76,-128}, 190))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-17,-50,-126,-112,115,74,6,20,-2,-43}, 159), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{64,35,60,33,-6,-35,-74,-97,70,84,62,21,-16,-38,-96,-105,98,111,37,29,-30,-62}, 33), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{32,3,11,-9,-53,-71}, 65), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{115,77,36,26,-32,-44,-93,-80,111,89}, 22), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{27,-6,-10,-92,-113,118,122,40,10,-31}, 107), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{80,51,12,-47,-54,-83,-122,111,118,36,14,-27,-64,-86,-112,103,82,31,53,13,-14,-46}, 49), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{84,55,7,-5,-57,-75}, 53), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{64,60,19,-21,-45,-91,-84,-95,124,72}, 37), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{57,87,53,29,-4,-44,-76,-80,106,72,58,2,-23,-52,-69,-56}, 22) + devId + com.pp.gossiphub.Guard.d(new byte[]{17,52,14,-13,-43}, 63), tok), com.pp.gossiphub.Guard.d(new byte[]{106,9,63}, 45), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-85,123,70,37,0,-83}, 213))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{71,37,13,-20,-60,-92}, 37), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-71,-113,104,91,40,8}, 203), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-106,-119,105,108,30,57,25,-19,-45,-70,-99,55,95,38,84,-29,-41,-93,-99,110,64,40,2,-1,-58,-80,-56,101,71,43,10,-26,-58,-31,-126,-122,62,124,56,22,-13,-41,-10}, 194) : (com.pp.gossiphub.Guard.d(new byte[]{57,-7,-51,-77,-102,125,23,20,20,-6,-35,-73,-107,42,15}, 125) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{31,47,-39,-17,-125}, 79).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{-103,-89,84,114}, 201));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{22,64,-60,-1,-98,-71,37,106,35,17,-20,-52,-90,-52,79,105,91,47,14,-14,-34,-68}, 78), com.pp.gossiphub.Guard.d(new byte[]{-59,-11,-121,-79,89}, 149));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{19,18,-13,-54,-66,-103}, 82), com.pp.gossiphub.Guard.d(new byte[]{-42,-90,-123,120,90,49,16,-28,-58,-95,-125,35,65,57,6,-26}, 183));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-42,-47,-92,-110,-46,95,90,57,21,-18}, 131), com.pp.gossiphub.Guard.d(new byte[]{45,-52,-9,-110,-87,53,116,58,28,-15,-35,-90,-34,33,1,126}, 125));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{108,33,3,-8,-50,-92,-99,37,115,63,21,-31}, 47), com.pp.gossiphub.Guard.d(new byte[]{-32,-48,-49,-78,-108,127,90,46,16,-9,-39,-7,-97,103,92,60,74,-80,-52,-90,-116,126,88,47,29,-75,-14,-110,-93,41,27}, 129));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{5,59,-56,-128,-12}, 80)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{53,79,-45,-61,-66,-99,120,5,124}, 78) + code + com.pp.gossiphub.Guard.d(new byte[]{83,-68,-40,-82,-119,117,75,122,77,-76,-3,-128,-89,66,17}, 127) + code + com.pp.gossiphub.Guard.d(new byte[]{54,78}, 20);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{22,54,-57,-115,-121}, 67)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-78,-16,-90,-103,120,91,104}, 144))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{-34,-26,-68,106,85,52,47,92,-89}, 165) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-36,-92,-100,99}, 178).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{83,61}, 58))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-125}, 200), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{-10,-61,-95,-100,46}, 151) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{105,15,60,-76,-128}, 60));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{16,-26,-63,-67,-125}, 117))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{77,53,20,-22,-42}, 40));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{60,21,-4,-35,-84,-117,110}, 81), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{49,-34,-13,-104,-68,80,107,21,37,-40,-2,-102}, 116))) return com.pp.gossiphub.Guard.d(new byte[]{51,-8,-43,-70,-98,49,81,35,28,-24,-51,-81,-109,41,77,63,15,-10,-48,-80,-52,33,115,72,55,9,-1,-45,-6,-115,119,23,5,28,-13,-35,-14,-72,126,1}, 118);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-117,-96,77,98,6,54,-58,-24,-110,-70,66,108,23,47,-60}, 206)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{31,59,-62,-14,-98,-72,84,112,2,34,-53,-30,-124,-74,75,117,3,33,-63,-19,-106,-88,65,83,109}, 86)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-67,68,112,28,38,-54,-14,-100,-86,89,122,31,40,-44,-31}, 212))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{117,53,12,-8,-44,-66,-110,53,81,62,19,-8,-36,-17,-127,127,12,59,11,-6,-37,-80,-119,119,64,109}, 60);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{64,115,20,63,-52,-30,-112,-93,92,121,2,62,-49}, 23))) return com.pp.gossiphub.Guard.d(new byte[]{120,38,21,-10,-45,-84,-112,101,0,82,43,14,-24,-101,-72,-100,56,86,34,85,-8,-42,-77,-126,100,15,120,77,-17,-61,-85,-101,105,68,50,0,-10,-48,-20}, 40);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{36,-62,-3,-117,-91,65,99,25,32,-55,-30,-117,-83}, 109))) return com.pp.gossiphub.Guard.d(new byte[]{-24,-69,-109,116,71,54,82,-12,-34,-69,-117,127,12,42,74,-1,-55,-85,-113,97,4,38,15,-32,-55,-45,-2,-100,120,95,40,28,-21,-60,-8}, 184);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-97,-91,70,119,10,39,-53,-3,-100,-93,85,116,122,19,45,-56,-24}, 203))) return com.pp.gossiphub.Guard.d(new byte[]{76,88,57,85,-7,-46,-68,-120,48,78,58,25,-23,-58,-70,-99,123,9,102,50,-27,-54,-74,-63,97,63,83,52,18,-18,-50,-68,-40,118,88,49,84,-25,-64,-88,-48,110,73,44,5,-27,-124}, 24);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{101,81,33,31,-8,-61,-68,-121,98,66,107,14,-20,-58,-82,-125,97}, 21))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{9,7,-1,-55,-87,-117,122,77,103,52,-47,-32,-127,-62,113,69,77,51,20,-17,-56,-77,-106,118,23,50,16,-6,-38,-73,-107,62,15,30,24,-18,-57,-93,-102,96,7,22,53,-92,-17,-118,-79,32,77,106,25,62,-69,-56,-84,-108,114,69,117,29,-3,-110,-105,-103,125,75,47,13,-8,-49,-23,-85,104,72,54,11,-17,-57,-17}, 79);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{107,11,61,-34,-18,-119,-88,92,98,2}, 47);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-97,-102,109,7,39,6,-25,-52,-73,-113,116,63,82,50,27,-14,-44,-7,-34,55,68,48,16,-10,-41,-68,-34}, 202);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-29,-52,-91,-123,126,76,38,6,-24,-58,-95,-68,111,78,36,58}, 142), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-19,-62,-92,-99,109,73,39,11,-25,-58,-99,-116,101,108,77,60,27,-2}, 109), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{63,-19,-52,-5,-109,106,24,52,3,-25,-58,-74,-100,101,92,54,78,-8,-62,-81,-113,123,8,42,7,-20,-54,-73,-121,111,65,81,61,24,-78,-101,-118,-107,125,86,37,16,-76,-57,-96,-120,48,78,41,12,-27,-59,-22,-102,96,72,52,17,-24,-38,-20}, 126);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{30,51,-40,-2,-101}, 83), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-41,-69,-115,125,68,34,42,-30,-42,-96,-126,121,64,32,50,-17,-60,-82,-116}, 187), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-33,-72,-98,80,92,40,29,-2,-61,-69,-115,99,121,51,1,-15,-47,-88,-113,-111,65,94,51,31,-1}, 178), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{68,63,52,-20,-58,-70,-124,99,122,49,19,-26,-64,-76,-70}, 45), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-126,118,68,51,43,33,-1,-55,-78,-106,125,103,62,18}, 196), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{95,51,5,-11,-36,-70,-78,122,78,56,26,-31,-56,-88,-70,106,66,47,4}, 51), com.pp.gossiphub.Guard.d(new byte[]{-128,-1,-64}, 178)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{15,-7,-41,-65,-104,107,82,9,27,-5,-57,-73,-126}, 125), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{32,12,-11,-49,-84,-80,-97,121,99,46,8,-11}, 68), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-42,-14,-123,-95,-85,91}, 131), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{109,68,-55,-33,-96,-124,99,6}, 77) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{95,55,25,-11,-38,-80,-112}, 58), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{32,5,-27,-11,-65,-115,117,85,44,11,-19,-3,-94,-113,-101,123}, 77), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-6,-58,-67,-107}, 116), com.pp.gossiphub.Guard.d(new byte[]{104,47,0,-23}, 47));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-14,-106,-95,69,119,7}, 167), title + com.pp.gossiphub.Guard.d(new byte[]{14,63,9,-6,-33,-96,-102,98,85,101,38,-10,-53,-83,-124,-33}, 46) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{77,40,54,-20,-59}, 43), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-6,-109,114,95,52,3,-95,-60,-66,-125,101}, 213), tok), com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-21}, 129), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-4,-109,97,64,16,27,-3,-56,-86,-98,108,6,45,21,-22,-54}, 211), tok), com.pp.gossiphub.Guard.d(new byte[]{110,13,51}, 41), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{94,59}, 49), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{66,37,14,-25,-46}, 37), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-67,-31,-75,-120,111,74,123}, 159))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{120,72,39,41,-32,-60,-73,-109,101,85}, 25), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{-9,-59,-92,-84,103,65,52,14,-6,-56}, 150))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{8,-17,-64,-87,-104}, 111));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{39,6,-54,-40,-69,-126,78,92,38,13}, 87), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-45,-67,-89,99,89,62,17,-3}, 62), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{71,38,7,-36,-48,-92,-122,-115,123,78,52,36,-18,-42,-77,-110,120}, 38), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,97,91,56,23,-1,-17,-86,-106,125}, 153), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{127,90,8,2,-6,-33}, 25), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{37,0,-34,-53,-38,-89}, 67), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{3,-15,-61,-81,-108,-96,106,68,44,30}, 100), com.pp.gossiphub.Guard.d(new byte[]{3,-11,-55,-68,-120,127,67,21,29,-25,-52,-93,-117}, 113));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-20,-40,-70,-119,127,74,48,40,-30,-38,-65,-106,124}, 158), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{-14,-121,110,83,116}, 205) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{123,5,58,-36}, 43), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-68,-112,76,70,62,27,-22,-64}, 213), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-54,-78,-112,103,81,32,26,-50,-60,-96,-123,104,66}, 184), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{-3,-49,-90,-100,102,86,33,46,-7,-63}, 152), com.pp.gossiphub.Guard.d(new byte[]{66,-90,-97,-2}, 113))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-93,-126,99,64,87,57,35,-17,-43,-78,-99,121}, 194), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{77,40,9,-42,-38,-94,-128,119,65,48,10,-34,-44,-48,-75,-104,114}, 44), newRef)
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
        return com.pp.gossiphub.Guard.d(new byte[]{83,-82,-81}, 97);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{7,-20,-63,-42,-78}, 98), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{44,17,-13}, 89), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{119,91,34,0,-29,-49,-76,-77,101,75,36,13}, 19), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-11,-39,-96,-102,119,109,53,21,-7,-57,-82,-119,84,67,45}, 151), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{19,-3,-36,-96,-103,82,94,46,25,-20,-36}, 114), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{34,5,-18,-57,-98,-116,-106,125,88,50,8,-1,-54}, 69));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{53,16,-3,-54,-111,-124,104}, 82), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{45,0,-3}, 70), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{32,28,-13,-53,-77,-123,-116,65,92,40}, 69), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{31,-17,-53,-71,-125,127,90,58,44,-10,-48,-87,-100}, 123), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{61,24,-18,-48,-82,-110}, 92), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-19,-122,97,114,91,46,82,-15,-55,-74,-106}, 194), tok), com.pp.gossiphub.Guard.d(new byte[]{-119,-88,88}, 206), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-119,-92,-108,115,125,52,16,27,-1,-55,-71,-43,112,74,55,25}, 166), tok), com.pp.gossiphub.Guard.d(new byte[]{-117,-82,94}, 204), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-118,-104,-114,113,80,51,64}, 168))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-53,-83,-123,110,72,26,16,-26,-50,-92,-121,-115,127,80}, 170), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-50,-7,-104,-91,95,121,30,58}, 157);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{13,13,-10,-60,-89,-83,-105,105,69,123,10,-21,-41,-93,-109,118,64,58,29,-1,-112,-69,-100,100,75,44,15,-5,-51,-93,-56}, 68);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-122,-82,91,97,24,52,-52,-24,-127,-85}, 208);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{51,26,-3,-56,-82,-110,110,64,120,1,-9,-64,-72,-121,50,93,63,12,-27,-56,-88,-59}, 96);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{9,-20,-14,-83,-98,126,65}, 111), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-26,-3,-31,-74,-103,98}, 128), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{32,7,-37,-57,-96}, 70), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-124,-96,66,123,6,48,-45}, 199);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{15,1,-11,-61,-89,-123,112,71,97,3,16,-16,-37,-75,-100,111,75,57,3,-1,-38,-70,-45,127,88,35,28,-25,-61,-85,-59}, 73);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{59,14,-31,-53,-79,-109}, 72).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{23,54,21,-10,-37,-90,-100,101,67,117,29,-28,-53,-91,-65,121,23,44,3,-4,-103}, 56) : com.pp.gossiphub.Guard.d(new byte[]{-118,-91,-128,97,78,53,49,10,-18,-122,-88,-109,126,86,30,24,-62,-35,-89,-102,65,81,60,29,-6,-61,-71,-114,54,67,34,31,-72}, 165);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-35,-70,-105,124,88}, 184), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{57,9,-12,-43,-78,-117,113,70}, 73), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-60,-80,-128,102,64,63,35,-22,-51,-72,-98,110,126,38,3,-30,-56}, 182), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-99,-93,88,126}, 205), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-55,-90,-123,111,107,37}, 135), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-25,-10,-82,-117,-102,112}, 100), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{75,61,17,-28,-48,-89,-101,70,94,59,10,-32}, 57), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{65,59,18,-24,-46,-38,-83,-76,114}, 36), com.pp.gossiphub.Guard.d(new byte[]{-73,-107,-14,-47}, 132))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{22,35,-63,-4,-116,-73,67,98}, 87);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{12,25,-1,-62,-84,-122,115,79,38,5,-9,-53,-82,-114,-33,120,92,53,23,-1,-35,-10}, 77));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-32,-55,-94,-117,109}, 133), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{91,123,11,53,-40,-1,-122,-70,86,120,27,49,-41}, 31);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{11,54,17,-28,-46,-52,-15}, 36) + uid + com.pp.gossiphub.Guard.d(new byte[]{-98,-91,-99,98,66}, 176), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{41,-56,-8}, 110), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{21,9,29,-32,-57,-94,-45}, 55))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-19,-118,-71,94,100,31,43,-54}, 191);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{70,92,48,18,-29,-53,-19,-104,100,10,40,11,-28,-61,-74,-105,35,87,50,5,13,-66,-39,-67,-113,123,91,57,4,-13,-101}, 19));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-71,-125,121,88}, 215).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{52,9,27}, 65), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-97,112,89,35}, 211), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{71,43,18,-16,-13,-33,-92,-93,117,91,52,29}, 35), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-58,-84,-105,111,68,96,58,24,-22,-46,-71,-100,71,94,50}, 164), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-118,120,68,47,14,-43,-60,-89,-125,99,73}, 208), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{48,0,-1,-15,-69,-119,121,89,32,7,-23}, 81), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{36,7,-9,-53,-73,-123}, 69), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-9,-43,-67,-100,116,84}, 149), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{68,36,10,-36,-48,-92,-127,-116,113,83}, 38), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{118,90,57,27,-28,-19,-93,-107,124,75,57}, 23), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-47,-93,-107,110,90,40,8,-44,-53,-67}, 178), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{0,-22,-39,-67,-73,107,73,34,13,-19}, 108), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{87,46,3,-24,-13,-89,-125,106,77,41,21,-32,-41}, 48), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-9,-109,-79}, 167), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-114,-108,-126,125,92,55,68}, 172))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-26,-121,-74,83,111,24,60,-60,-8,-114,-75,76,122,21}, 180);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{-51,-53,-96,-124,98,66,101,16,-20,-126,-78,-127,-119,123,29,56,30,-20,-48,-69,-110,54,87,61,29,-10,-40,-66,-120,32}, 139));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{46,13,-7,-59,-67,-113}, 79), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{34,62,16,-13,-39,-65}, 64), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-25,-59,-83,-67,115,69,94,45,18,-14}, 133), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{117,16,49,-34,-27,-127,-70,82,110,10,36,-57,-19,-125}, 52);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{122,37,5,-8,-118,-88,-117,100,73,48,10,-9,-126,-87,-127,-116,62,95,57,30,-12,-103,-70,-106,120,91,49,23,-67,-43,-71,-100,111,79,32,14,-18,-119,-86,-98,38,100,32,14,-21,-49,-18}, 46) : (com.pp.gossiphub.Guard.d(new byte[]{-25,-90,-121,108,87,47,20,95,-36,-36,-78,-107,127,93,98,87}, 166) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-11,-39,-96,-102,119,109,53,21,-7,-57,-82,-119,84,67,45}, 151), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-35,-67,-127,127,86,49,44,-1,-34,-76,-118,98}, 185), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-62,-31,-126,-81,-86,80,105,3,63,-33,-17,-111,-76,83,106,24,60,-47,-6,-107,-85}, 131);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{112,51,12,-31,-40,-94,-97,42,69,39,4,-19,-64,-96,-61,118,78,96,62,16,-14,-56,-77,-97,107,24,51,19,-29,-35,-80,-105,49,24}, 49) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{98,68,-87,-27,-78,-118,113,77,110,6,-28,-42,-42,-67,-104,60,87,53,30,-15,-39,-10,-100,103,19,60,30,-28,-113,-81,-127,96,68,61,12,-20,-119,-26,-90,107,77,54,0,-29,-21,-98,-68,-104,118,83,55,88,-29,-39,-11,-127,125,80,56,30,-21,-128}, 75);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{127,26,-3,-56,-66,-104,37}, 80) + uid + com.pp.gossiphub.Guard.d(new byte[]{49,95,51,14,-12,-35,-121,-109,115,67,61,16,-9,-18,-71,-117,32,71,63,4,-28}, 30), idTok), com.pp.gossiphub.Guard.d(new byte[]{-3,-103,-65}, 173), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{125,4,-29,-54,-68,-98,35}, 82) + uid + com.pp.gossiphub.Guard.d(new byte[]{122,16,-10,-60,-72,-109,106,113,32,3,-17,-49,-91,-58,109,85,42,10}, 85), idTok), com.pp.gossiphub.Guard.d(new byte[]{-51,-23,-113}, 157), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{97,24,-1,-50,-72,-102,39}, 78) + uid + com.pp.gossiphub.Guard.d(new byte[]{-4,-109,97,64,16,24,-24,-34,-72,-125,102,70,105,12,-10,-53,-83}, 211), idTok), com.pp.gossiphub.Guard.d(new byte[]{-3,-103,-65}, 173), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{73,-16,-41,-90,-112,114,15}, 102) + uid + com.pp.gossiphub.Guard.d(new byte[]{-109,-73,-101,106,76,8,26,-6,-45,-70,-100,63,90,60,1,-29}, 188), idTok), com.pp.gossiphub.Guard.d(new byte[]{-104,-78,82}, 200), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{86,-19,-60,-77,-121,103,28}, 121) + uid + com.pp.gossiphub.Guard.d(new byte[]{109,4,-19,-2,-41,-79,-46,113,73,54,22}, 66), idTok), com.pp.gossiphub.Guard.d(new byte[]{-38,-4,-100}, 138), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{52,-47}, 123);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-35,-9,-123,-81,74,124,31}, 147);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{107,51,29,-7,-42,-68,-40,99,89,117,23,-4,-36,-65,-107,108,90,109,24,-28,-118,-113,-127,117,67,39,5,-16,-57,-17,-64,-68,118,88,63,16,-70,-48,-74,-125,115,71,58,22,-26,-111,-77,-128,96,67,41,8,-2,-64,-89,-119,40}, 62);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-87,-117,100,75,47}, 197), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-67,-124,107,69,63,25}, 206), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-99,-88,79,116,12,40,-63,-21}, 206);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{55,-13,-56,-66,-99,107,81,35,15,-75,-60,-95,-99,101,85,44,26,-28,-61,-91,-54,125,90,46,1,-30,-63,-79,-121,101,14}, 126);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{2,50,-57,-3,-124,-80,72,108,5,39}, 84);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{29,8,-17,-34,-72,-128,124,94,102,19,-27,-42,-82,-107,32,115,81,62,23,-2,-34,-9}, 78);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{86,45,49,-23,-50}, 48), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{1,-32,-16,-94,-123,124,116,38,0,-21}, 113), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{119,86,55,44,-25,-40,-76}, 22), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{5,37,-35,-9,-117,-87,66,99,6,38,-34,-23,-15}, 75);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-43,-56,-90,-125,114,69,31,45,20,-5,-43,-6,-112,118,23,55,18,-11,-38,-68,-33}, 133);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-123,-68,-101,98,84,54,75}, 170) + uid + com.pp.gossiphub.Guard.d(new byte[]{-24,-113,119,76,44}, 198), tok), com.pp.gossiphub.Guard.d(new byte[]{-114,-83,83}, 201), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{28,52,-60,-16,-117,-65,94}, 82);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{62,-22,-38,-70,-125,121,65,105,29,-23,-57,-77,-123,106,78,32,2,19,-5,-109}, 112);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{116,42,-4,-57,-90,-127,50}, 86))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-83,-15,-91,-104,127,90,107,82,-77,-106,-12}, 143))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-9,-128,-96,91,109,20,40,-33,-25,-97,-87,79}, 182);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{49,-28,-45,-52,-73,-110,114,27,63,1,-24,-34,-92,-112,112,19,61,3,-80,-53,-81,-103,109,73,43,26,-19,-121,-76,-112,104,70,49,65,-28,-6,-48,-76,-103,127,20}, 98);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{98,14,62,-42,-19,-107,-76}, 44);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{-106,-127,113,84,36,18,95,-3,-43,-71,-104,113,25,62,22,-1,-39,-79,-105,60}, 197));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{127,69,35,2}, 17).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-3,-110,-87,85,110,6,54,-40,-30,-118,-78,92,103,31,52}, 128);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-14,-79,-110,127,90,32,25,-84,-39,-81,-118,103,85,34,69,-10,-58,-81,-114,118,122,90,125,30,-30,-102,-104,-100,122,95,59,90}, 179);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-76,70,102,13,40,-45,-23,-117,-89,70,98,2}, 210);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-76,-74,-120,120}, 130), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-91,-121,107,74,38,6}, 199), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-61,-95,-79,-95,111,89,58,9,-10,-42}, 161), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-4,-97,-72,85,108,22,35,-55,-9,-107,-67,92,116,20}, 189);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{79,82,48,11,-73,-41,-74,-105,124,71,63,4,-81,-57,-66,-52,105,75,39,6,-30,-62,-22,-128,106,81,32,2,19,-5,-39,-4,-103,99,25,25,19,-5,-36,-70,-35}, 27) : (com.pp.gossiphub.Guard.d(new byte[]{28,31,-8,-43,-84,-106,99,22,23,21,-3,-36,-76,-108,53,14}, 93) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-79,-99,100,94,43,49,-23,-55,-67,-125,106,77,24,15,-31}, 211), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-19,-120,-87,70,125,9,50,-38,-32,-122,-76,72,99,122,1,49,-45,-8,-111,-68,92}, 172);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-100,-110,96,92,55,22,-78,-60,-66,-115,97,88,34,15,-92,-119,-104,-117,99,68,55,6,-94,-46,-87,-72,-112,61,85,53,90,-8,-33,-74,-97,123,26}, 216) : com.pp.gossiphub.Guard.d(new byte[]{122,57,26,-9,-62,-72,-127,52,90,33,81,-14,-64,-69,-125,104,11,62,6,-88,-58,-88,-118,112,75,39,19,-96,-5,-37,-85,-107,120,95,119,88,-44,-39,-69,-128,114,81,37,80,-50,-54,-96,-123,101,10,61,7,-89,-45,-85,-122,106,76,37,78}, 59);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{58,25,-6,-25,-78,-101,116,93,63}, 91), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{125,26}, 50);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-100,-76,68,112,11,63,-34}, 210);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-38,-64,-84,-114,103,79,105,28,-24,-122,-74,-99,109,65,97,23,22,-22,-43,-4,-67,115,75,61,21,-9,-58,-79,-35}, 143);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{0,55,-46,-17,-119,-81,68,96}, 83);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{2,4,-3,-51,-96,-108,108,80,58,66,-15,-46,-48,-86,-104,127,79,51,22,-10,-105,-94,-121,125,84,53,20,-30,-54,-86,-61}, 75);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{0,52,-63,-1,-122,-82,86,110,7,33}, 86);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{102,49,16,-25,-61,-71,-101,119,13,58,10,-1,-59,-68,-57,106,74,39,8,-25,-59,-18}, 53);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-85,-114,84,78,43}, 205), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{-5,-31,-97,-48,70,11,119,64,-57,-102,-117}, 160), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-34,-15,-118,-83,67,117,30,59,-60,-2,-114,-82}, 149);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{124,39,15,-24,-37,-94,-58,96,74,55,7,-13,-128,-34,-2,-117,125,87,51,29,-72,-59,-77,-111,113,86,63,81,-5,-54,-73,-61}, 44);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{57,24,-40,-54,-83,-108,92,78,40,3}, 73), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-21,-54,-85,-72,115,76,32}, 138), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{33,-63,-7,-109,-89,69,110,15,34,-62,-6,-115,-83}, 111);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{60,-25,-49,-88,-101,98,6,54,13,-28,-52,-31,-119,-111,62,91,53,9,-23,-51,-10}, 108);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-125,-66,-103,108,90,52,73}, 172) + uid + com.pp.gossiphub.Guard.d(new byte[]{-73,-46,-92,-103,123}, 153), tok), com.pp.gossiphub.Guard.d(new byte[]{54,-43,-5}, 113), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{21,-17,-43,-76}, 123).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-65,-29,-77,-114,109,72,117}, 157))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-47,-20,-115,-94,89,101,30,54,-63,-23,-112,-92,72,106,6}, 144);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{-126,-127,98,79,74,48,9,-68,-40,-78,-100,123,92,118,19,-11,-38,-66,-108,116,1,110,62,-27,-52,-92,-55,97,73,102,4,-29,-62,-85,-113,46}, 195));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{99,3,51,-51,-32,-121,-66,66,94,112,19,57,-33}, 39);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-50,-80,-114,114}, 124), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-18,-54,-92,-121,109,67}, 140), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-44,-76,-102,76,64,52,17,-4,-63,-93}, 182), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-122,-85,86,108,21,63,61,-33,-13,-110,-66,94}, 135);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{73,84,50,9,-71,-39,-76,-107,122,65,61,6,-79,-39,-68,-50,111,77,37,4,-20,-52,-24,-126,108,87,34,0,-19,-59,-37,-16}, 29) : (com.pp.gossiphub.Guard.d(new byte[]{105,36,5,-22,-47,-83,-106,33,98,94,48,19,-7,-33,-32,-39}, 40) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-96,-114,117,113,90,2,24,-2,-52,-80,-101,114,105,60,16}, 194), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-98,-65,84,111,23,44,-56,-14,-112,-94,90,113,20,47,-61,-31,-114,-89,78,110}, 190);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{51,-14,-45,-96,-101,99,88,107,3,-6,-120,-85,-119,102,79,38,6,-95,-44,-48,-2,-100,114,84,46,17,-3,-59,-10,-111,113,69,59,18,-11,-127}, 114);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-88,-54,-84,-121,102,76,50,5,12,-79}, 135) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{109,8,-14,-49,-47}, 67), tok), com.pp.gossiphub.Guard.d(new byte[]{31,50,-62}, 88), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-3,-57,-67,-100}, 147).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-122,-87,82,117,7,39,-45,-7,-125,-85,86,108,5}, 205);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-21,-67,-109,115,80,57,83,-15,-34,-76,-118,46,67,35,31,-86,-49,-89,-110,104,65,106,67,-63,-55,-91,-68,-107,61,95,52,30,-4,-104,-72,-124,53,87,60,28,-27,-47,-84,-102,45,109,47,7,-32,-58,-23}, 185);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{2,96,54,9,-24,-53,-8}, 32))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{115,20,27,60,-62,-7,-119,-88}, 33);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{26,26,-13,-43,-67,-109,54,65,59,83,-28,-44,-94,-122,104,84,108,8,-27,-51,-83,-55}, 92));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-93,-97,99,81}, 153), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-34,-15,-118,-83,67,117,25,33,-58,-23,-113}, 149);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-105,-118,104,83,31,44,24,-8,-34,-65,-108,56,84,57,17,-15,-109,-70,-112,99,15,44,8,-23,-59,-22,-115,97,84,39,7,-24,-58,-90,-49}, 195);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{54,27,-31,-25,-77,-109,99,93,48,23,-30}, 91), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-68,-101,98,66,26,0,-26,-44,-88,-125,-102,109}, 201));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-48,-92,-124,-102,123,80,57,31,-59,-35,-67,-127,127,86,49}, 162), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{13,-5,-39,-71,-98,119,92,60}, 127), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-69,-117,117,88,63,38,-15,-45}, 191), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-27,-58,-86}, 144), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-30,-54,-86,-120,105,70,47,13,-41,-59,-65}, 144), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-21,-64,-83,-126,102}, 142), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{19,-27,-5,-37,-72,-111,126,94,6,29,-6,-41,-68,-104}, 97), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{30,-18,-50,-84,-115,106,67,33,59,-30,-42}, 108), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-32,-44,-76,-118,107,64,41,15,-43,-56,-68}, 146), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{45,-64,-3,-100,-93,77,114,122,31,57,-59,-28,-113,-86,93,115,9,49,-47,-27,-101,-78,85}, 102);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{16,11,-21,-46,-32,-77,-105,126,89,53,9,-4,-104,-68,-109,108,20,58,1,-79,-47,-93,-100,104,77,47,19,-87,-55,-92,-110,108,82,34,22,-28,-60,-97,-79,-109,60,79,50,16,-21,-105,-78,-112,98,90,49,20,-66}, 68);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{107,78,57,31,-59,-38,-73,-126,120,65}, 30), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{95,41,15,-17,-52,-91,-126,98}, 45), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-125,-94,95,122,5,47,-48,-28,-127,-101,-89,66,110,30,62,-36,-3,-102,-77,81}, 200);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-44,-9,-41,-82,-36,112,95,32,88,-1,-41,-90,-44,97,87,48,19,-25,-53,-87,-52,98,94,58,72,-22,-57,-67,-115,110,87,44,64,27,-5,-53,-75,-104,127,25,52,30,-5,-36,-96,-45,58}, 128) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{-92,-57,-89,-105,105,124,91,46,85,-75}, 132);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{72,47,0,-23,-12,-93,-115}, 47), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{11,-27,-60,-88,-111,96,64,28,5,-32,-51,-38,-83}, 106));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-27,-49,-82}, 132).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{38,-33,-27,-100,-82,89,98,5,46,-57,-2,-124,-106,-83,92,126,23,63,-35}, 107);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-52,-58,-90,-118,102,74,101,67,-62,-50,-83,-64,-72,127,80,57,8,-67,-103,-77,-110,111,70,116,18,-32,-44,-16,-117,103,94,45,9,-26,-52,-84,-55,38,106,42,15,-5,-127,-80,-70,-116,48,76,41,21,-3,-51,-76,-126,53,95,54,11,-30,-112,-82,-100,104,12,61,11,-27,-63,-93,-56}, 139);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-112,-73,88,113,12,63,-40,-29,-126,-81,89,111,3}, 215);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{42,-11,-43,-88,-38,114,93,46,86,-4,-57,-13,-108,126,66,111,73}, 126) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-96,-118,-27,-118,108,86,97,71}, 135) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{93,-73}, 122);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-86,-104,126,74,62,0,-25,-55,-103,-127,101,90,49}, 206), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{10,-10,-35,-91,-103,111,90,23,6,-14}, 111), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-54,-94,-104,122,92,24,20,-32,-64,-90,-121,108,69,91,1,28,-24}, 172), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{20,59,-60,-29,-98,-94,73,113,5,51,-47}, 95);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{105,52,18,-23,-103,-76,-98,117,80,58,0,-9,-111,-69,-118,119,13,36,10,-7,-119,-87,-117,116,64,37,7,-5,-127,-91,-89,-114,116,78,62,30,-73}, 61);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{88,63,16,-7,-28,-74,-112,123,82,56,6,-15,-64}, 63));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{-80,-116,99,91,35,21,-4,-15,-84,-104}, 213), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{6,-31,-14,-37,-126,-107,127}, 97), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-79,-117,98,88,34,10,-3,-14,-83,-97}, 212), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-24,-34,-72,-120,124,78,41,11,-37,-57,-93,-104,115}, 140), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-71,-108,105}, 210), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{2,-22,-54,-88,-119,102,79,45,55,-26,-46}, 112), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{36,7,-9,-53,-73,-123}, 69), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-84,-41,-78,-123,-115,109,18}, 131) + uid + com.pp.gossiphub.Guard.d(new byte[]{25,50,21,-2,-41,-114,-100,102,77,40,2,-8,-49,-70,-57}, 54) + licGame + com.pp.gossiphub.Guard.d(new byte[]{80,-9,-49,-76,-108}, 126), tok), com.pp.gossiphub.Guard.d(new byte[]{0,58,-38}, 80), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-128,-106,105,72,43,88}, 192))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-62,-22,-118,-88,73,102,21,47,-55,-18,-118}, 144);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{-50,-58,-81,-119,97,71,98,21,-17,-65,-33,-66,-120,114,76,56,12,-14,-106,-78,-107,126,87,113,31,-31,-114,-84,-113,104,69,60,6,-13,-120}, 136));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{12,-30,-48,-84,-121,102,125,40,4}, 104), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-34,-93,-115}, 171), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{49,30,-13,-40,-68}, 84), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-30,-53,-92,-115,111}, 135), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{111,89,63,31,-4,-43,-78,-110,74,85,39}, 29), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{103,66,53,11,-47,-55,-87,-99,99,74,45,20}, 18), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-67,-108,99,65,27,0,-19,-44,-82,-85}, 200), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{19,-4,-60,-124,-98,124,78,62,21,-16,-57}, 126), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{88,44,12,-30,-61,-88,-127,103}, 42), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{65,55,21,-11,-54,-93,-120,104,116,40,16}, 51), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-40,-84,-116,98,67,40,1,-25,-3,-92,-115,-98,119,81}, 170), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{44,5,-26,-49,-87}, 73), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{10,-14,-46,-80,-111,126,87,53,47,-21,-53,-69,-123,104,79}, 120), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{91,45,3,-29,-64,-87,-122,102,126,33,43}, 41), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-119,-115,109,73,3,9,-1,-35,-67,-110,123,80,48,44,-13,-59}, 193), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-80,-116,99,91,35,21,-4,-15,-84,-104}, 213), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{117,21,-15,-44,-77,-101,103,86,33,94}, 90) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-119,-84,-106,107,77}, 167), tok), com.pp.gossiphub.Guard.d(new byte[]{10,56,-52,-12,-98}, 90), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{-79,-19,-71,-124,123,94,111}, 147))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-90,70,100,5,18,33,-37,-3,-110,-74}, 196);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{16,20,-3,-33,-73,-107,48,91,33,77,-31,-54,-72,-126,40,76,35,28,-92,-47,-89,-123,101,122,83,56,24,-75}, 86));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{124,7,-30,-43,-67,-99,34}, 83) + uid + com.pp.gossiphub.Guard.d(new byte[]{111,10,12,-15,-45}, 65), tok), com.pp.gossiphub.Guard.d(new byte[]{-39,-8,-120}, 158), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{86,63,16,-7,-61}, 51), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{110,11}, 33);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{85,127,13,39,-46,-28,-121}, 27);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-60,-34,-82,-116,97,73,107,30,-26,-120,-75,-125,97,65,38,15,-95,-53,-38,-89,-45,60,120,50,28,-5,-36,-10,-100,122,71,55,3,-2,-54,-70,-51,111,68,36,7,-19,-60,-78,-116,107,77,108}, 145);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-44,-66,-107,96,90}, 182), com.pp.gossiphub.Guard.d(new byte[]{37,5,101,70,-90,-121,-2,-36,63,28,125}, 21));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-17,-63,-40,-65,-103}, 129), com.pp.gossiphub.Guard.d(new byte[]{-101,-5,-33,60,16,113,84,-74,-111,-14,-41}, 171));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{0,-2,-45,-92,-117,121}, 114), com.pp.gossiphub.Guard.d(new byte[]{92,-70,-100,-3,-33,48,23,119,86,-77,-108}, 108));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-65,-126,97,68,32,72,-66,-97,-87,-121,127,73,56,30,-26,-38,-94,-56,98,75,44,5,-19,-59,-34,-82,-108,111,21,57,22,-11,-104,-96,-60,59,67,32,30,-6,-54,-83,-103,127,4,58,25,-27,-56,-94,-44,43,71,35,21,-31,-3,-33,-82,-103,104,21,113,28,-14,-48,-76,-127,127,70,120,95,-21,-63,-82,-103,102,79,39,28,-12,-119,-90,-117,109,68,40,7,80,-1,-51,-84}, 215), com.pp.gossiphub.Guard.d(new byte[]{30,61,-61}, 89), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-57,-87,-70,-110,121,79}, 161));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{-35,-75,-100,111,83}, 191), com.pp.gossiphub.Guard.d(new byte[]{31,-15,-56,-81,-119}, 113), com.pp.gossiphub.Guard.d(new byte[]{-90,-100,113,90,53,27}, 212)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{-51,-87,-114,114,84,62,46,-10,-38,-96,-111}, 190), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{120,93}, 23), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-87,-103,120,70,58}, 204), com.pp.gossiphub.Guard.d(new byte[]{-5,-65,-124,106,73,63,5,-1,-45,-23,-98,98,84,44,2,-22,-63,-96,-108,-106,113,83,124,29,-5,-48,-76,-110,114,27}, 178));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{25,-8,-8,-86,-115,116,124,46,8,-29}, 105), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{49,12,-19,-14,-71,-126,110}, 80), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-99,110,71,33}, 209), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-59,-90,-118}, 176), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{9,-23,-35,-93,-118,109,120,47,1}, 109), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{22,-15,-62,-85,-78,101,79}, 113), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{76,50,20,-28,-48,-86,-115,111,127,91,63,4,-17}, 40), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{22,-1,-51,-80,-104,114}, 123), method == null ? com.pp.gossiphub.Guard.d(new byte[]{79,7,10,-7,-63}, 45) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{8,-23,-62,-122,-111,115}, 124), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-61,-90,-122,46,28,125,1,-32,-126,-93,-126,104,6,43,28,-4,-56,-21,-108,113,70,49,21,-82,-16,-48,-81,-103,117,94,60,10,-71,-43,-70,-103,60,83,33,25,-96,-62,-91,-100,36,72,60,17,-86,-51,-96,-99}, 121), com.pp.gossiphub.Guard.d(new byte[]{-41,-23,-106,-80}, 135), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{61,26}, 82), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-44,-94,-99,97,95}, 177), com.pp.gossiphub.Guard.d(new byte[]{8,14,9,-1,-47,-75,-97,58,74,61,5,-32,-48,-90,-45,96,84,35,31,-31,-61,-65,-114,36}, 65));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-32,-59}, 143), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-41,-93,-126,96,92}, 178), com.pp.gossiphub.Guard.d(new byte[]{49,-19,-61,-93,-116,-102,62,73,51,91,-24,-36,-71,-108,126,21,36,18,-21,-36,-75,-127,122,13,43,10,-2,-52,-65,-122,127,5,55,6,-16,-41,-91,-83,-48,61,108,55,31,-8,-53,-78,-42,97,70,42,82,-16,-41,-82,-121,99,2}, 100));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
