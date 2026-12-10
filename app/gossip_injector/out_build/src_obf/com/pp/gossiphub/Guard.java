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
    private static final byte XOR_MASK = (byte) 96;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-82,-76,14,-86,49,-24,63,61,-117,-55,-8,117,40,68,-71,-7,-21,126,-115,-104,94,67,-105,88,91,-116,-36,65,-100,86,36,17};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{83,12,63,-40,-127,108,-6,15,14,26,117,-125,-90,111,76,56,88,-22,-114,3,-66,88,-116,-57,94,108,117,44,111,7,23,-29};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{-76,-5,-115,-34,-125,127,46,63,-75,-80,-1,98,57,-38,-58,1,-36,39,104,-65,-125,46,85,1,54,-51,65,-43,58,-117,3,-51};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{3,8,3,91,12,-13,-92,-10,-9,-20,-43,-60,-60,-45,-73,-85,-2,-74,-70,-120,-123,-99};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-104,-78,69,120,17,92,109,-118,-48,40,125,-96,75,-91,-14,24,27,75,109,-20,-71,-75,-45,-126};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{77,117,29,86,-88,-116,-18}, 30)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{20,26,-9,-64,-66,-103,107,99,44,2,-30,-52,-84,-101,115,8,61,9,-17}, 85));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-37,-83,-108,105,80,54,0,-25,-46,-18,-66,-116,110,95}, 169));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{72,75,42,13,-78,-53,-88,-106,96,78,30,26,-25,-57}, 32));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{121,68,59,30,-2,-126,-69,-104,102,80,62,46,-22,-41,-73}, 17));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-100,-89,70,97,15,63,-36,-30,-108,-78}, 212));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{27,38,-59,-32,-100,-79,93,126,4,50,-48}, 83));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{-118,-24,-50,54,7,120,69,-70,-126}, 187), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{124,82,120,7,-5,-47,-92,-33,113,65,42,31,-29,-62,-82,-57,112,87,41,22,-31,-57,-20,-71,112,112,77,56,24,-39,-56,-80,-100,112,83}, 24),
                com.pp.gossiphub.Guard.d(new byte[]{-25,-57,-17,-110,-112,124,75,114,26,-12,-35,-86,-104,127,81,122,11,-30,-34,-93,-118,106,3,20,27,-27,-38,-83,-125,78,64,40,19,-25,-45,-77}, 131),
                com.pp.gossiphub.Guard.d(new byte[]{-95,-114,109,49,77,60,9,-23,-45,-78,-42,100,67,55,7,-25,-64,-80,-124,106,0,0,63}, 194),
                com.pp.gossiphub.Guard.d(new byte[]{-70,-99,63,87,38,26,-27,-39,-87,-60,101,91,55,9,-10,-63,-89,-52,109,83,79,58,83,-1,-44,-88,-100,54,122,55,28,-6}, 211),
                com.pp.gossiphub.Guard.d(new byte[]{-92,-119,104,10,48,21,-24,-58,-53,-16,-114,125,85,62,17,-9,-40,-67,-37,71,82,60,21,-40,-64,-95,-122}, 199),
                com.pp.gossiphub.Guard.d(new byte[]{-11,-49,-49,-16,-98,125,85,35,16,-3,-103,-90,-100,122,86,124,33,-7,-63,-85}, 129)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{86,-24,-59,-71,-106,59,64,55,29,-10,-128,-67,-103,109,95,63,26}, 121)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-60,-35,-81,-114,105,89,26,0,-20,-99}, 144))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{22,19,-31,-4,-37,-81,-84,114,94,99}, 66).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-21,-109,112,78,35,112,13,-8,-48,-67,-43,116,89,39,5}, 196)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{47,26,-18,-62,-92}, 73))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{79,50,11,-88,-50,-80,-49,109,79,80,46}, 40))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{25,-16,-16,-51,-72,-104}, 97))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-36,-68,-98,98,95,46,14}, 176))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{3,-31,-36,-77,-115,114,69,91}, 102))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-91,-127,101,85,48,6,-16,-42,-77,-127,-117,123}, 201))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-42,-80,-102,100,87,59,16,-5,-35,-66,-101}, 186))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{54,16,-6,-57,-65,-101,113}, 90))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-24,-120,-67,55,1}, 189));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{72,59,20,-29,-47,-73,-52,116,15,36,62,10}, 41));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{57,-33,-20,-28,-48}, 108)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{77,34,2,-19,-61,-82,-58,109,85,42,10}, 46));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{98,24,46,-93,-97,-7,-35}, 49));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{53,43,-40,-112,-28}, 96)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-1,-125,-85,36,26,114,80}, 172));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{61,-50,-19,-79}, 112).getBytes(com.pp.gossiphub.Guard.d(new byte[]{9,47,-36,-108,-32}, 92)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{27,31,-16,-45,-100,-90,76,30,126,92}, 83));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{-56,-14,-33,-66,-81,83,123,107,77,-95}, 128)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-31,-6,-115,-46,95,121,25,86,-56,-4,-107,-90,33,99,51,21,-12,-58,-96,-118}, 160));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{-47,-22,-99}, 144)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{46,-50,-1,-11,-49}, 123));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{60,71,-20,-58,-78}, 74))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{18,50,-61,-119,-5}, 71));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{81,62,30,-23,-57,-86,-62,97,89,38,6}, 50));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{25,63,-52,-124,-16}, 76)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{115,69,38,2,-23,-13,-94,-114}, 17), "");
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{57,5,-31,-57,-89,-112,104}, 76);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{38,-59,-8,-101,-94,35,76}, 118) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{32,-64,-11,-1,-55}, 117)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-42,-15,-120,-38}, 154));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-88,-100,-7,-78}, 141), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{32,-61,-6,-28,-40,55,22,117,84,-77,-110,-15,-48,-49,46,13,108,75,-86,-119}, 108);
        }
    }

    private static String computeAccountSeal(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (!verify(ctx) || sLiveCertSha == null) return "";
        try {
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-9,-117,-93,44,18,10,104}, 164));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-36,-21,-116,-96,84,124,123,20}, 143).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-64,-32,-107,-33,41}, 149)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-24,-120,-67,55,1}, 189)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{124,7,62,-15}, 48) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{56,-30,-49,-82,-65,67,107,123,93,-79}, 112));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{-115,-119,98,65,18,40,62,-84,-120,-22}, 197)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{34,-62,-13,-7,-53}, 119)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{8,124,89,-14}, 45), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-28,-61,-115,-99,120,95,17,1,-27,-56}, 148), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{117,80,49,46,-11,-62,-81,-124,96}, 20), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{94,61,30,-61,-50,-77,-99}, 63), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{89,60}, 34) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-37,-70,-101,72,87,57,24,-4,-59,-114,-126,106,93,40,24}, 186), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-98,67,92,59,20,-3,-24,-70,-100,119,86,60,2,-11,-36,-111,-121,127,68,36}, 191), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{22,-11,-42,-117,-128,119,80,60}, 119), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{98,69}, 25) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{44,11,-59,-43,-80,-121,73,89,61,16}, 92), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-118,87,66,43,4,-19,-49}, 171), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-73,-84,103,88,52}, 150), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-118,87,64,39,8,-31,-4,-82,-120,99,122,80,46,25,-24,-27,-77,-117,120,88}, 171), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-93,-126,99,64,95,49,16,-12,-51,-122,-118,114,69,48,0}, 194), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,102,81,50,30}, 153), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-110,-128,99,90,22,4,-18,-59}, 143), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-51,-110,-119,102,75,32,4}, 112), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-68,-95,104,85,63}, 161), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,114,85,62,23,-50,-36,-90,-115,104,66,56,15,-6,-9,-83,-107,106,74}, 153), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{0,-29,-4,-31,-68,-112,119,85,46,39,-27,-45,-90,-111,103}, 97), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{93,56,25,-58,-53,-78,-105,121}, 60), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-106,-74,71,13,7}, 195));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-20,-116,-79,59,13}, 185));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-8,-37,-76,-87,112,89,50,27,-3}, 153))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-9,-42,-73,-84,103,88,52}, 150))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-33,-66,-97,68,84,56,21,-14}, 190))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-11,-48,-79,-82,121,75,17,25,-29,-64,-81,-121}, 148))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-25,-58,-89,-68,112,68,38,45,27,-18,-44,-124,-114,118,83,50,24}, 134))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-65,-92,110,86,51,18,-8,-22,-79,-117,98}, 158))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-126,101,78,39,62,-20,-10,-35,-72,-110,104,95,42,39,-3,-59,-70,-102}, 105))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-71,-108,117,106,53,31,-2,-34,-89,-80,124,72,63,14,-2}, 216))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-34,-125,-120,127,88,52}, 127))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-93,-121,110,73,37,25,-20,-9,-84,-125,124}, 207))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{80,32,22,-22,-60,-88,-123,-101,65,92,40}, 38))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{87,54,58,-24,-53,-78,-66,108,118,93}, 39), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{17,-20,-51,-110,-117,106,71,44,55,-21,-49,-90,-127,109,81,36,19,32,-12,-50,-77,-107}, 112), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{47,14,-8,-62,-68,-116}, 78), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-11,-41,-66,-124,126,78,57,54,-23,-45}, 144), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-21,-54,-122,-108,127,70,10,24,-6,-47}, 155), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-86,-119,106,119,32,7,-24,-63,-100,-114,104,67,90,48,14,-7,-56,-123,-109,107,88,56}, 203), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-88,-117,115,79,51,1}, 201), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{50,14,-27,-35,-95,-105,98,111,46,26}, 87), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{1,47,13,-27,-60,-84,-116,88,66,32,18,-22,-63,-92,-109,-48}, 46) + devId + com.pp.gossiphub.Guard.d(new byte[]{-10,-99,101,90,58}, 216), tok), com.pp.gossiphub.Guard.d(new byte[]{-4,-97,-83}, 187), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-19,-79,101,88,63,26,-85}, 207))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-76,-108,122,93,55,21}, 214), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-72,-116,105,84,41,11}, 202), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{11,22,-12,-49,-5,-98,124,78,62,21,-16,-108,-70,-127,49,64,42,28,-32,-51,-91,-113,103,92,43,31,-91,-58,-94,-116,111,69,91,126,31,-27,-101,-101,-99,117,94,56,91}, 95) : (com.pp.gossiphub.Guard.d(new byte[]{-61,-61,-77,-115,96,71,97,34,30,-16,-45,-71,-97,32,25}, 135) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{68,114,6,50,-40}, 20).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{118,10,55,-41}, 38));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{57,-83,-41,-22,-119,-84,54,119,60,12,-1,-39,-79,-39,92,68,52,2,-3,-57,-87,-119}, 97), com.pp.gossiphub.Guard.d(new byte[]{19,35,-43,-29,-9}, 67));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{110,45,14,-23,-37,-66}, 47), com.pp.gossiphub.Guard.d(new byte[]{-33,-83,-116,119,83,58,25,-29,-33,-70,-102,60,88,34,31,-31}, 190));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{29,20,-29,-41,-23,-94,101,68,46,43}, 72), com.pp.gossiphub.Guard.d(new byte[]{67,98,29,56,-33,-125,-114,-128,98,79,39,28,-88,-105,-21,-44}, 19));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{115,32,0,-7,-55,-91,-98,36,124,62,22,-32}, 48), com.pp.gossiphub.Guard.d(new byte[]{78,62,29,-32,-62,-87,-120,124,78,41,11,-85,-55,-79,-114,110,36,30,62,20,-6,-56,-86,-99,99,11,0,32,-43,-97,-23}, 47));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{109,3,48,-72,-116}, 56)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{48,72,-42,-64,-77,-110,117,6,121}, 75) + code + com.pp.gossiphub.Guard.d(new byte[]{-97,-16,-108,98,93,33,31,-82,-111,-24,-95,92,115,22,69}, 179) + code + com.pp.gossiphub.Guard.d(new byte[]{12,48}, 46);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{14,46,-33,-107,-17}, 91)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-122,-100,-118,117,84,79,124}, 164))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{42,82,-48,-58,-71,-104,123,8,115}, 81) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{28,-28,-36,-93}, 114).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-93,-115}, 202))) g.put(com.pp.gossiphub.Guard.d(new byte[]{54,26}, 95), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{90,47,13,-16,-118}, 59) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{-36,-4,-127,-53,61}, 137));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-27,-19,-52,-78,-114}, 128))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{37,45,12,-14,-50}, 64));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{37,2,-11,-42,-91,-124,103}, 72), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-70,87,124,24,44,-41,-23,-103,-68,90,126}, 216))) return com.pp.gossiphub.Guard.d(new byte[]{117,34,15,-28,-64,-21,-117,101,90,34,7,-31,-35,-29,-121,121,73,76,42,14,-78,-101,-119,-114,113,67,53,29,-76,-57,-67,-47,67,70,41,3,-84,-30,-92,-57}, 48);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{40,-63,-22,-125,-91,87,105,9,49,-37,-27,-115,-76,78,91}, 109)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{123,31,38,-50,-30,-124,-88,84,102,6,47,-50,-24,-102,-89,81,103,5,37,49,-54,-12,-99,-73,73}, 50)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-63,-23,-112,-92,72,106,6,62,-48,-34,-19,-114,-85,84,104,29}, 136))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{59,-1,-58,-82,-126,100,72,107,15,-28,-55,-82,-118,37,75,49,66,-15,-63,-52,-83,-118,115,73,62,87}, 114);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{126,13,38,-51,-6,-108,-94,81,114,23,16,44,-39}, 41))) return com.pp.gossiphub.Guard.d(new byte[]{-32,-82,-99,126,91,36,24,-19,-120,-86,-109,118,80,99,0,-28,-128,-34,-86,-35,112,94,59,10,-20,-105,-32,-43,119,91,51,3,-15,-52,-70,-120,126,88,100}, 176);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{92,122,5,51,-35,-7,-117,-79,72,97,10,35,-59}, 21))) return com.pp.gossiphub.Guard.d(new byte[]{124,39,15,-24,-37,-94,-58,96,74,55,7,-13,-128,-34,-2,-117,125,87,51,29,-72,-46,-69,-108,125,95,114,16,-12,-53,-68,-120,127,88,100}, 44);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{15,53,-42,-25,-102,-73,91,109,12,51,-59,-28,-118,-93,93,120,24}, 91))) return com.pp.gossiphub.Guard.d(new byte[]{-43,-49,-48,-2,-112,125,85,35,89,-7,-61,-94,-112,121,67,38,2,-66,-113,-103,-116,101,95,106,8,-88,-54,-81,-117,113,87,39,65,-31,-15,-38,-3,-120,105,67,121,25,-16,-41,-68,-102,61}, 129);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{111,91,47,17,-14,-55,-86,-111,120,88,117,16,-10,-36,-72,-107,107}, 31))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{44,-32,-38,-94,-124,100,87,38,66,-45,-12,-5,-100,-35,108,94,40,20,-15,-60,-91,-100,123,93,114,21,-11,-63,-89,-120,104,5,106,57,-3,-59,-86,-116,119,75,98,49,-48,-65,-14,-107,-84,59,104,13,60,-43,-106,-89,-127,127,87,34,80,-26,-64,-19,-86,98,88,44,10,-26,-43,-96,-60,64,77,47,19,16,-14,-40,-14}, 106);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{-39,-7,-117,-88,92,123,22,34,-48,-16}, 157);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-109,-106,97,3,35,2,-29,-16,-53,-77,-120,59,86,54,31,-2,-40,-11,-46,51,64,52,20,-22,-53,-96,-62}, 198);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{12,-31,-10,-48,-87,-103,117,91,55,27,-14,-23,-72,-101,119,87}, 97), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{42,7,-20,-54,-73,-121,111,65,81,61,24,-61,-42,-65,-118,107,86,49,16}, 71), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{33,15,-18,-99,-75,-120,58,90,45,5,-28,-48,-70,-121,126,72,112,26,-32,-55,-87,-103,42,68,41,14,-24,-47,-95,-115,99,79,35,58,80,-67,-20,-73,-97,120,75,50,86,-31,-58,-86,-46,112,87,46,7,-29,-116,-72,-126,102,90,51,10,-4,-118}, 96);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{80,125,18,52,-51}, 29), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{91,55,1,-15,-64,-90,-82,102,74,60,30,-27,-60,-92,-74,107,72,34,0}, 55), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-2,-37,-65,-81,125,75,60,25,-30,-40,-84,-116,88,80,32,22,-16,-53,-82,-114,-96,125,82,56,30}, 147), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{75,50,63,25,-15,-49,-65,-98,69,76,40,19,-9,-63,-79}, 34), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-94,-106,100,83,75,1,31,-23,-46,-74,-99,71,94,50}, 164), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{115,95,41,25,-24,-50,-122,-114,114,68,38,29,-4,-36,-114,-98,110,67,40}, 31), com.pp.gossiphub.Guard.d(new byte[]{-110,-111,-18}, 160)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-70,-126,106,64,37,16,-25,-2,-82,-80,-118,120,79}, 200), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{83,57,2,-6,-33,-67,-112,116,112,59,31,-32}, 55), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-38,-2,-119,-83,95,111}, 143), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{76,-93,-24,-68,-127,107,66,101}, 108) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{39,15,-31,-3,-46,-72,-104}, 66), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{13,22,-16,-30,-86,-98,104,74,49,24,-8,-22,-73,-100,118,84}, 96), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{105,85,47,22,-4}, 29), com.pp.gossiphub.Guard.d(new byte[]{-111,-108,121,86}, 214));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{63,-39,-20,-122,-78,64}, 106), title + com.pp.gossiphub.Guard.d(new byte[]{25,42,18,-25,-64,-67,-127,119,66,112,45,-5,-60,-96,-113,42}, 57) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{62,21,-55,-47,-74}, 88), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-125,-84,-117,100,77,52,72,-17,-41,-84,-116}, 172), tok), com.pp.gossiphub.Guard.d(new byte[]{13,44,-36}, 74), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-25,-122,118,85,27,22,-14,-59,-95,-85,-101,51,86,40,21,-9}, 200), tok), com.pp.gossiphub.Guard.d(new byte[]{2,33,-41}, 69), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{116,81}, 27), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-7,-36,-79,-98,105}, 158), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{4,26,12,-9,-42,-79,-62}, 38))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-22,-38,-71,-73,114,86,33,5,-9,-57}, 139), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{49,31,-2,-14,-71,-101,110,72,60,2}, 80))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{39,62,19,-8,-49}, 64));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-27,-60,-116,-98,121,64,16,2,-28,-49}, 149), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{59,26,-5,-24,-65,-111,75,71,61,26,-11,-63}, 90), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-25,-58,-89,-68,112,68,38,45,27,-18,-44,-124,-114,118,83,50,24}, 134), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{24,-5,-44,-119,-127,123,88,55,31,-49,-54,-74,-99}, 121), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{20,-13,-17,-69,-127,102}, 114), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-89,-126,-96,117,88,37}, 193), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-11,-61,-79,-127,122,114,56,18,-6,-52}, 146), com.pp.gossiphub.Guard.d(new byte[]{-43,-93,-125,118,70,49,9,-33,-21,-47,-74,-103,117}, 167));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{50,58,24,-17,-39,-88,-110,70,76,56,29,-16,-38}, 64), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{110,27,-22,-41,-16}, 81) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{76,116,9,45}, 28), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-59,-97,-85,-111,118,89,53}, 130), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-64,-76,-106,125,75,62,4,-44,-34,-90,-125,98,72}, 178), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{36,24,15,-9,-49,-71,-120,69,80,54}, 65), com.pp.gossiphub.Guard.d(new byte[]{13,107,76,-85}, 62))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-1,-34,-65,-92,115,93,7,3,-7,-34,-79,-99}, 158), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-71,-108,117,106,38,22,-12,-61,-75,-100,102,114,56,4,-31,-52,-90}, 216), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{46,13,-18,-13,-65,-123,98,77,41,57,-32,-36,-77}, 79), now + expIn)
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
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{90,51,28,-11,-41}, 63), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-5,-60,-88}, 142), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{58,20,-17,-53,-74,-104,97,104,56,20,-7,-42}, 94), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-52,-94,-103,101,78,22,12,-30,-48,-84,-121,102,125,40,4}, 174), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{36,8,-17,-51,-74,-65,-115,123,78,57,15}, 69), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-111,126,101,53,17,-12,-45,-69,-121,118,65}, 190));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-33,-74,-101,112,107,58,22}, 184), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{20,-5,-60}, 127), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{52,8,-1,-57,-65,-119,120,117,40,28}, 81), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-94,-112,118,66,54,8,-17,-15,-31,-71,-99,98,73}, 198), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{89,52,2,-4,-62,-74}, 56), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-6,-109,114,95,52,3,-95,-60,-66,-125,101}, 213), tok), com.pp.gossiphub.Guard.d(new byte[]{-43,-12,-124}, 146), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{66,-19,-37,-70,-74,125,87,34,4,-16,-58,-20,-117,115,112,80}, 109), tok), com.pp.gossiphub.Guard.d(new byte[]{-7,-104,-88}, 190), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-127,-107,104,79,42,91}, 191))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{69,39,15,-24,-50,-32,-86,-104,112,94,61,11,-7,-38}, 36), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{100,19,54,-53,-11,-109,-72,92}, 55);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-19,-83,-106,100,71,77,55,9,-27,-101,-86,-117,119,67,51,22,-32,-38,-67,-97,48,91,60,4,-21,-52,-81,-101,109,67,104}, 164);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{45,-37,-20,-108,-93,73,115,21,58,-34}, 123);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-63,-44,-77,-102,124,68,56,18,-86,-33,-87,-110,106,81,100,15,-19,-62,-85,-70,-102,51}, 146);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-50,-91,-71,100,81,55,10}, 168), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-18,-69,-118,119}, 115), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{60,27,-57,-45,-76}, 90), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{29,59,-37,-28,-97,-85,74}, 94);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{121,55,15,-7,-39,-69,-118,125,23,53,26,-6,-43,-69,-106,101,93,47,25,-27,-60,-92,-55,101,78,53,22,-19,-51,-91,-49}, 63);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{1,-8,-41,-95,-101,125}, 114).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{-22,-123,96,65,46,21,17,-22,-50,-26,-120,115,94,54,34,-26,-118,-65,-106,107,12}, 197) : com.pp.gossiphub.Guard.d(new byte[]{-76,-37,-70,-101,120,67,59,0,-32,-120,-94,-103,104,64,4,2,-36,-61,-67,-128,87,71,54,23,-12,-51,-77,-124,-64,117,88,37,70}, 155);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{13,-22,-57,-84,-120}, 104), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{51,3,-14,-45,-56,-79,-113,120}, 67), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-17,-39,-81,-113,107,86,4,19,-10,-63,-95,-105,69,95,36,11,-29}, 157), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{11,53,-54,-20}, 91), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-21,-55,-90,-123,111,107,37}, 135), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-92,-117,-111,118,89,53}, 161), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{40,28,-2,-59,-77,-122,124,103,61,26,-11,-63}, 90), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{93,47,6,-4,-58,-74,-127,88,94}, 56), com.pp.gossiphub.Guard.d(new byte[]{-111,-9,-48,-49}, 162))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{39,-48,-16,-117,-67,68,114,109}, 102);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{-5,-84,-116,127,83,59,0,-6,-47,-80,-124,102,65,35,76,-19,-53,-96,-124,98,66,107}, 186));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-6,-41,-68,-104}, 120), cleanEmail).toLowerCase(Locale.US);
            out.displayName = cleanName;
            out.idToken = idTok;
            out.refreshToken = refTok;
            out.tokenExpiresAt = nowSec + expIn;
            out.serverTime = nowSec;

            String devBanErr = checkDeviceBanReason(fbDb, devId, idTok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{13,45,-47,-17,-122,-95,92,96,0,46,49,-37,-7}, 73);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-125,-66,-103,108,90,52,73}, 172) + uid + com.pp.gossiphub.Guard.d(new byte[]{-121,-94,-108,105,75}, 169), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{11,46,-34}, 76), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{102,60,-22,-43,-76,-81,-36}, 68))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-33,-8,-113,-88,86,109,21,52}, 141);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{-124,-98,110,76,33,9,-85,-34,-90,-56,102,69,38,1,-16,-47,-31,-107,-116,123,79,124,31,-5,-51,-71,-107,119,70,49,93}, 209));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{91,33,31,-2}, 53).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{48,13,-25}, 69), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{75,32,13,-30,-58}, 46), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{13,-31,-44,-74,-119,101,90,29,15,-31,-14,-37}, 105), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{52,26,-31,-35,-74,-82,116,74,56,4,-17,-50,-107,-128,108}, 86), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{121,89,45,19,-6,-35,-120,-101,122,80,54,30}, 29), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{21,-29,-62,-114,-122,106,92,62,5,-28,-60}, 116), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{1,28,-22,-44,-86,-98}, 96), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-9,-43,-67,-100,116,84}, 149), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{13,-17,-61,-109,-103,111,72,59,8,-24}, 111), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{72,36,11,-23,-46,-101,-111,103,82,37,43}, 41), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-53,-75,-125,100,80,38,6,-34,-63,-53}, 168), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{125,81,60,26,-46,-64,-92,-115,96,70}, 17), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{127,86,59,16,-53,-33,-69,-110,117,65,61,8,-1}, 24), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-16,-22,-118}, 160), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{89,-59,-47,-84,-125,102,23}, 123))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{126,31,46,-53,-9,-112,-76,76,112,6,61,-60,-14,-19}, 44);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{91,93,50,22,-4,-36,-9,-126,122,20,32,19,-25,-43,-17,-118,104,90,34,9,-20,-120,-91,-113,107,64,42,12,-26,-114}, 29));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-104,98,92,44}, 174), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-51,-81,-125,98,78,46}, 175), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-69,-105,71,69,51,20,-25,-36,-68}, 187), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{101,0,33,-50,-11,-15,-118,-94,94,122,20,55,-35,-13}, 36);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{103,58,24,-29,-113,-81,-114,111,68,63,7,-4,-121,-82,-124,119,3,32,4,-27,-15,-98,-65,-99,117,84,60,28,-72,-46,-68,-121,114,80,61,21,-21,-114,-81,-107,43,107,45,5,-18,-56,-21}, 51) : (com.pp.gossiphub.Guard.d(new byte[]{-103,-108,117,90,33,29,-26,-111,-110,-114,96,67,41,15,-80,-119}, 216) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{3,-17,-22,-48,-71,-93,127,95,47,17,-12,-45,-118,-99,119}, 97), "").trim();
                if (!boundId.isEmpty() && !boundId.equals(devId)) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{61,29,-31,-33,-74,-111,76,95,62,20,-22,-62}, 89), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{113,12,45,-62,-7,-123,-66,86,108,2,48,-52,-25,-122,-67,77,111,124,21,56,-40}, 48);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{52,-9,-48,-67,-124,126,91,110,1,-29,-56,-95,-116,108,7,50,10,-92,-62,-84,-114,116,119,91,47,92,-1,-33,-81,-111,116,83,117,92}, 117) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{-96,-122,-25,-85,112,72,55,11,-84,-60,-38,-88,-108,127,94,122,21,-9,-48,-65,-101,52,90,33,81,-2,-64,-70,-51,109,71,38,6,-1,-62,-94,-53,36,96,45,15,-12,-2,-35,-87,-36,122,94,52,17,-7,-106,-95,-101,51,71,63,18,-26,-64,-87,-62}, 137);
                    return out;
                }
                if (boundId.isEmpty()) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{11,54,17,-28,-46,-52,-15}, 36) + uid + com.pp.gossiphub.Guard.d(new byte[]{-95,-49,-93,-98,100,77,23,3,-29,-45,-83,-128,103,126,41,59,80,-9,-49,-76,-108}, 142), idTok), com.pp.gossiphub.Guard.d(new byte[]{-4,-98,-66}, 172), "\"" + devId + "\"");
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{100,31,-6,-51,-75,-107,42}, 75) + uid + com.pp.gossiphub.Guard.d(new byte[]{-68,-42,-76,-122,102,77,40,51,-26,-59,-83,-115,107,8,47,23,-20,-52}, 147), idTok), com.pp.gossiphub.Guard.d(new byte[]{-18,-120,-88}, 190), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{80,-21,-50,-71,-119,105,22}, 127) + uid + com.pp.gossiphub.Guard.d(new byte[]{104,7,-11,-44,-100,-108,100,82,76,55,18,-14,-107,-80,-118,119,89}, 71), idTok), com.pp.gossiphub.Guard.d(new byte[]{45,-55,-17}, 125), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-30,-103,120,79,59,27,-88}, 205) + uid + com.pp.gossiphub.Guard.d(new byte[]{-97,-93,-113,126,88,20,6,-26,-49,-82,-120,43,78,48,13,-17}, 176), idTok), com.pp.gossiphub.Guard.d(new byte[]{-19,-119,-81}, 189), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{58,65,32,23,-29,-61,-32}, 21) + uid + com.pp.gossiphub.Guard.d(new byte[]{9,32,9,-30,-53,-83,-50,-107,109,82,50}, 38), idTok), com.pp.gossiphub.Guard.d(new byte[]{6,32,-64}, 86), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-99,-70}, 210);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-125,-87,95,117,12,58,-43}, 205);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-49,-41,-71,-107,122,80,116,7,-3,-111,-77,-128,96,67,41,8,-2,-119,-68,-120,38,99,45,17,-25,-61,-95,-84,-101,51,28,24,18,-4,-37,-68,-42,124,90,39,23,-29,-34,-86,-102,45,79,36,4,-25,-51,-92,-110,108,75,45,76}, 154);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-68,-128,105,68,34}, 208), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{76,55,26,-14,-50,-86}, 63), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-41,-26,-127,-66,70,94,119,17}, 132);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-43,-43,-82,-100,127,69,63,1,-19,-109,-94,-125,127,91,43,14,-8,-62,-91,-121,40,83,52,12,-29,-60,-89,-109,101,123,16}, 156);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{10,58,-49,-11,-116,-88,80,116,29,63}, 92);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-103,-116,107,82,52,12,-16,-38,-30,-105,97,106,82,41,92,-9,-43,-70,-109,114,82,123}, 202);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{17,-12,-22,-80,-111}, 119), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{72,39,41,-7,-36,-93,-83,125,89,44}, 56), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{23,-10,-41,-116,-121,120,84}, 118), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{16,50,-56,-28,-106,-74,95,112,19,49,-53,-6,-100}, 94);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-35,-64,-82,-117,122,77,103,21,-20,-61,-83,-62,104,78,31,63,26,-3,-46,-76,-41}, 141);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{78,-11,-20,-37,-81,-113,52}, 97) + uid + com.pp.gossiphub.Guard.d(new byte[]{60,91,35,0,-32}, 18), tok), com.pp.gossiphub.Guard.d(new byte[]{59,-34,-18}, 124), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-34,-22,-102,-78,73,121,24}, 144);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{87,93,35,1,-6,-58,-72,-46,100,94,46,24,-20,-59,-89,-117,107,68,34,72}, 25);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{8,22,0,-13,-46,-75,-58}, 42))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-15,-83,121,68,59,30,-81,-106,-1,-38,56}, 211))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{58,-49,-19,-112,-88,83,109,4,58,-64,-12,-108}, 123);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{105,60,11,-28,-33,-70,-102,51,87,41,0,-26,-36,-88,-120,43,69,59,72,-29,-57,-79,-123,97,67,50,5,95,-20,-56,-80,-98,105,25,60,18,-8,-36,-79,-105,60}, 58);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-117,-95,87,125,4,50,45}, 197);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{35,-22,-36,-69,-119,121,10,42,0,-30,-59,-82,-60,101,67,40,12,26,-6,-109}, 112));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{17,-21,-47,-80}, 127).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{86,117,22,59,-58,-4,-123,-81,65,97,25,51,-51,-27,-100,-90,67}, 23);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{36,-25,-64,-83,-108,110,107,30,47,25,-8,-43,-85,-100,55,68,48,25,-4,-60,-76,-108,47,76,52,76,-54,-50,-92,-127,105,8}, 101);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-5,-117,-75,88,127,6,58,-42,-8,-101,-79,87}, 159);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-43,-80,-122,120,70,42}, 180), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{37,7,-21,-54,-90,-122}, 71), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-46,-82,-128,82,94,46,11,-6,-57,-87}, 176), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{114,17,50,-33,-6,-128,-71,83,105,11,39,-58,-30,-126}, 51);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-58,-39,-71,-100,46,76,47,8,-27,-36,-90,-109,38,76,55,67,-32,-64,-82,-79,-101,121,19,63,19,-22,-39,-75,-102,112,80,115,16,-24,-112,-114,-118,96,69,37,68}, 146) : (com.pp.gossiphub.Guard.d(new byte[]{-44,-41,-80,-99,100,94,59,78,-49,-51,-91,-124,108,76,125,70}, 149) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{28,-14,-55,-75,-98,70,92,50,0,-4,-41,-74,-83,120,84}, 126), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{96,3,28,49,-56,-14,-113,-91,93,125,1,63,-42,-15,-116,-66,94,115,4,43,-55}, 33);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-13,-77,-125,125,80,55,81,-27,-63,-84,-126,121,69,46,71,-88,-9,-86,-128,101,80,39,65,-13,-10,-39,-77,-36,114,84,121,25,-16,-41,-68,-102,61}, 183) : com.pp.gossiphub.Guard.d(new byte[]{-2,-67,-98,115,78,52,13,-72,-34,-91,-43,118,92,39,31,-12,-113,-70,-126,44,74,36,6,-4,-49,-93,-105,36,71,39,23,-23,-4,-37,-13,-36,88,85,55,12,-10,-43,-95,-44,82,86,60,25,-31,-114,-71,-125,43,95,39,10,-18,-56,-95,-54}, 191);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{18,-15,-46,-113,-118,99,76,37,7}, 115), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{120,29}, 55);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{122,22,38,-50,-11,-99,-68}, 52);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{79,87,57,21,-6,-48,-12,-121,125,17,35,22,-32,-50,-20,-100,99,93,32,71,-64,-52,-74,-122,96,64,51,58,80}, 26);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{23,38,-63,-2,-122,-98,-73,81}, 68);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-119,-79,-118,120,91,41,19,-19,-63,-9,-122,103,91,39,23,-14,-60,-90,-127,99,12,63,24,-32,-49,-96,-125,119,65,39,76}, 192);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{120,12,57,-57,-2,-106,-82,70,111,9}, 46);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-100,-117,110,89,57,3,-3,-47,-25,-112,100,81,47,22,-95,-52,-48,-67,-106,121,95,116}, 207);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{81,52,42,-16,-47}, 55), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{36,-64,-4,-15,-95,42,20,97,40,-69,-24}, 127), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{15,38,-37,-2,-110,-102,-81,72,117,9,63,-35}, 68);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{98,61,21,-18,-35,-88,-52,110,68,61,13,-11,-122,-92,-60,117,67,45,9,27,-66,-49,-71,-97,127,92,53,87,-3,-48,-83,-35}, 50);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-73,107,78,53,59,-17,-53,-94}, 170), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{13,-24,-55,-106,-99,110,66}, 108), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-57,-25,-109,-71,73,107,4,37,-60,-28,-32,-105,-77}, 137);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-61,-34,-76,-111,124,75,109,31,-30,-51,-89,-56,110,72,101,2,-22,-48,-78,-108,-47}, 147);
            return out;
        }
        String devId = getDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-29,-98,121,76,58,20,-87}, 204) + uid + com.pp.gossiphub.Guard.d(new byte[]{23,50,4,-7,-37}, 57), tok), com.pp.gossiphub.Guard.d(new byte[]{-111,-80,64}, 214), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-34,-70,-126,97}, 176).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-67,-31,-75,-120,111,74,123}, 159))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{58,-39,-6,-105,-94,88,97,11,58,-36,-25,-111,-93,71,105}, 123);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{15,14,-17,-60,-65,-121,124,7,37,13,-31,-64,-87,-63,102,126,87,49,25,-1,-108,-7,-85,126,81,59,84,-6,-36,-15,-111,104,79,36,2,-91}, 78));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-28,-106,-106,-67,88,99,25,59,-41,-10,-110,-78}, 130);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{7,-26,-48,-86,-108,100}, 102), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-88,-120,102,73,35,1}, 202), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{74,38,8,-38,-42,-90,-125,114,79,81}, 40), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{88,123,20,57,-64,-6,-121,-83,83,113,1,32,-56,-24}, 25);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{57,-28,-62,-71,-55,105,68,37,10,-15,-51,-74,-63,105,108,30,63,29,-11,-44,-68,-100,56,82,60,7,-14,-48,-67,-107,107,0}, 109) : (com.pp.gossiphub.Guard.d(new byte[]{21,16,-15,-34,-91,-127,122,13,14,10,-28,-57,-83,-125,60,5}, 84) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-59,-87,-112,106,71,29,5,-27,-23,-41,-66,-103,68,83,61}, 167), "").trim();
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{13,40,-55,-26,-99,-87,82,122,0,38,-44,-24,-125,-102,-95,81,115,24,49,-36,-4}, 76);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-36,-33,-72,-107,108,86,35,86,-4,-57,-13,-98,126,83,36,11,-23,-116,-65,-123,41,73,41,9,-15,-52,-90,-112,33,68,90,40,20,-1,-34,-12}, 157);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{55,91,63,22,-15,-35,-95,-108,99,0}, 24) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{78,21,-19,-46,-78}, 96), tok), com.pp.gossiphub.Guard.d(new byte[]{108,15,61}, 43), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{76,52,12,19}, 34).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{97,12,49,-40,-24,-118,-80,92,100,14,53,49,-38}, 42);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{55,-31,-57,-89,-124,109,63,93,50,24,-2,-102,-73,-105,99,22,51,27,-26,-36,-75,-34,47,109,37,9,-24,-63,-23,-117,104,66,32,68,-20,-48,-31,-125,-112,112,73,61,24,-18,-103,-103,-109,123,92,58,93}, 101);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{4,26,12,-9,-42,-79,-62}, 38))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-107,-78,80,107,31,62}, 147);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{-44,-48,-71,-125,107,73,108,31,-27,-119,-66,-126,116,76,34,26,-94,-62,-81,-69,-101,51}, 146));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{65,92,42,20,-22,-34}, 32), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{122,21,54,-47,-1,-119,-67,69,98,13,35}, 49);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-59,-40,-90,-99,45,94,46,14,-20,-51,-86,-58,102,75,39,7,-95,-56,-34,-83,-35,126,94,63,23,-72,-45,-65,-122,117,81,62,20,-12,-127}, 145);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{48,29,-29,-27,-67,-99,97,95,54,17,-32}, 93), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{90,61,8,-24,-12,-82,-116,126,78,37,0,-9}, 47));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-48,-92,-124,-102,123,80,57,31,-59,-35,-67,-127,127,86,49}, 162), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{56,12,-20,-62,-93,-120,97,71}, 74), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{120,94,44,16,-5,-46,-119,-100,112}, 28), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-52,-96}, 134), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{28,-24,-56,-82,-113,100,77,35,57,-25,-35}, 110), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-52,-91,-122,111,73}, 169), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{82,90,58,24,-7,-42,-65,-99,71,82,59,20,-3,-33}, 32), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-122,102,68,37,50,27,-7,-29,-70,-114}, 196), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{30,-18,-50,-84,-115,106,67,33,59,-30,-42}, 108), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-6,-107,-74,81,108,0,57,-49,-24,-116,-66,89,112,23,38,-58,-2,-124,-102,-88,84,127,30}, 177);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-112,-117,107,82,96,51,23,-2,-39,-75,-119,124,24,60,19,-20,-108,-70,-127,49,81,35,28,-24,-51,-81,-109,41,73,36,18,-20,-46,-94,-106,100,68,31,49,19,-68,-49,-78,-112,107,23,50,16,-30,-38,-79,-108,62}, 196);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-31,-64,-73,-107,79,76,33,24,-30,-33}, 148), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{14,-2,-34,-68,-99,122,83,49}, 124), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-116,-93,92,123,2,46,-45,-27,-2,-102,-92,67,105,31,61,-35,-14,-101,-80,80}, 199);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{33,-4,-38,-95,-47,123,74,55,77,-28,-54,-71,-55,122,66,39,6,-20,-58,-90,-63,105,107,77,125,17,-6,-62,-80,-107,98,91,117,16,-10,-60,-72,-109,106,14,33,5,-26,-61,-67,-56,47}, 117) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{63,90,56,10,-14,-39,-68,-117,62,24}, 31);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{112,87,56,17,-52,-37,-75}, 23), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-59,-81,-114,110,87,90,58,34,-5,-38,-73,-100,107}, 164));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{64,44,51}, 33).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{42,-45,-23,-112,-86,93,102,1,18,59,-62,-8,-110,-87,88,122,27,51,-47}, 103);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{10,0,-28,-56,-88,-124,39,1,4,8,-17,-126,-122,-127,-110,123,78,123,91,-15,-36,-95,-124,54,84,38,22,-78,-43,-71,-100,111,79,32,14,-18,-121,-24,-88,104,73,61,67,-14,-60,-78,-14,-114,111,83,63,15,-6,-52,-9,-99,112,77,32,82,-16,-62,-86,-50,123,77,39,3,-19,-122}, 77);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{14,41,-54,-29,-102,-87,74,113,12,33,43,-35,-11}, 73);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{72,83,51,10,-72,-36,-77,-116,52,90,33,81,-10,-64,-68,-51,43}, 28) + licGame + com.pp.gossiphub.Guard.d(new byte[]{18,120,83,-4,-34,-92,-49,41}, 53) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{-12,-36}, 211);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-78,-128,102,82,38,24,-1,-63,-111,-119,109,82,57}, 214), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{94,34,9,-15,-59,-77,-122,75,82,38}, 59), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-73,-103,125,93,57,51,-7,-49,-83,-115,98,75,32,0,-36,-61,-75}, 209), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{6,41,-46,-11,-116,-80,87,111,23,33,-57}, 77);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{34,-3,-35,-96,-46,125,89,44,11,-29,-33,-82,-54,98,77,62,70,-19,-59,-80,-62,96,76,77,59,28,-8,-62,-6,-100,96,71,63,7,-15,-41,-4}, 118);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-33,-74,-101,112,107,63,27,-14,-43,-95,-99,104,95}, 184));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{52,8,-1,-57,-65,-119,120,117,40,28}, 81), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{64,39,8,-31,-4,-85,-123}, 39), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{87,41,0,-26,-36,-88,-97,84,75,61}, 50), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-35,-75,-121,113,77,44,12,-34,-60,-34,-89,-114}, 137), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-94,-97}, 168), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{4,-16,-48,-74,-105,124,85,43,49,-20,-40}, 118), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-66,-128,126,66}, 140), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-96,-37,-66,-119,121,89,102}, 143) + uid + com.pp.gossiphub.Guard.d(new byte[]{-5,-108,115,92,53,48,-30,-60,-81,-114,100,90,45,20,-87}, 212) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-114,-43,-83,-110,114}, 160), tok), com.pp.gossiphub.Guard.d(new byte[]{70,96,0}, 22), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{99,63,23,-22,-55,-84,-39}, 65))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-23,-97,-67,93,114,27,42,-46,-14,-101,-67}, 187);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{-50,-58,-81,-119,97,71,98,21,-17,-65,-33,-66,-120,114,76,56,12,-14,-106,-78,-107,126,87,113,31,-31,-114,-84,-113,104,69,60,6,-13,-120}, 136));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-45,-77,-125,125,80,55,46,-7,-53}, 183), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{104,85,63}, 29), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{1,-18,-61,-88,-116}, 100), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-51,-86,-121,108,72}, 168), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{111,89,63,31,-4,-43,-78,-110,74,85,39}, 29), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{90,61,8,-24,-12,-82,-116,126,78,37,0,-9}, 47), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{37,28,-21,-55,-109,-120,101,92,38,19}, 80), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{60,17,-9,-15,-87,-119,125,67,42,13,-12}, 81), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{100,80,48,22,-9,-36,-75,-117}, 22), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{19,-27,-5,-37,-72,-111,126,94,6,26,-18}, 97), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{97,87,53,21,-22,-61,-88,-120,84,79,36,9,-18,-54}, 19), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{59,16,-3,-46,-74}, 94), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{110,94,62,28,-3,-38,-77,-111,75,87,55,7,-7,-52,-85}, 28), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{75,61,19,-13,-48,-71,-106,118,110,49,27}, 57), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{86,38,28,-2,-40,-108,-104,108,76,34,3,-24,-63,-89,-67,96,84}, 48), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-42,-86,-127,121,93,43,30,-45,-54,-66}, 179), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{86,-12,-34,-75,-112,122,64,55,2,-65}, 121) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-117,-82,-112,109,79}, 165), tok), com.pp.gossiphub.Guard.d(new byte[]{-55,-7,-125,-75,93}, 153), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{125,33,-11,-56,-81,-118,59}, 95))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{37,-45,-15,-111,-74,95,110,22,46,-57,-31}, 119);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{38,30,-9,-47,-71,-97,58,77,55,87,-5,-44,-90,-104,50,90,53,22,-82,-33,-87,-113,111,76,37,2,-30,-117}, 96));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{77,-12,-45,-38,-84,-114,51}, 98) + uid + com.pp.gossiphub.Guard.d(new byte[]{1,36,30,-29,-59}, 47), tok), com.pp.gossiphub.Guard.d(new byte[]{-4,-97,-83}, 187), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{78,39,8,-31,-53}, 43), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{34,-57}, 109);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-15,-101,-87,67,126,8,43}, 191);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-7,-91,-117,107,68,34,70,-15,-53,-29,-112,100,68,90,59,16,-68,-48,-65,-128,54,23,21,29,-15,-48,-71,-47,121,65,58,8,-2,-59,-81,-99,40,68,41,11,-22,-58,-95,-107,105,112,80,115}, 172);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-49,-89,-118,121,65}, 173), com.pp.gossiphub.Guard.d(new byte[]{-16,-18,-56,41,11,108,75,-85,-118,-25,-64}, 192));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{13,-29,-58,-95,-69}, 99), com.pp.gossiphub.Guard.d(new byte[]{-121,-25,-61,32,4,101,64,-94,-99,-2,-37}, 183));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{108,82,63,16,-1,-51}, 30), com.pp.gossiphub.Guard.d(new byte[]{-125,-29,-57,36,24,121,92,-66,-103,-6,-33}, 179));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-12,-49,-82,-119,107,13,121,90,-14,-38,-96,-108,99,91,33,31,-23,-123,-83,-122,103,64,42,0,-27,-45,-85,-110,46,124,81,48,83,-19,-117,-10,-120,101,89,63,17,-16,-58,-94,-33,127,94,32,3,-17,-101,-26,-116,102,82,36,6,-30,-47,-92,-109,-48,54,89,57,29,-5,-52,-76,-125,63,26,48,28,-15,-60,-67,-118,96,89,63,68,-23,-58,-90,-127,111,66,107,2,-14,-47}, 156), com.pp.gossiphub.Guard.d(new byte[]{31,50,-62}, 88), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{91,53,30,-10,-35,-85}, 61));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{81,57,16,-29,-57}, 51), com.pp.gossiphub.Guard.d(new byte[]{62,14,-23,-52,-88}, 80), com.pp.gossiphub.Guard.d(new byte[]{13,-15,-34,-73,-98,110}, 127)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{-32,-58,-93,-103,97,73,27,13,-25,-33,-84}, 147), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{117,82}, 26), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{39,19,-14,-16,-52}, 66), com.pp.gossiphub.Guard.d(new byte[]{-124,-126,127,79,46,26,-18,-46,-68,-60,117,71,51,9,25,-9,-34,-67,-113,115,86,54,87,-16,-44,-67,-97,119,85,126}, 205));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-74,-107,91,79,42,17,-33,-13,-41,-66}, 198), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-82,-115,110,115,62,3,-19}, 207), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{71,44,1,22,-14}, 34), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-68,-112}, 182), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-57,-89,-105,105,124,91,2,21,-1}, 163), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{41,12,-31,-50,-107,-128,108}, 78), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{54,4,-30,-50,-70,-124,99,69,21,13,-23,-34,-75}, 82), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-63,-82,-98,97,71,35}, 172), method == null ? com.pp.gossiphub.Guard.d(new byte[]{-34,-112,-101,106,80}, 188) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{5,-30,-41,-111,-124,104}, 113), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{68,63,30,-7,-37,-3,-55,42,84,51,79,-20,-49,-37,-13,-100,105,79,53,84,-23,-62,-77,-122,96,29,61,31,-30,-54,-96,-119,105,89,100,10,-25,-54,-23,-124,116,74,109,13,-24,-17,-111,-65,-119,98,23,50,29,-18}, 44), com.pp.gossiphub.Guard.d(new byte[]{-106,-86,87,119}, 198), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{118,83}, 25), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-22,-36,-65,-125,121}, 143), com.pp.gossiphub.Guard.d(new byte[]{-116,-118,117,67,45,9,27,-66,-50,-71,-119,108,92,42,87,-28,-48,-89,-125,125,95,35,10,-96}, 197));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-33,-92}, 176), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{60,10,-27,-39,-89}, 89), com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-81,-113,96,78,106,29,-25,-121,-76,-128,101,64,42,65,-16,-2,-57,-80,-103,117,78,121,31,-10,-62,-80,-125,114,75,113,3,-22,-36,-69,-119,121,4,105,56,-21,-61,-92,-105,102,2,53,18,6,-66,-36,-69,-102,115,87,118}, 144));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
