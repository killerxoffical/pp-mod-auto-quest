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
    private static final byte XOR_MASK = (byte) -102;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{84,114,-56,112,-5,-42,113,103,-63,-113,-66,63,114,10,-121,51,49,-72,75,98,-108,-99,89,98,17,-54,-102,11,-26,24,122,91};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{113,40,-67,20,-69,45,-123,-110,-43,-29,-60,-63,-123,40,-104,118,102,-55,-79,-122,34,-55,-83,61,11,-35,5,125,-6,32,46,43};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{-17,-56,56,-46,-39,87,-83,101,89,14,60,-113,1,83,-106,-97,110,8,-71,-80,-101,42,31,-87,-60,-76,27,82,-52,-102,62,-114};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{-7,-50,-59,-127,-58,-51,-22,-84,-67,-86,-109,-114,-98,-99,-119,97,36,112,124,114,79,67};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-2,30,-107,-51,32,-85,-11,-42,123,50,63,-53,-8,-41,19,-79,-70,71,-32,31,-91,42,112,123};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{56,-62,-24,-27,-43,51,19}, 107)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{100,42,7,-16,-50,-87,-69,-77,124,82,50,28,-4,-53,-93,-40,109,89,63}, 37));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-47,-89,-110,111,106,76,62,25,-24,-108,-72,-118,100,85}, 163));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{80,35,2,-27,-102,-93,-128,126,72,54,38,-30,-33,-65}, 56));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-91,-104,127,90,58,70,-9,-44,-86,-100,122,106,46,19,11}, 205));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{96,19,50,-43,-5,-109,-80,78,120,102}, 40));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-4,-121,-90,65,99,16,62,-33,-29,-109,-77}, 180));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{42,8,110,86,-89,-104,-27,-38,34}, 27), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{59,27,-77,-50,-76,-104,111,22,54,24,-15,-58,-68,-101,117,30,55,30,-30,-33,-82,-114,39,112,55,9,-10,-63,-89,-96,115,73,91,57,24}, 95),
                com.pp.gossiphub.Guard.d(new byte[]{-60,-38,-16,-113,115,89,44,87,-7,-39,-78,-121,123,90,54,95,-24,-33,-95,-98,105,79,100,49,-8,-56,-75,-128,96,107,39,13,-16,-6,-52,-82}, 160),
                com.pp.gossiphub.Guard.d(new byte[]{-85,-120,107,11,55,2,-9,-45,-87,-76,-48,110,73,57,9,-19,-54,-74,-126,112,26,30,33}, 200),
                com.pp.gossiphub.Guard.d(new byte[]{112,87,121,17,-4,-64,-69,-121,115,30,35,29,-3,-61,-72,-113,109,6,43,21,-11,-64,-19,-127,110,82,90,112,48,-3,-46,-76}, 25),
                com.pp.gossiphub.Guard.d(new byte[]{40,5,-28,-122,-76,-111,108,66,55,76,-14,-63,-47,-70,-107,115,84,49,87,-53,-42,-72,-111,92,92,61,26}, 75),
                com.pp.gossiphub.Guard.d(new byte[]{-76,-80,-114,51,95,58,20,-32,-47,-78,-40,101,93,61,23,-65,-32,-90,-128,104}, 192)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{28,34,3,-1,-52,-31,-98,105,71,44,70,-5,-45,-89,-111,113,80}, 51)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{17,22,-30,-63,-92,-110,-81,119,89,102}, 69))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{-50,-53,-71,-108,115,71,4,26,-10,-117}, 154).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{5,57,26,-24,-59,-22,-105,102,78,39,79,18,-1,-51,-81}, 42)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{36,19,-23,-5,-33}, 66))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{33,16,-23,-114,-88,-110,45,115,81,50,12}, 70))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{19,-6,-58,-69,-126,98}, 107))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-37,-73,-119,118,65,39}, 137))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{23,-11,-56,-65,-127,126,73,47}, 114))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{9,-19,-63,-79,-108,98,108,74,47,29,-17,-33}, 101))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-37,-65,-105,103,82,60,21,-8,-64,-95,-122}, 183))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-92,-114,100,85,45,13,-25}, 200))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-51,-29,-112,-40,44}, 152));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{22,-27,-58,-79,-121,97,30,38,65,-22,-52,-72}, 119));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-26,-122,-73,61,23}, 179)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-44,-71,-101,114,90,53,95,-6,-36,-95,-125}, 183));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-39,-31,-119,-54,52,16,114}, 138));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{118,22,39,-83,-89}, 35)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-58,-4,-110,-33,35,5,121}, 149));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{29,46,-51,-47}, 80).getBytes(com.pp.gossiphub.Guard.d(new byte[]{19,49,-62,-114,-6}, 70)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{23,19,-4,-33,-120,-78,88,10,98,64}, 95));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{-55,-51,-34,-67,-82,84,122,104,76,-82}, 129)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{23,48,-57,-100,-111,-77,83,0,30,38,-49,-8,-1,-71,105,67,34,12,-22,-60}, 86));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{-56,-19,-108}, 137)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{-35,-13,-128,-56,60}, 136));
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
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{99,1,50,-66,-118}, 54));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{-15,-34,-66,-119,103,74,98,1,-7,-58,-90}, 146));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{103,5,54,-94,-106}, 50)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-25,-47,-86,-114,101,127,86,58}, 133), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-25,-33,-69,-127,97,90,34}, 146);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-41,-10,-119,-84,83,16,61}, 135) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-115,-93,80,24,108}, 216)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-108,-65,70,24}, 216));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{66,-74,-105,-100}, 103), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{-127,-92,91,7,121,88,-73,-106,-11,-44,51,18,113,80,79,-82,-115,-20,-53,42}, 205);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{22,44,-62,-113,-13,-43,-55}, 69));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{69,112,21,63,-51,-25,-30,-109}, 22).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-34,-2,-113,-59,63}, 139)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-29,-127,-78,62,10}, 182)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{26,61,-60,-49}, 86) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{40,18,-1,-34,-113,-77,91,11,109,65}, 96));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{63,-5,-44,-73,-96,90,112,98,90,-72}, 119)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-41,-11,-122,-14,-58}, 130)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{30,106,75,-32}, 59), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{79,46,34,-16,-45,-86,-90,116,94,53}, 63), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{68,39,0,-35,-60,-83,-66,-105,113}, 37), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-48,-77,-116,81,88,37,15}, 177), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-52,-85}, 183) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{49,12,-19,-14,-83,-121,102,70,63,56,-12,-64,-73,-122,118}, 80), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{27,-6,-37,-120,-111,116,89,54,45,-3,-39,-84,-117,99,95,46,25,-42,-62,-76,-119,107}, 122), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{80,51,12,-47,-34,-87,-118,102}, 49), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{65,36}, 58) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-25,-58,-118,-104,123,66,14,28,-26,-51}, 151), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-32,-61,-36,-127,-104,113,90,51,21}, 129), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{54,21,-10,-21,-90,-101,117}, 87), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-40,-69,-108,73,82,53,30,-9,-18,-68,-122,109,72,34,24,-17,-38,-105,-115,117,74,42}, 185), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-95,-66,97,115,82,50,11,-60,-56,-68,-117,114,66}, 132), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{88,59,20,-55,-58,-79,-110,126}, 57), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{83,50,62,-20,-9,-50,-126,-112,114,89}, 35), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{71,38,7,-36,-57,-84,-127,-106,114}, 38), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-71,-108,117,106,33,26,-10}, 216), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{39,6,-25,-4,-91,-128,109,122,97,49,21,-8,-33,-73,-117,114,69,10,30,-32,-35,-65}, 70), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-39,-76,-107,74,85,63,30,-2,-57,-112,-100,104,95,46,30}, 184), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-43,-80,-111,78,67,42,15,-31}, 180), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-4,-100,-95,43,29}, 169));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{78,110,31,85,-81}, 27));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{40,11,-28,-7,-96,-119,98,75,45}, 73))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-56,-107,-100,97,67}, 109))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-92,-121,96,125,47,1,18,-5}, 197))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-51,-88,-119,86,65,35,57,-15,-53,-88,-121,111}, 172))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{48,19,-20,-15,-65,-119,109,88,44,27,-17,-7,-79,-117,104,71,47}, 81))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{2,-31,-62,-97,-85,-111,118,89,53,37,-4,-64,-89}, 99))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-87,-74,111,70,43,0,-37,-49,-85,-126,101,113,77,56,15,-60,-48,-86,-105,121}, 140))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{78,45,14,-45,-54,-90,-123,103,80,25,23,-31,-48,-89,-107}, 47))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{75,42,11,-40,-43,-96,-123,111}, 42))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{55,19,-6,-35,-71,-123,112,107,56,23,-24}, 91))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{61,15,-5,-63,-95,-113,96,64,28,3,-11}, 75))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-94,-127,79,67,38,29,-45,-57,-93,-118}, 210), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-105,76,85,48,29,-22,-15,-95,-123,104,79,39,27,-30,-43,-102,-114,112,77,47}, 182), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-76,-105,103,91,39,21}, 213), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{76,48,23,-17,-41,-95,-112,93,64,52}, 41), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{33,0,-48,-62,-91,-100,84,70,32,11}, 81), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{26,-7,-38,-121,-112,119,88,49,44,-2,-40,-77,-118,96,94,41,24,-43,-61,-69,-120,104}, 123), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{69,32,22,-24,-42,-38}, 36), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-52,-80,-105,111,87,33,16,-35,-64,-76}, 169), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{22,58,22,-8,-37,-79,-105,77,85,53,25,-25,-50,-87,-104,37}, 57) + devId + com.pp.gossiphub.Guard.d(new byte[]{125,24,-30,-33,-95}, 83), tok), com.pp.gossiphub.Guard.d(new byte[]{-119,-88,88}, 206), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-71,109,80,55,18,-93}, 199))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{77,47,3,-30,-50,-82}, 47), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-8,-52,-87,-108,105,75}, 138), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-111,-116,106,81,97,4,26,-24,-44,-65,-98,58,80,43,87,-26,-48,-90,-98,115,95,53,1,-6,-63,-75,-53,104,72,38,9,-29,-63,-28,-127,123,1,1,59,19,-12,-46,-11}, 197) : (com.pp.gossiphub.Guard.d(new byte[]{33,-31,-43,-85,-126,101,63,124,60,18,-11,-33,-67,-62,55}, 101) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{-26,-108,-96,80,122}, 182).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{71,121,6,32}, 23));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{47,-69,-3,-128,-89,66,28,29,10,-6,-59,-93,-113,39,102,62,2,-12,-41,-83,-121,103}, 119), com.pp.gossiphub.Guard.d(new byte[]{-18,-100,-88,88,114}, 190));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-25,-90,-121,102,82,53}, 166), com.pp.gossiphub.Guard.d(new byte[]{45,27,-6,-59,-95,-124,103,81,45,12,-20,-114,-86,-84,-111,115}, 76));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-19,-92,-109,103,25,18,21,-12,-34,-69}, 184), com.pp.gossiphub.Guard.d(new byte[]{-47,-16,-13,-106,-83,49,120,54,16,-3,-39,-94,-38,37,29,98}, 129));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-110,-97,97,90,40,2,-1,-121,-99,-111,119,67}, 209), com.pp.gossiphub.Guard.d(new byte[]{-51,-69,-102,101,65,36,7,-15,-51,-84,-116,46,74,76,49,19,-89,-101,-71,-111,121,69,37,16,-32,-114,-121,-91,86,2,118}, 172));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-97,-67,78,10,126}, 202)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{76,116,42,-4,-57,-90,-127,50,21}, 55) + code + com.pp.gossiphub.Guard.d(new byte[]{-27,-54,98,84,55,11,-15,-128,-5,-62,-73,74,105,12,91}, 201) + code + com.pp.gossiphub.Guard.d(new byte[]{-24,-108}, 202);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{14,46,-33,-107,-17}, 91)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-127,-99,-119,116,107,78,127}, 163))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{37,95,-61,-45,-82,-115,104,21,108}, 94) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{53,15,-11,-44}, 91).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-93,-115}, 202))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-3,-41}, 148), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{30,-21,-55,-76,-58}, 127) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{-15,-105,-92,44,24}, 164));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{85,61,28,-30,-34}, 48))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{-89,-109,114,112,76}, 194));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{-17,-60,-77,-84,-97,122,89}, 130), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{94,119,24,49,-37,-23,-112,-84,90,97,5,35}, 27))) return com.pp.gossiphub.Guard.d(new byte[]{27,16,-3,-46,-74,-39,121,91,36,16,-11,-41,-85,-47,117,87,39,30,-8,-40,-28,-55,91,80,47,17,-25,-53,-30,-107,111,63,109,52,27,-11,-102,-112,-106,57}, 94);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-22,-125,-84,69,103,21,39,-57,-13,-103,-93,75,118,12,37}, 175)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{82,116,15,57,-37,-1,-111,-85,95,125,22,57,-63,-15,-114,-66,78,110,12,38,-45,-17,-124,-88,80}, 27)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-98,-72,67,117,31,59,-43,-17,-97,-81,94,127,28,37,-37,-20}, 215))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{34,-28,-33,-87,-117,111,65,100,6,-17,-64,-87,-77,-34,114,78,123,10,-8,-53,-92,-127,122,70,55,92}, 107);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{105,24,61,-48,-27,-119,-71,68,101,2,59,-63,-10}, 62))) return com.pp.gossiphub.Guard.d(new byte[]{60,-22,-39,-70,-97,104,84,33,68,-18,-41,-78,-108,-33,124,88,124,26,-18,-103,-76,-110,119,70,32,83,-92,-111,-77,-121,111,95,45,8,-2,-52,-70,-108,40}, 108);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{122,28,39,-47,-29,-121,-87,83,110,7,40,-63,-21}, 51))) return com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-117,108,95,46,74,-20,-58,-77,-125,119,4,34,66,-9,-63,-45,-73,-103,60,94,55,24,-15,-37,-10,-108,112,87,32,20,-29,-36,-32}, 176);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-36,-24,-119,-70,73,98,12,56,-33,-34,-22,-119,-71,86,106,13,43}, 136))) return com.pp.gossiphub.Guard.d(new byte[]{127,37,6,-88,-54,-89,-117,125,3,35,21,-12,-6,-45,-83,-120,104,20,121,47,-10,-33,-95,-44,114,18,60,25,-31,-37,-71,-119,43,75,39,12,-89,-46,-73,-99,35,67,38,1,22,-16,-109}, 43);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{-80,-70,-116,112,85,40,9,-16,-41,-71,-42,113,81,61,27,-12,-44}, 192))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{96,44,22,-26,-64,-96,-109,-102,62,111,8,63,-40,-103,-88,-110,100,88,61,0,-31,-40,-65,-127,46,73,41,5,-29,-52,-84,-55,38,117,49,1,-18,-56,-77,-73,-34,77,108,123,54,-47,-24,-9,-92,65,112,17,82,-29,-59,-93,-117,126,12,34,4,-87,-18,-82,-108,96,70,34,17,-28,-128,-4,-79,-109,111,84,54,28,-74}, 38);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{-15,-111,-93,64,116,19,46,-38,-24,-120}, 181);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{111,42,29,-73,-41,-74,-105,124,71,63,4,-81,-62,-94,-117,98,68,105,78,-89,-44,-96,-128,102,71,44,78}, 58);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{25,-14,-37,-65,-124,106,64,44,2,-24,-49,-106,-123,104,66,32}, 116), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{39,8,-31,-55,-78,-128,106,66,44,2,-27,-64,-45,-72,-113,104,91,62,29}, 74), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{14,30,-3,-116,-94,-103,41,75,50,20,-9,-63,-83,-106,109,89,31,43,19,-8,-34,-88,-39,117,86,63,27,-32,-42,-68,-112,126,76,43,67,-84,-5,-90,-116,105,84,35,69,-16,-47,-69,-63,97,120,95,52,18,-69,-55,-79,-105,101,66,57,13,-67}, 79);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{7,40,-63,-23,-110}, 74), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{120,82,38,20,-29,-37,-111,-101,105,89,57,0,-25,-55,-103,-122,107,71,39}, 20), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-87,-118,108,126,50,58,15,-24,-43,-87,-97,125,103,33,19,-25,-57,-70,-99,127,111,44,1,-23,-55}, 196), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{43,18,-33,-7,-47,-81,-97,126,101,44,8,-13,-41,-95,-111}, 66), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-64,-86,-98,108,91,51,57,-25,-47,-86,-114,101,127,86,58}, 172), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-71,-107,103,87,34,4,-48,-40,-88,-98,120,67,38,6,-40,-56,-92,-119,102}, 213), com.pp.gossiphub.Guard.d(new byte[]{26,105,86}, 40)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{15,-7,-41,-65,-104,107,82,9,27,-5,-57,-73,-126}, 125), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{35,9,-14,-54,-81,-115,96,68,96,43,15,-16}, 71), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{43,-51,-8,-102,-82,92}, 126), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{-65,-106,-97,-119,114,86,61,88}, 159) + latestVer + ")", notes, dlUrl };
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
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{12,-23,-15,-31,-85,-103,105,73,48,23,-7,-23,-74,-101,119,87}, 97), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{73,53,15,-10,-36}, 61), com.pp.gossiphub.Guard.d(new byte[]{90,93,54,31}, 29));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-2,-102,-83,73,115,3}, 171), title + com.pp.gossiphub.Guard.d(new byte[]{-97,-84,-104,109,78,51,11,-3,-60,-10,-73,97,90,62,21,-80}, 191) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{121,92,2,24,-7}, 31), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{55,80,55,24,-15,-64,-4,-101,99,64,32}, 24), tok), com.pp.gossiphub.Guard.d(new byte[]{46,-51,-13}, 105), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{83,-6,-54,-87,-89,98,70,49,21,-25,-41,-1,-102,124,65,35}, 124), tok), com.pp.gossiphub.Guard.d(new byte[]{101,4,52}, 34), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-69,-104}, 212), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-91,-126,117}, 138), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-106,-116,-102,101,68,63,76}, 180))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-63,-49,-82,-94,105,75,62,24,-20,-46}, 160), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{-59,-77,-110,94,85,79,58,28,-24,-34}, 164))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{82,53,30,-9,-62}, 53));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{80,79,1,17,-12,-53,-123,-107,113,84}, 32), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{91,58,27,-56,-33,-79,-85,103,93,58,21,-31}, 58), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-31,-4,-35,-126,-114,126,92,43,29,-28,-34,-118,-128,124,89,52,30}, 128), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{61,24,-7,-26,-84,-104,125,80,58,44,-9,-55,-96}, 92), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-85,-114,84,94,38,3}, 205), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{5,-32,-2,-85,-70,-121}, 99), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-87,-97,109,69,62,54,-4,-34,-74,-128}, 206), com.pp.gossiphub.Guard.d(new byte[]{28,-24,-54,-71,-113,122,64,24,18,-22,-49,-90,-116}, 110));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-64,-76,-106,125,75,62,4,-44,-34,-90,-125,98,72}, 178), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{123,8,-25,-40,-3}, 68) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{62,-62,-1,-97}, 110), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-26,-54,-110,-104,100,65,44,6}, 143), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-13,-59,-39,-84,-104,111,83,5,13,-9,-36,-77,-101}, 129), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{48,12,-29,-37,-93,-107,124,113,36,2}, 85), com.pp.gossiphub.Guard.d(new byte[]{-116,-24,-51,44}, 191))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-98,67,82,62,38,-20,-40,-67,-112,122}, 191), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{70,37,6,-37,-47,-89,-121,114,122,77,53,35,-17,-43,-78,-99,121}, 39), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{118,85,54,43,-25,-35,-70,-107,97,113,40,20,-5}, 23), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{-123,-8,-59}, 183);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-13,-40,-75,-102,126}, 150), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{100,89,43}, 17), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-126,121,89,36,6,-1,-6,-86,-126,111,68}, 204), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{14,-28,-33,-89,-116,88,66,32,18,-22,-63,-92,-65,-106,122}, 108), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{5,-17,-50,-82,-105,-96,108,88,47,30,-18}, 100), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{126,89,58,19,-54,-40,-70,-111,116,94,60,11,-2}, 25));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-91,-128,109,122,97,52,24}, 194), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-19,-64,-67}, 134), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-21,-43,-68,-126,120,76,59,56,-25,-47}, 142), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-95,-111,113,67,53,9,16,-16,-30,-72,-102,99,74}, 197), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-74,-120,118,122}, 132), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-77,-36,-69,-108,125,68,120,31,-25,-36,-68}, 156), tok), com.pp.gossiphub.Guard.d(new byte[]{126,29,35}, 57), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{22,57,7,-26,-22,-95,-125,118,80,36,10,-96,-57,-65,-124,100}, 57), tok), com.pp.gossiphub.Guard.d(new byte[]{-42,-11,-101}, 145), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-82,-12,-94,-99,124,87,100}, 140))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{31,-7,-47,-78,-108,70,76,50,26,-16,-45,-95,-109,124}, 126), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{74,125,20,41,-45,-11,-102,-66}, 25);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{87,83,40,30,-3,-53,-79,-125,111,21,36,1,-3,-59,-75,-116,122,68,35,5,-86,-35,-70,-114,97,66,33,17,-25,-59,-18}, 30);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-10,-2,-117,-79,72,100,28,56,-47,-5}, 160);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-106,-127,96,87,51,9,11,-25,-99,-86,-102,111,85,44,87,-6,-38,-73,-104,119,85,126}, 197);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-94,125,78,46,17}, 191), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-34,-75,-87,126,81,42}, 184), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-76,-109,79,75,44}, 210), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{60,-40,-6,-125,-66,72,107}, 127);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-41,-39,-67,-117,111,77,56,15,-87,-53,-88,-120,99,77,36,23,-13,-63,-53,-73,-110,114,27,55,16,-21,-60,-65,-101,115,29}, 145);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{71,58,21,-1,-59,-65}, 52).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{98,13,-24,-55,-90,-99,105,82,54,94,-16,-53,-90,-114,-86,110,2,55,30,-29,-124}, 77) : com.pp.gossiphub.Guard.d(new byte[]{61,80,51,12,-31,-40,-94,-97,121,19,59,14,-31,-53,-115,-115,85,72,52,55,46,-4,-49,-88,-115,118,74,51,73,-2,-47,-86,-49}, 18);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-88,-123,106,78}, 166), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-55,-71,-124,101,66,59,1,-10}, 185), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{103,81,39,7,-29,-34,-100,-117,110,89,57,15,-35,-57,-84,-125,107}, 21), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-49,-15,-114,-88}, 159), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-68,-128,109,76,32,34,-18}, 208), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{117,95,14,22,-13,-46,-72}, 28), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{36,16,-14,-63,-73,-126,120,123,33,6,-23,-59}, 86), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{23,-23,-64,-90,-100,104,95,2,4}, 114), com.pp.gossiphub.Guard.d(new byte[]{109,75,-84,-117}, 94))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-63,-54,-22,-107,-93,94,104,11}, 128);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{30,11,-23,-44,-66,-108,109,81,52,23,-31,-35,-68,-100,49,86,46,7,-31,-55,-81,-60}, 95));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{48,25,-14,-37,-67}, 85), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{34,-64,-14,-118,-95,68,127,125,31,51,-46,-2,-98}, 102);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-74,-51,-92,-109,103,71,124}, 153) + uid + com.pp.gossiphub.Guard.d(new byte[]{-103,-68,-122,123,93}, 183), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-118}, 160), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-25,-69,107,86,53,16,93}, 197))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{15,40,-33,-8,-122,-67,69,100}, 93);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{-106,-116,96,66,83,59,93,-24,-44,-6,-104,123,84,51,6,-25,-109,-89,-126,117,93,110,9,-19,-33,-85,-117,105,84,35,75}, 195));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{46,42,18,-15}, 64).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{7,-8,-44}, 114), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{95,52,25,-2,-38}, 58), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{2,-20,-41,-77,-114,96,89,96,48,28,-15,-34}, 102), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{11,-25,-46,-88,-127,91,71,39,23,-23,-4,-37,-126,-107,127}, 105), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-87,-119,125,67,42,13,-40,-53,-86,-128,102,78}, 205), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{10,-6,-39,-105,-111,99,87,55,10,-19,-49}, 107), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-3,-40,-82,-112,110,82}, 156), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-92,-124,106,77,39,5}, 198), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{44,12,-30,-12,-72,-116,105,84,41,11}, 78), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{32,12,19,-15,-54,-125,-119,127,74,61,3}, 65), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-111,103,64,52,58,26,-62,-35,-81}, 196), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{37,9,-12,-46,-102,-120,108,69,40,14}, 73), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-11,-48,-67,-118,81,65,37,8,-17,-57,-69,-126,117}, 146), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{32,-38,-6}, 112), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-27,-71,109,80,55,18,-93}, 199))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-97,-72,79,104,22,63,-43,-17,-111,-95,92,103,19,50}, 205);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{-19,-85,-128,100,66,34,69,-16,-52,-30,-110,97,105,91,125,24,-2,-52,-80,-101,114,22,55,29,-3,-42,-72,-98,104,0}, 171));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{40,11,-13,-49,-77,-127}, 73), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-73,-107,125,92,52,20}, 213), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-36,-68,-110,68,72,60,25,-28,-39,-69}, 190), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{49,-52,-19,-126,-71,69,126,22,42,-58,-24,-117,-95,71}, 112);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{78,81,49,4,-74,-44,-73,-112,125,68,62,27,-82,-59,-83,-104,42,75,45,2,-24,-123,-90,-126,108,79,37,59,81,-7,-43,-88,-101,123,84,50,18,-75,-42,-86,-46,80,84,34,7,-29,-126}, 26) : (com.pp.gossiphub.Guard.d(new byte[]{109,40,9,-26,-35,-87,-110,37,102,34,12,-17,-59,-37,-28,-35}, 44) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{24,-10,-51,-71,-110,74,80,54,4,-8,-45,-86,-79,100,72}, 122), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{61,29,-31,-33,-74,-111,76,95,62,20,-22,-62}, 89), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{0,35,60,-47,-24,-110,-81,69,125,29,33,-33,-10,-111,-84,94,126,19,36,-53,-23}, 65);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-53,-54,-85,-120,115,75,48,67,-18,-50,-93,-76,-101,121,28,47,21,-71,-39,-71,-103,97,92,54,0,-79,-44,-86,-104,100,79,46,74,-95}, 138) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{-97,-5,-44,94,71,61,4,-26,-125,-87,-119,125,67,42,13,-89,-54,-86,-125,106,76,97,9,12,-66,-45,-77,-113,58,88,52,27,-7,-62,-79,-105,60,17,19,0,-32,-39,-83,-120,126,9,41,3,-21,-52,-86,-61,118,78,96,42,16,-1,-43,-75,-98,55}, 182);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{7,50,21,-32,-42,-80,-51}, 40) + uid + com.pp.gossiphub.Guard.d(new byte[]{-122,-86,-120,115,75,32,60,-26,-60,-74,-74,-99,120,99,50,30,-73,-46,-92,-103,123}, 169), idTok), com.pp.gossiphub.Guard.d(new byte[]{-4,-98,-66}, 172), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{73,-16,-41,-90,-112,114,15}, 102) + uid + com.pp.gossiphub.Guard.d(new byte[]{26,48,22,-28,-40,-77,-118,81,64,35,15,-17,-59,-26,-115,117,74,42}, 53), idTok), com.pp.gossiphub.Guard.d(new byte[]{100,6,38}, 52), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-123,-68,-101,98,84,54,75}, 170) + uid + com.pp.gossiphub.Guard.d(new byte[]{100,11,-7,-40,-104,-112,96,86,48,11,-18,-50,-111,-76,-114,115,85}, 75), idTok), com.pp.gossiphub.Guard.d(new byte[]{68,102,6}, 20), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{12,55,18,-27,-19,-51,-14}, 35) + uid + com.pp.gossiphub.Guard.d(new byte[]{96,2,-20,-33,-65,-75,101,71,32,15,-21,-118,-87,-111,110,78}, 79), idTok), com.pp.gossiphub.Guard.d(new byte[]{32,-38,-6}, 112), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-115,-76,-109,-102,108,78,115}, 162) + uid + com.pp.gossiphub.Guard.d(new byte[]{64,-21,-64,-83,-126,102,7,34,20,-23,-53}, 111), idTok), com.pp.gossiphub.Guard.d(new byte[]{111,11,41}, 63), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{109,10}, 34);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-12,-100,-84,72,115,7,38}, 186);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{45,-7,-41,-73,-104,118,18,37,31,-81,-51,-94,-126,101,79,42,28,-89,-46,-86,-60,69,75,51,5,29,-1,-50,-71,-43,58,122,48,18,-11,-34,-12,-102,124,69,53,29,-32,-56,-72,-53,105,70,38,9,-29,-58,-80,-118,109,79,110}, 120);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-37,-71,-110,125,93}, 183), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-3,-60,-85,-123,127,89}, 142), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{70,113,16,45,-41,-15,-122,-94}, 21);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{30,24,-31,-47,-76,-128,120,68,54,78,-3,-34,-92,-98,108,75,51,15,-22,-54,-29,-106,115,73,88,57,24,-18,-34,-66,-41}, 87);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{21,35,-44,-20,-21,-127,-69,93,114,22}, 67);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-16,-89,-126,117,109,87,41,5,-69,-52,-72,-115,123,66,117,24,-4,-47,-70,-107,107,0}, 163);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{22,-19,-15,-87,-114}, 112), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-16,-17,-31,-79,-108,107,101,53,17,-12}, 128), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{124,95,56,37,-20,-47,-77}, 29), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-100,-66,68,112,2,34,-53,-20,-113,-83,87,110,8}, 210);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{49,-20,-6,-33,-82,-103,59,73,48,31,-7,-106,-68,-102,51,83,54,17,-26,-64,-29}, 97);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-85,-42,-79,-124,114,108,17}, 132) + uid + com.pp.gossiphub.Guard.d(new byte[]{-82,-11,-51,-78,-110}, 128), tok), com.pp.gossiphub.Guard.d(new byte[]{102,5,11}, 33), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{7,45,-45,-7,-128,-74,81}, 73);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{3,9,-1,-35,-90,-102,108,6,48,10,-30,-44,-96,-119,-109,127,95,48,30,-76}, 77);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-118,-104,-114,113,80,51,64}, 168))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{11,23,15,-14,-47,-76,-63,56,21,112,110}, 41))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-121,-80,80,107,29,36,-40,-49,-9,-113,-71,95}, 198);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{41,-4,-53,-92,-97,122,90,115,23,-23,-64,-90,-100,104,72,107,5,-5,-120,-93,-121,113,69,33,3,-14,-59,-97,-84,-120,112,94,41,89,-4,-46,-72,-100,113,87,124}, 122);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-128,-88,88,116,15,59,-38}, 206);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{-35,-56,-66,-99,111,91,104,4,-18,-64,-89,-120,34,71,33,54,18,-8,-40,-11}, 142));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-1,-59,-93,-126}, 145).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-112,-77,76,97,24,34,-33,-11,-121,-89,83,121,3,43,-42,-20,-123}, 209);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-126,-127,98,79,74,48,9,-68,-55,-65,-102,119,69,50,85,-26,-42,-65,-98,102,74,42,77,-18,-46,-22,-88,108,74,47,11,-86}, 195);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-115,-83,81,111,6,33,-36,-32,-128,-82,-79,91,121}, 201);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-51,-88,-98,96,94,34}, 172), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-79,-109,127,94,42,10}, 211), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-75,-105,123,107,33,23,-16,-61,-96,-128}, 215), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{115,18,51,-64,-5,-125,-72,84,104,8,38,-55,-29,-127}, 50);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{25,4,-30,-39,-23,-119,100,69,42,17,-19,-42,-31,-119,-116,62,95,61,21,-12,-36,-68,-40,114,92,39,18,-16,-35,-75,-117,46,79,53,75,-53,-51,-91,-114,104,11}, 77) : (com.pp.gossiphub.Guard.d(new byte[]{-38,-39,-70,-105,98,88,33,84,-47,-45,-65,-98,106,74,119,76}, 155) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{116,90,33,29,-10,-18,-76,-118,120,68,47,14,-43,-64,-84}, 22), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-45,-14,-109,-96,91,99,24,52,-50,-20,-98,-82,69,96,27,47,-51,-30,-117,-102,-70}, 146);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-124,-70,-120,116,95,62,90,-20,-42,-75,-103,96,90,55,92,-79,-32,-93,-117,108,95,46,74,-6,-63,-96,-120,37,77,45,66,-32,-57,-34,-73,-109,50}, 192) : com.pp.gossiphub.Guard.d(new byte[]{119,54,23,-4,-57,-65,-124,47,71,62,76,-23,-59,-68,-122,99,6,49,11,-93,-61,-81,-113,-117,118,88,46,91,-2,-36,-82,-98,117,80,122,83,-47,-34,-66,-101,111,78,56,75,-53,-51,-91,-114,104,5,48,12,-94,-44,-82,-67,-105,115,88,117}, 54);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-58,-91,-122,91,70,47,0,-23,-13}, 167), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-60,-31}, 139);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-98,-86,90,114,9,57,-40}, 208);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-106,-116,96,66,83,59,93,-24,-44,-6,-118,97,89,53,85,-29,-38,-90,-103,48,105,39,31,-23,-55,-85,-102,109,9}, 195);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{114,5,28,33,-37,-3,-110,-74}, 33);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-128,-122,115,67,34,22,-22,-42,-72,-64,-113,108,82,40,30,-7,-51,-79,-104,120,21,32,1,-5,-42,-73,-118,124,72,40,69}, 201);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{54,62,-53,-15,-120,-92,92,120,17,59}, 96);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-121,-106,113,68,34,6,-6,-44,-20,-99,107,92,36,19,-90,-55,-85,-128,105,68,36,113}, 212);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-66,-107,73,81,54}, 216), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{-23,-113,-79,34,116,125,65,-78,-11,-28,-75}, 178), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-12,-101,-92,67,105,31,40,-51,-2,-124,-80,80}, 191);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{73,84,50,23,-26,-47,-13,-105,127,68,42,28,-83,-51,-21,-100,104,68,46,2,-91,-42,-90,-122,100,69,82,126,22,-7,-62,-12}, 25);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-59,-92,-84,126,89,32,48,-30,-60,-81}, 181), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{72,43,4,-39,-48,-83,-121}, 41), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{3,35,-33,-11,-123,-89,64,97,0,32,-36,-21,-113}, 77);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-56,-37,-77,-108,103,86,114,2,-7,-56,-96,-51,101,69,106,15,-31,-43,-75,-111,42}, 152);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{11,54,17,-28,-46,-52,-15}, 36) + uid + com.pp.gossiphub.Guard.d(new byte[]{56,95,39,28,-4}, 22), tok), com.pp.gossiphub.Guard.d(new byte[]{-22,-119,-65}, 173), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{17,-21,-47,-80}, 127).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{116,42,-4,-57,-90,-127,50}, 86))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-98,-65,84,111,23,44,-56,-1,-101,-94,82,126,24,52}, 190);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{113,44,13,-30,-39,-91,-98,41,75,47,3,-26,-49,-29,-124,96,73,83,59,25,-78,-101,-119,-112,127,89,118,28,-6,-109,-77,-106,113,70,32,67}, 48));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-19,-115,-79,79,102,1,60,-64,-32,-114,-111,-69,89}, 169);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{66,33,21,-23,-23,-37}, 35), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-84,-116,98,69,47,13}, 206), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-13,-47,-95,-79,127,73,42,25,-26,-58}, 145), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-34,-3,-98,-77,78,116,13,39,-43,-9,-101,-70,86,118}, 159);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-40,-61,-93,-102,40,70,37,6,-21,-42,-84,-107,32,118,77,125,30,-6,-44,-73,-99,115,25,49,29,-32,-45,-77,-100,106,74,99}, 140) : (com.pp.gossiphub.Guard.d(new byte[]{94,93,62,19,-18,-44,-83,-40,85,87,59,26,-10,-42,-21,-48}, 31) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-62,-48,-85,-109,120,100,62,28,-18,-34,-75,-112,75,90,54}, 160), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{31,62,-33,-12,-113,-73,76,104,18,48,-62,-6,-111,-76,79,99,1,46,-57,-18,-114}, 94);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{111,46,15,-28,-33,-89,-100,39,79,54,68,-17,-51,-94,-117,-102,122,29,40,20,-70,-40,-74,-104,98,93,49,1,-78,-43,-75,-103,103,78,41,69}, 46);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-109,-73,-109,122,93,57,5,-16,-57,-4}, 188) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-127,-92,-98,99,69}, 175), tok), com.pp.gossiphub.Guard.d(new byte[]{54,-43,-5}, 113), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{39,29,-21,-54}, 73).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-113,-90,91,126,14,16,42,-62,-6,-108,-81,87,124}, 196);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{123,45,3,-29,-64,-87,-61,97,78,36,58,94,-13,-45,-81,-38,127,87,34,24,-15,-102,-13,-79,121,85,44,5,-83,-49,-92,-114,108,8,40,20,-91,-57,-84,-116,117,65,92,42,93,-35,-33,-73,-112,118,25}, 41);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{31,3,19,-18,-51,-88,-43}, 61))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{1,38,-43,-14,-112,-85,95,126}, 83);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{90,90,51,21,-3,-45,-10,-127,123,19,36,20,-30,-58,-88,-108,44,72,37,13,-19,-119}, 28));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{95,62,8,-14,-52,-68}, 62), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{14,33,-38,-3,-109,-91,-87,81,118,25,63}, 69);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-25,-70,-104,99,15,60,8,-24,-50,-81,-124,40,68,41,1,-31,-125,-86,-128,115,63,92,56,25,-11,-102,-67,-111,100,87,55,24,-10,-42,-1}, 179);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-19,-2,-58,-126,-104,126,76,48,27,-14,-59}, 128), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{86,49,4,-28,-64,-38,-72,-118,114,89,60,11}, 35));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{66,42,10,-24,-55,-90,-113,109,119,35,3,-13,-51,-96,-121}, 48), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-32,-44,-76,-118,107,64,41,15}, 146), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-29,-61,-77,-115,96,71,30,9,27}, 135), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{85,86,58}, 32), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{8,-4,-36,-78,-109,120,81,55,45,-13,-55}, 122), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{72,33,10,-29,-59}, 45), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{79,57,31,-1,-36,-75,-110,114,106,49,30,-13,-40,-68}, 61), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{39,17,-9,-41,-76,-99,106,74,18,13,-1}, 85), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{108,88,56,30,-1,-44,-67,-109,73,84,32}, 30), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{122,21,54,-47,-20,-128,-71,79,104,12,62,-39,-16,-105,-90,70,126,4,26,40,-44,-1,-98}, 49);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-13,-82,-116,119,3,46,8,-29,-6,-48,-82,-103,59,81,60,1,-73,-33,-90,-44,114,94,35,21,-18,-54,-76,-52,106,73,61,1,-15,-57,-79,-127,103,2,46,14,95,-22,-43,-75,-120,58,93,61,1,-1,-42,-79,-35}, 167);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{51,22,-31,-57,-99,-126,111,106,80,41}, 70), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{86,38,6,-28,-59,-46,-69,-103}, 36), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{25,52,-55,-16,-113,-95,94,110,11,45,-47,-8,-108,-96,64,102,7,44,-59,-37}, 82);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{109,48,30,-27,-107,-65,-106,107,17,56,14,-3,-115,-66,-114,107,74,32,2,-30,-123,-83,-105,113,1,45,62,6,-12,-47,-82,-105,57,92,50,0,-4,-41,-74,-46,125,89,34,7,-7,-116,-29}, 57) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{101,0,-26,-44,-88,-125,-102,109,20,114}, 69);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{76,43,4,-19,-8,-81,-127}, 43), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{38,10,-23,-53,-76,-121,101,127,88,63,16,-7,-56}, 71));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{70,42,9}, 39).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-49,-12,-116,-117,-73,66,123,26,55,-36,-25,-109,-65,70,117,17,62,-44,-12}, 130);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{91,87,53,27,-7,-37,-10,-46,85,95,62,81,-41,-50,-93,-120,127,12,106,2,-19,-34,-75,-59,101,81,39,65,-28,-10,-51,-68,-98,119,95,61,86,-73,-7,-69,-104,106,18,33,21,-3,-125,-67,-98,100,78,60,11,-13,-122,-82,-127,122,81,97,1,13,-5,-99,-86,-102,118,80,60,89}, 28);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{43,-54,-25,-116,-73,74,111,22,41,-62,-10,-126,-88}, 108);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-37,-58,-92,-97,43,65,44,17,-89,-49,-74,-60,101,77,51,64,88}, 143) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-81,-117,-26,-117,107,87,98,70}, 136) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{122,82}, 93);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-7,-55,-87,-101,109,81,56,24,-54,-48,-78,-117,98}, 157), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-49,-79,-104,110,84,32,23,-36,-61,-75}, 170), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-14,-38,-96,-126,100,112,60,8,-24,-50,-81,-124,109,67,25,4,-16}, 148), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{97,12,49,-40,-29,-99,-76,74,112,4,36}, 42);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-11,-88,-74,-115,61,80,50,25,-4,-42,-92,-109,53,95,54,11,-79,-40,-82,-99,45,77,39,24,-20,-55,-93,-97,37,65,59,18,-24,-46,-38,-70,-45}, 161);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{45,8,-27,-62,-103,-119,109,64,39,15,-13,-6,-51}, 74));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{118,74,33,25,-3,-53,-66,-77,106,94}, 19), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{52,19,-4,-43,-112,-121,105}, 83), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-22,-42,-67,-123,121,79,58,55,-26,-46}, 143), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{8,-2,-40,-88,-100,110,73,43,59,-25,-61,-72,-109}, 108), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-5,-54,-73}, 144), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{105,95,61,29,-14,-37,-80,-112,76,83,37}, 27), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{59,26,-20,-34,-96,-112}, 90), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{105,16,-9,-58,-80,-110,47}, 70) + uid + com.pp.gossiphub.Guard.d(new byte[]{-109,-68,-101,116,93,8,26,-4,-41,-74,-100,98,85,60,65}, 188) + licGame + com.pp.gossiphub.Guard.d(new byte[]{114,17,-23,-42,-74}, 92), tok), com.pp.gossiphub.Guard.d(new byte[]{127,27,57}, 47), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-85,123,70,37,0,-83}, 213))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-56,-4,-100,-78,83,120,11,53,-45,-8,-100}, 154);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{-59,-61,-88,-116,-102,122,29,40,20,-70,-40,-69,-125,127,67,53,7,-9,-111,-73,-114,99,72,108,4,-28,-119,-87,-124,101,74,49,13,-10,-113}, 131));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{35,3,-13,-51,-96,-121,94,73,91}, 71), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-117,101}, 195), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{90,51,28,-11,-41}, 63), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{45,10,-25,-52,-88}, 72), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-29,-43,-85,-117,104,65,46,14,-42,-55,-77}, 145), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{18,-11,-64,-96,-68,102,68,54,54,29,-8,-49}, 103), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-2,-39,-84,-116,88,69,42,17,-19,-42}, 139), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-70,-105,109,107,55,23,-25,-39,-84,-117,126}, 215), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{36,16,-16,-42,-73,-100,117,75}, 86), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{26,-30,-62,-96,-127,110,71,37,63,29,-25}, 104), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-23,-33,-67,-99,114,91,48,16,-52,-41,-68,-111,102,66}, 155), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-74,-101,112,84}, 188), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-44,-96,-128,102,71,44,5,27,-63,-39,-71,-115,115,90,61}, 166), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-48,-74,-105,124,85,43,49,-20,-40}, 118), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{35,13,-15,-47,-75,-65,-115,123,89,57,30,-9,-36,-68,-88,119,65}, 69), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{16,-20,-61,-69,-125,117,92,17,12,-8}, 117), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{59,95,59,18,-11,-63,-67,-120,127,4}, 20) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{127,26,-4,-63,-93}, 81), tok), com.pp.gossiphub.Guard.d(new byte[]{31,47,-39,-17,-125}, 79), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{66,32,-10,-55,-88,-117,56}, 96))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{121,15,45,-51,-30,-117,-70,66,98,11,45}, 43);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{13,11,-32,-60,-94,-126,37,80,44,66,-20,-63,-51,-75,-35,119,94,35,89,-22,-46,-78,-112,113,94,55,21,-66}, 75));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{124,7,-30,-43,-67,-99,34}, 83) + uid + com.pp.gossiphub.Guard.d(new byte[]{-103,-68,-122,123,93}, 183), tok), com.pp.gossiphub.Guard.d(new byte[]{-62,-31,-105}, 133), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-24,-63,-86,-125,101}, 141), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-61,-32}, 140);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{118,18,34,-54,-15,-127,-96}, 56);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{42,-16,-36,-66,-105,127,25,44,24,-74,-57,-79,-105,119,84,61,79,-27,-56,-75,-59,42,106,32,2,-27,-50,-28,-118,108,85,37,45,16,-8,-56,-5,-103,118,86,57,19,-10,-64,-70,-99,127,30}, 127);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{59,19,-10,-59,-67}, 89), com.pp.gossiphub.Guard.d(new byte[]{67,-93,-121,-28,-40,57,28,126,89,-70,-97}, 115));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-29,-51,-84,-117,109}, 141), com.pp.gossiphub.Guard.d(new byte[]{21,117,85,-74,-106,-9,-18,-52,47,12,109}, 37));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{2,-32,-51,-90,-119,127}, 112), com.pp.gossiphub.Guard.d(new byte[]{-108,-14,-44,53,23,8,111,79,-82,-117,-20}, 164));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{49,12,-29,-58,-90,-50,60,29,55,25,-3,-53,-66,-104,100,88,44,70,-32,-55,-86,-125,111,71,32,16,22,-19,-109,-65,-108,119,22,46,70,-71,-59,-90,-100,120,84,51,27,-3,-126,-68,-101,103,70,44,86,-87,-63,-91,-105,99,67,33,44,27,-18,-109,-13,-98,124,94,54,3,-7,-64,-6,-35,117,95,44,27,-32,-55,-91,-98,122,7,36,9,-21,-62,-86,-123,46,65,79,46}, 89), com.pp.gossiphub.Guard.d(new byte[]{45,-52,-4}, 106), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-35,-77,-100,116,83,37}, 187));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{-18,-64,-85,-102,96}, 140), com.pp.gossiphub.Guard.d(new byte[]{-6,-46,-75,-112,116}, 148), com.pp.gossiphub.Guard.d(new byte[]{0,-2,-45,-92,-117,121}, 114)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{34,4,-3,-57,-93,-117,93,75,37,29,-30}, 81), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{26,-1}, 117), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{82,36,7,-5,-63}, 55), com.pp.gossiphub.Guard.d(new byte[]{-47,-39,-94,-112,115,65,59,5,-23,-113,-72,-120,126,66,44,0,-21,-58,-78,-116,107,77,98,7,-31,-10,-46,-72,-104,53}, 152));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{22,-11,-5,-81,-118,113,127,83,55,30}, 102), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{77,40,9,-42,-35,-82,-126}, 44), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-2,-41,-72,-111,123}, 155), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{100,89,43}, 17), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-8,-34,-84,-112,123,82,9,28,-16}, 156), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{11,-22,-57,-84,-73,110,66}, 108), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{122,72,46,26,-18,-48,-73,-103,73,81,53,10,-31}, 30), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-116,124,79,41,1}, 202), method == null ? com.pp.gossiphub.Guard.d(new byte[]{119,127,50,1,-7}, 21) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{6,-29,-56,-112,-121,105}, 114), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-67,-128,103,66,34,74,-96,-127,-67,-100,38,71,38,12,-86,-57,-80,-112,108,15,48,21,26,-19,-55,-14,-108,116,75,61,25,-14,-48,-90,-35,113,94,61,64,-17,-35,-91,-60,102,65,56,72,-28,-48,-67,-50,105,68,57}, 213), com.pp.gossiphub.Guard.d(new byte[]{79,113,14,40}, 31), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{3,-32}, 108), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{66,52,23,-21,-47}, 39), com.pp.gossiphub.Guard.d(new byte[]{1,9,-16,-60,-88,-118,102,1,51,58,12,-21,-39,-87,-38,107,93,36,6,-6,-38,-96,-105,63}, 72));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-93,-128}, 204), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{78,56,27,-25,-43}, 43), com.pp.gossiphub.Guard.d(new byte[]{-26,-68,-112,114,67,43,77,-8,-60,-22,-101,109,70,37,13,-92,-45,-93,-104,109,122,80,41,92,-4,-37,-83,-99,96,87,44,84,-32,-41,-93,-122,106,92,99,76,-37,-58,-84,-119,116,67,101,16,-15,-37,-31,-127,-104,127,84,50,85}, 179));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
