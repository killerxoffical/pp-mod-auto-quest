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
    private static final byte XOR_MASK = (byte) -109;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{93,73,-63,119,-30,-35,8,104,-40,-124,-121,56,123,17,-114,-52,56,-93,66,101,-83,-106,64,109,104,-63,-125,12,-17,35,115,68};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{-14,112,63,-102,-126,57,-68,-4,30,5,30,-16,33,-114,61,109,81,61,31,-41,81,10,12,25,68,114,41,-89,87,-82,58,-37};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{71,6,66,3,80,74,25,106,-26,-3,-128,47,106,-113,-15,52,15,-6,-89,66,112,-5,-126,52,5,-128,30,-104,73,-2,84,-104};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{-16,-11,-52,-122,-33,-58,-109,-93,-92,-95,-86,-119,-105,-122,-128,-98,45,107,117,117,118,72};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{65,-20,17,100,118,36,78,115,105,-87,109,123,-76,-108,-119,-90,124,-112,-92,10,23,1,2,108};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{26,32,-58,-117,-9,-47,53}, 73)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{8,6,-29,-44,-86,-115,103,111,32,14,22,-8,-40,-81,-113,52,65,53,27}, 73));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-74,-122,113,78,53,45,29,-8,-49,-11,-101,107,75,52}, 196));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{69,56,31,-6,-121,-72,-107,105,93,61,43,-19,-46,-76}, 45));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-11,-56,-81,-118,106,22,39,4,-6,-52,-86,-70,126,67,59}, 157));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{-102,-91,68,127,17,61,-34,-28,-110,-80}, 210));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{98,29,60,-41,-11,-102,-76,81,109,25,57}, 42));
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
                com.pp.gossiphub.Guard.d(new byte[]{-19,-51,-23,-108,106,70,53,76,-32,-50,-37,-84,-110,117,95,116,1,-24,-40,-91,-112,112,29,10,1,-1,-36,-85,-119,78,89,35,13,-17,-62}, 137),
                com.pp.gossiphub.Guard.d(new byte[]{48,22,-68,-61,-65,-115,120,3,45,5,-18,-37,-89,-114,98,11,60,19,-19,-46,-91,-69,-48,69,76,52,9,-4,-36,-97,-109,121,68,54,0,-30}, 84),
                com.pp.gossiphub.Guard.d(new byte[]{94,51,22,-76,-54,-71,-126,100,92,63,93,-31,-60,-78,-100,122,95,45,31,-17,-121,-123,-76}, 61),
                com.pp.gossiphub.Guard.d(new byte[]{5,-28,-124,-82,-127,115,78,48,6,-83,-50,-78,-112,-112,109,88,56,85,-10,-54,-88,-109,56,86,59,1,-9,-97,-99,-114,103,67}, 108),
                com.pp.gossiphub.Guard.d(new byte[]{50,31,-30,-128,-66,-101,98,76,61,70,-12,-57,-85,-128,107,77,46,11,81,-51,-36,-78,-97,82,86,55,28}, 81),
                com.pp.gossiphub.Guard.d(new byte[]{-40,-92,-102,39,75,38,8,-4,-51,-90,-52,113,73,81,59,83,-52,-46,-76,-100}, 172)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{109,17,-14,-16,-35,-14,-113,126,86,63,87,-28,-62,-76,-128,102,65}, 66)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{41,-18,-38,-71,-100,106,103,63,17,-82}, 125))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{-34,-37,-87,-124,99,87,20,10,-26,-101}, 138).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-128,-66,-97,99,72,101,26,-19,-53,-96,-54,105,66,50,18}, 175)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{75,62,2,-18,-56}, 45))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-40,-85,-112,49,81,41,84,-12,-40,-71,-123}, 191))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-15,-40,-88,-107,96,64}, 137))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{40,16,-14,-50,-77,-70,-102}, 68))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-111,108,67,61,2,-11,-53}, 214))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{74,44,6,-16,-41,-93,-109,-117,108,92,40,30}, 38))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-61,-89,-113,127,74,36,13,-32,-56,-87,-114}, 175))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{16,-14,-40,-87,-111,121,83}, 124))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-36,-4,-127,-53,61}, 137));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{8,-5,-44,-93,-111,119,12,52,79,-28,-2,-54}, 105));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{65,103,20,92,-88}, 20)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-89,-114,110,65,107,14,-16,-51,-81}, 139));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{34,-40,-18,-29,-33,57,29}, 113));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{27,57,-54,-122,-14}, 78)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-117,-65,87,24,102,70,-92}, 216));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{36,-55,-28,-70}, 105).getBytes(com.pp.gossiphub.Guard.d(new byte[]{67,97,18,94,-86}, 22)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{16,26,-9,-42,-121,-69,83,3,101,89}, 88));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{-10,-80,-99,120,105,17,57,-91,-125,-29}, 190)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{29,62,-55,-106,-101,-75,85,26,4,56,-47,-30,-27,-65,111,73,40,2,-28,-50}, 92));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{-121,-96,87}, 198)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{39,-59,-10,-30,-42}, 114));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{26,-91,-50,-88,-100}, 108))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-59,-5,-120,-64,52}, 144));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{66,47,49,24,-12,-37,-11,-112,106,87,57}, 33));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{-34,-2,-113,-59,63}, 139)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-89,-111,106,78,37,63,22,-6}, 197), "");
    }

    private static volatile String sCachedDeviceId = null;

    private static String normalizeHwVal(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.isEmpty()) return "";
        String tl = t.toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{81,45,9,-17,-49,-56,-80}, 36).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{80,40,16,-9}, 62).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-49,-81,-79,-101}, 161).equals(tl)
                || "0".equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-81,-114,-19,-52,43,10,105,72,-89,-122,-27,-60,35,2,97,64}, 159).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{-96,-98,-4,-34,56,30,124,94,-80,-98,-89,-121,103,71,39,7}, 144).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{88,-73,-106,-11,-44,51,18,113,80,79}, 104).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{26,-13,-56,-80,-102,110,92,60}, 127).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-67,-97,108,79,33,4,-28,-39,-67}, 209).equals(tl)) {
            return "";
        }
        return t;
    }

    private static String getSysProp(String key) {
        try {
            Class<?> sp = Class.forName(com.pp.gossiphub.Guard.d(new byte[]{4,-22,-57,-80,-114,105,123,16,50,15,-75,-23,-96,-117,99,83,56,36,-31,-35,-95,-107,125,90,36,9,-8}, 101));
            java.lang.reflect.Method m = sp.getMethod(com.pp.gossiphub.Guard.d(new byte[]{-39,-72,-120}, 190), String.class, String.class);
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
            br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{102,24,-11,-55,-90,-53,96,82,52,9,17,-8,-46}, 73)));
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.startsWith(com.pp.gossiphub.Guard.d(new byte[]{57,12,-6,-50,-89,-119}, 74))) {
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
                    sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{59,13,110,3}, 30), b & 0xff));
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
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{-80,-109,97,68,33,29,-31,-112,-67,-127,35,78,36,5,-3,-122,-76,-125,119,77,34,14,-17,-49,-124,-2,-104,127,83,53,89,-65,-102,-5,-40,51,8,114}, 215)
                    + com.pp.gossiphub.Guard.d(new byte[]{-89,-70,-118,109,78,52,10,-71,-54,-72,-40,102,81,33,27,-16,-36,-95,-127,54,12,46,9,-31,-57,-25,-63,40,9,110,69,-70,-128}, 192)
                    + com.pp.gossiphub.Guard.d(new byte[]{-45,-82,-102,45,3,56,19,-6,-121,-93,-125,115,77,32,7,-14,-113,-52,-79,-98,44,20,41,28,-22,-34,-73,-103,75,93,39,28,-14,-54,-68,-51,62,21,101,13,-19,-47,-23,-117,113,79,46,90,-96,-6,-35,-75,-109,59,29,116,85,-70,-111,-18,-44}, 176)
                    + com.pp.gossiphub.Guard.d(new byte[]{-42,-75,-121,50,30,35,22,-3,-126,-82,-121,101,74,35,72,-21,-56,-89,-127,110,74,112,112,26,-8,-54,-78,-103,124,23,52,31,-15,-108,-31,-52,62,84,42,24,-94,-62,-66,-122,101,19,103,3,-26,-52,-84,-62,38,13,18,115,90,-89,-101}, 181)
                    + com.pp.gossiphub.Guard.d(new byte[]{124,72,60,8,-73,-101,-70,-44,52,92,48,29,-22,-109,-17,-103,120,79,59,3,-30,-33,-25,-60,117,67,45,21,26,-93,-97,-121,-91,56,100,114,85,-79,-107,-5,-105,115,69,49,64,-3,-44,-65,-97,111,68,103,18,-11,-64,-74,-112,45,17,111,44,27,-23,-56,-78,-108,126,75,8,5,-26,-43,-70,-106,63,72,34,2,-83,-98,-11,-59,109,77,49,73,-21,-47,-81,-114,33,92,31,54,24,-3,-33,-6,-44,118,23,103,78,-76,-42,-79,-103,127,15,105,64,-95,-122,-19,-46,40}, 27)
                    + com.pp.gossiphub.Guard.d(new byte[]{13,-20,-40,-21,-59,109,73,51,7,-86,-56,-84,-127,96,76,16,42,16,-20,-108,-12,-119,104,104,58,29,-28,-20,-70,-122,79,78,32,14,-28,-60,-72,-55,58,25,105,1,-31,-43,-19,-113,117,115,82}, 110);
            p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-32,-57}, 147), com.pp.gossiphub.Guard.d(new byte[]{81,-8}, 124), cmd });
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
            String[] parts = out.split(com.pp.gossiphub.Guard.d(new byte[]{118,87,-76}, 91), -1);
            String s0 = parts.length > 0 ? normalizeHwVal(parts[0]) : "";
            String s1 = parts.length > 1 ? normalizeHwVal(parts[1]) : "";
            String soc = parts.length > 2 ? normalizeHwVal(parts[2]) : "";
            String cid = parts.length > 3 ? normalizeHwVal(parts[3]) : "";
            String ukeyRaw = parts.length > 4 ? parts[4].trim() : "";
            String ukey = "";
            if (ukeyRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-77,-123,111,87,36,93,93}, 197))) {
                int a = ukeyRaw.indexOf(com.pp.gossiphub.Guard.d(new byte[]{7,-15,-61,-69,-120,49,9}, 113)) + 7;
                int b = ukeyRaw.indexOf('"', a);
                if (b > a) ukey = normalizeHwVal(ukeyRaw.substring(a, b));
            }
            String anchor = parts.length > 5 ? normalizeHwVal(parts[5]) : "";
            String combined = s0 + "|" + s1 + "|" + soc + "|" + cid + "|" + ukey;
            if (!s0.isEmpty() || !s1.isEmpty() || !soc.isEmpty() || !cid.isEmpty() || !ukey.isEmpty()) {
                return combined;
            }
            if (!anchor.isEmpty()) {
                return com.pp.gossiphub.Guard.d(new byte[]{-113,-93,79,17}, 206) + anchor;
            }
            String newAnchor = java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.US);
            try {
                Process pW = Runtime.getRuntime().exec(new String[] {
                        com.pp.gossiphub.Guard.d(new byte[]{-23,-52}, 154), com.pp.gossiphub.Guard.d(new byte[]{3,46}, 46), com.pp.gossiphub.Guard.d(new byte[]{7,-28,-36,-70,-121,116,17,119,74,-3,-118,-20,-52}, 119) + newAnchor + com.pp.gossiphub.Guard.d(new byte[]{-25,-1,-64,61,19,63,27,-19,-39,-8,-102,122,87,50,30,-66,-60,-94,-98,34,2,59,26,-42,-60,-81,-106,90,76,52,61,-32,-50,-36,-74,-110,110,27,124,95,-72,-44,-66,-104,123,87,114,71,-92,-101,-18,-62,104,74,62,8,-89,-53,-87,-122,101,79,109,21,-19,-17,-111,-13,-116,107,101,53,16,-25,-23,-67,-125,76,83,63,19,-25,-63,-65}, 192)
                });
                pW.waitFor();
            } catch (Throwable ignored) {}
            return com.pp.gossiphub.Guard.d(new byte[]{-57,-21,-121,-39}, 134) + newAnchor;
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
        String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-77,-113,-47,124,82,51,15,-76,-54,-67,-123,127,84,56,29,-3}, 193));
        String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{37,25,-69,-57,-74,-128,120,81,35,0,-30}, 87));
        String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{68,-7,-48,-69,-56,98,64,50,10,-31,-60,-77,-16,-115,114,95,107,85,-22,-35,-91,-97,116,88,12,28,-28,-35,-83,-117,127}, 107));
        String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{122,7,-22,-63,-2,-110,99,65,46,7,-92,-57,-92,-117,101,74,46,84,-84,-58,-92,-106,-106,125,88,115,24,-13,-35}, 85));
        String cpuS = readCpuSerialSafe();
        String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-24,-126,100,80,34,77,-19,-49,-36,-65,-111,51,79,55,9,-73,-103,-90,-123,75,95,58,1,-49,-57,-71,-78,109,69,41,1,-25,-43}, 199));
        return wv.isEmpty() && sBoot.isEmpty() && sNo.isEmpty() && soc.isEmpty() && cid.isEmpty() && cpuS.isEmpty() && anc.isEmpty();
    }

    @SuppressLint("HardwareIds")
    public static String getLegacyDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{99,91,63,29,-3,-58,-66}, 22);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{62,-35,-32,-125,-70,59,84}, 110) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-58,-26,-105,-35,55}, 147)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-17,-118,-79,45}, 163));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{65,-77,-112,-103}, 100), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{50,-43,-20,-10,-54,41,8,103,70,-91,-124,-29,-62,33,0,127,94,-67,-100,-5}, 126);
        }
    }

    public static String getDeviceId(Context ctx) {
        if (sCachedDeviceId != null) return sCachedDeviceId;
        try {
            String wv = getWidevineIdHex();
            String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-80,-114,46,125,81,50,8,-75,-55,-68,-118,126,87,57,26,-4}, 194));
            String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{96,94,126,28,-21,-33,-91,-118,102,71,39}, 18));
            String vb = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{91,39,73,-28,-54,-85,-105,44,87,34,50,27,-23,-35,-11,-98,112,95,50,5,-31}, 41));
            String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-67,-62,-87,-100,33,73,41,29,-29,-54,-83,-108,41,86,43,0,-78,-114,-77,-70,-116,116,93,55,37,-9,-51,-70,-108,112,70}, 146));
            String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{65,-2,-43,-72,-59,107,68,40,5,-18,-117,-82,-113,98,66,83,53,77,-77,-33,-65,-113,113,84,51,90,-9,-38,-74}, 110));
            String ufs = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{57,70,45,0,-67,-45,-68,-128,109,70,99,24,-18,-56,-25,-125,99,83,45,0,-25,-114,-75,-79,-105,105,99,40,31,-21,-47,-74,-102,74,90,38,31,-13,-43,-67}, 22));
            String cpuS = readCpuSerialSafe();
            String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-87,-63,-91,-105,99,14,44,48,29,-4,-48,-12,-114,116,72,120,88,-27,-60,-116,-98,121,64,16,6,-6,-13,-86,-124,106,64,40,20}, 134));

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
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-98,-67,64,99,26,90,-12}, 206) + wv + "|" + sBoot + "|" + sNo + "|" + vb + "|"
                    + soc + "|" + cid + "|" + ufs + "|" + cpuS + "|" + anc + "|" + rootHw + "|"
                    + Build.BOOTLOADER + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|"
                    + Build.BOARD + "|" + Build.HARDWARE + "|" + Build.BRAND + "|"
                    + Build.DEVICE + "|" + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{31,61,-50,-118,-2}, 74)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{58,-35,-28,-2}, 118));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-24,-36,57,114}, 205), dig[i] & 0xff));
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
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{47,-45,-5,-12,-54,34,0}, 124));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-53,-14,-105,-71,75,101,96,13}, 152).getBytes(com.pp.gossiphub.Guard.d(new byte[]{102,6,55,-67,-105}, 51)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-47,-9,-124,-52,56}, 132)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{-126,-91,92,87}, 206) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{25,29,-18,-51,-98,-92,74,24,124,94}, 81));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{62,-8,-43,-80,-95,89,113,125,91,-69}, 118)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{100,4,41,-93,-107}, 49)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{21,127,92,-11}, 48), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{74,41,39,-5,-34,-91,-85,127,91,50}, 58), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{57,20,-11,-22,-79,-98,115,88,60}, 88), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-49,-82,-113,84,95,32,12}, 174), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-6,-35}, 129) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-39,-76,-107,74,85,63,30,-2,-57,-112,-100,104,95,46,30}, 184), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-109,80,73,44,1,-18,-11,-91,-127,100,67,43,23,-26,-47,-98,-118,-116,113,83}, 178), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-19,-56,-87,-74,123,66,39,9}, 140), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-53,-78}, 176) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{0,-1,-15,-95,-124,123,117,37,1,-28}, 112), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-79,-116,109,114,41,6,-21,-64,-92}, 208), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{53,16,-15,-18,-91,-122,106}, 84), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{32,3,28,-63,-38,-67,-106,127,102,52,30,-11,-48,-70,-128,119,66,15,5,-3,-62,-94}, 65), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{81,44,13,-46,-51,-89,-122,102,95,24,20,-32,-41,-90,-106}, 48), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-60,-89,-128,93,82,37,62,18}, 165), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{13,-20,-28,-74,-111,104,104,58,28,-9}, 125), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-78,-111,114,111,42,3,-20,-59,-89}, 211), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-34,-67,-98,67,78,51,29}, 191), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-89,-122,103,124,37,0,-19,-6,-31,-79,-107,120,95,55,11,-14,-59,-118,-98,96,93,63}, 198), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-39,-122,-103,123,90,58,3,-52,-64,-76,-125,106,90}, 124), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{50,17,-14,-17,-68,-117,108,64}, 83), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-128,-96,85,31,105}, 213));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{-39,-1,-116,-60,48}, 140));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-44,-73,-112,77,84,61,14,-25,-63}, 181))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-38,-71,-102,71,66,63,17}, 187))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{118,85,54,43,-3,-45,-68,-107}, 23))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,57,11,-47,-39,-93,-128,111,71}, 212))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{122,89,58,39,-27,-45,-77,-122,118,65,57,47,-5,-63,-90,-119,101}, 27))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{86,53,22,-53,-57,-67,-102,117,65,17,8,-12,-37}, 55))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-22,-55,-86,-73,96,71,40,1,-36,-50,-88,-125,-102,112,78,57,8,-59,-45,-85,-104,120}, 139))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-21,-54,-85,-72,103,73,40,12,-11,-2,-78,-70,-115,120,72}, 138))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-31,-4,-35,-126,-113,126,91,53}, 128))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-53,-81,-122,97,77,49,4,-33,-12,-37,-92}, 167))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-34,-94,-108,108,66,42,7,-27,-1,-34,-86}, 168))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{36,3,-51,-35,-72,-97,81,65,37,8}, 84), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-78,-111,114,111,40,15,-32,-55,-108,-122,96,75,34,8,-10,-63,-80,-67,107,83,80,48}, 211), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-33,-66,-120,114,76,60}, 190), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{75,53,28,-30,-40,-84,-101,88,71,49}, 46), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{103,70,10,24,-5,-62,-114,-100,102,77}, 23), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{88,59,20,-55,-46,-75,-98,119,110,60,6,-19,-56,-94,-104,111,90,23,13,-11,-54,-86}, 57), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-71,-108,98,92,34,22}, 216), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-3,-49,-90,-100,102,86,33,46,-15,-37}, 152), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-127,-81,-115,101,68,44,12,-40,-62,-96,-110,106,65,36,19,80}, 174) + devId + com.pp.gossiphub.Guard.d(new byte[]{-127,-92,-98,99,69}, 175), tok), com.pp.gossiphub.Guard.d(new byte[]{108,15,61}, 43), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-85,-9,-81,-110,113,84,97}, 137))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{54,18,-4,-33,-75,-117}, 84), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{71,49,18,-31,-34,-66}, 53), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-70,-127,49,84,42,24,-28,-49,-82,-54,96,91,103,22,-32,-42,-82,-125,111,69,81,42,17,-27,-101,-72,-104,118,89,51,17,-76,-47,-85,-47,81,75,35,4,-30,-123}, 149) : (com.pp.gossiphub.Guard.d(new byte[]{26,24,-22,-46,-71,-100,56,117,55,27,-6,-42,-74,-53,48}, 94) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{48,62,-54,-2,-108}, 96).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{42,-42,-21,-125}, 122));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{119,99,37,-40,-1,-102,-60,69,66,50,13,-21,-57,-17,-82,118,122,76,47,21,-1,-33}, 47), com.pp.gossiphub.Guard.d(new byte[]{77,125,15,57,-47}, 29));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{91,90,59,18,-26,-63}, 26), com.pp.gossiphub.Guard.d(new byte[]{-44,-92,-125,126,88,51,14,-6,-60,-93,-123,37,67,59,8,-24}, 181));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-30,-91,-112,102,30,19,22,-11,-63,-70}, 183), com.pp.gossiphub.Guard.d(new byte[]{73,104,27,62,-59,-103,-112,-98,120,85,33,26,-94,-99,-27,-38}, 25));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{111,36,4,-3,-51,-87,-110,40,112,58,18,-28}, 44), com.pp.gossiphub.Guard.d(new byte[]{-10,-58,-91,-104,122,81,48,4,-26,-63,-93,-61,97,89,38,6,-68,-122,-90,-116,98,80,50,5,11,-93,-24,-120,-67,55,1}, 151));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{53,43,-40,-112,-28}, 96)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{8,-80,-18,-72,-101,122,93,110,81}, 115) + code + com.pp.gossiphub.Guard.d(new byte[]{116,85,-13,-57,-90,-100,96,19,106,77,-58,-7,-104,-69,42}, 88) + code + com.pp.gossiphub.Guard.d(new byte[]{105,23}, 75);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{-115,-93,80,24,108}, 216)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{27,7,31,-30,-63,-92,-47}, 57))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{-65,-63,93,73,52,43,14,-65,-122}, 196) + code + "," + s.substring(1);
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{34,14}, 75))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-10,-38}, 159), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{9,-14,-46,-83,-39}, 104) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{-6,-102,-85,33,19}, 175));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-77,-121,102,92,32}, 214))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{45,21,-12,-54,-74}, 72));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{60,21,-4,-35,-84,-117,110}, 81), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-99,-70,87,124,24,44,-41,-23,-103,-68,90,126}, 216))) return com.pp.gossiphub.Guard.d(new byte[]{103,44,1,22,-14,-99,-67,-105,104,92,57,19,-17,-107,-79,-117,123,66,36,28,-96,-115,-97,-100,99,93,43,15,-90,-47,-85,-61,81,72,39,49,94,-44,-46,-11}, 34);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{118,31,48,-39,-29,-111,-93,67,127,21,47,-57,-14,-120,-95}, 51)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-122,-96,91,109,7,35,-51,-9,-117,-87,66,109,13,61,-62,-14,-6,-102,-72,82,111,19,56,-44,-28}, 207)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-127,-87,80,100,8,42,-58,-2,-112,-98,-83,78,107,20,40,-35}, 200))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-120,-114,-119,127,81,53,31,-70,-36,-75,-106,127,89,116,28,-32,-111,-96,-114,125,94,59,4,-8,-51,-26}, 193);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{26,41,-54,-31,-106,-72,70,117,22,51,-52,-16,-123}, 77))) return com.pp.gossiphub.Guard.d(new byte[]{108,58,9,-22,-49,-72,-124,113,20,62,7,-30,-60,-17,-116,104,12,42,30,-87,-60,-94,-121,118,80,99,84,-95,-61,-41,-65,-113,125,88,46,28,-22,-60,-8}, 60);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{45,-51,-12,-128,-84,-74,90,98,25,54,-37,-16,-108}, 100))) return com.pp.gossiphub.Guard.d(new byte[]{-26,-71,-111,114,65,52,80,-22,-64,-71,-119,121,10,40,72,-15,-57,-87,-115,103,2,36,13,30,-9,-47,-4,-102,126,93,42,18,-27,-58,-6}, 182);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{36,-64,-31,-110,-95,74,100,16,55,-58,-14,-111,-95,78,114,21,51}, 112))) return com.pp.gossiphub.Guard.d(new byte[]{58,-30,-61,-21,-121,104,70,62,70,-28,-48,-73,-121,108,80,75,45,83,-68,-20,-69,-112,108,23,55,85,-7,-38,-68,-124,100,74,110,12,-30,-49,-22,-99,122,94,102,4,-29,-62,-85,-113,46}, 110);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{32,10,-4,-64,-91,-104,121,64,39,9,-90,-63,-95,-115,107,68,36}, 80))) {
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
        out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-5,-115,-82,94,121,24,44,-46,-14}, 159);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-108,-109,-102,62,92,63,24,-11,-52,-74,-125,54,89,59,20,-5,-33,-16,-55,46,95,41,15,-17,-52,-91,-55}, 193);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{82,63,20,-14,-49,-65,-105,121,89,53,16,-53,-34,-67,-107,117}, 63), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-36,-79,-122,96,89,41,5,-21,-57,-85,-126,89,72,33,16,-15,-64,-89,-70}, 177), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{-57,-43,-76,-61,107,82,96,60,11,-17,-50,-66,-108,109,84,46,86,-32,-38,-73,-105,99,16,34,15,-28,-62,-65,-113,103,73,41,5,-32,-118,-29,-78,109,69,94,45,24,-68,-49,-88,-128,56,86,49,20,-3,-35,-14,-126,120,64,60,25,-32,-46,-28}, 134);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{50,-33,-12,-110,-81}, 127), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{50,28,-24,-34,-87,-115,71,65,51,7,-25,-38,-67,-97,79,76,33,9,-23}, 94), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{33,2,-28,-10,-70,-126,119,80,45,17,-25,-59,-97,-87,-101,111,79,50,21,-9,-25,-76,-103,113,81}, 76), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{126,69,10,18,-4,-64,-78,-107,80,91,61,8,-22,-34,-84}, 23), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{77,33,43,27,-18,-56,-124,-104,108,81,59,18,-54,-35,-73}, 33), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-27,-55,-77,-125,118,80,28,20,-28,-46,-52,-73,-110,114,100,52,24,-11,-46}, 137), com.pp.gossiphub.Guard.d(new byte[]{2,97,94}, 48)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{99,85,35,11,-20,-33,-82,-75,103,71,51,3,-10}, 17), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{61,23,-32,-40,-71,-101,114,86,14,5,-3,-62}, 89), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-98,-70,77,105,19,35}, 203), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{-86,-127,-118,-110,111,73,32,67}, 138) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{94,52,24,-6,-37,-77,-111}, 59), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{44,9,17,-63,-53,-71,-119,105,80,55,25,-55,-42,-69,-105,119}, 65), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{84,86,42,17,-7}, 32), com.pp.gossiphub.Guard.d(new byte[]{2,5,-18,-57}, 69));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{116,16,27,63,-55,-7}, 33), title + com.pp.gossiphub.Guard.d(new byte[]{2,51,5,14,-21,-44,-82,-98,105,25,26,2,-1,-39,-80,-45}, 34) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-98,-124,-99}, 131), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{108,5,-32,-51,-38,-83,-45,118,72,53,23}, 67), tok), com.pp.gossiphub.Guard.d(new byte[]{83,118,6}, 20), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{1,44,28,-5,-11,-68,-104,99,71,49,1,-83,-56,-78,-113,-111}, 46), tok), com.pp.gossiphub.Guard.d(new byte[]{49,-48,-32}, 118), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{2,-25}, 109), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-58,-95,-78,-101,110}, 161), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-76,-22,-68,-121,102,65,114}, 150))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-50,-66,-99,83,94,58,13,-23,-45,-93}, 175), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{82,34,1,-49,-38,-66,-119,109,95,47}, 51))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-12,-45,-68,-107,124}, 147));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{73,40,40,-6,-35,-92,-84,126,88,51}, 57), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{89,52,21,-54,-35,-73,-83,101,95,36,11,-29}, 56), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{53,16,-15,-18,-94,-118,104,95,41,24,-30,-10,-68,-120,109,64,42}, 84), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-15,-52,-83,-78,120,68,33,12,-26,-8,-93,-99,116}, 144), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{84,51,47,-5,-63,-90}, 50), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-64,-89,-69,104,71,56}, 166), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-105,101,77,54,62,-12,-26,-50,-72}, 198), com.pp.gossiphub.Guard.d(new byte[]{73,63,31,-22,-46,-91,-99,75,71,61,26,-11,-63}, 59));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{69,51,19,-26,-42,-95,-103,79,91,33,6,-23,-59}, 55), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{-5,-120,103,88,125}, 196) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{126,2,63,-33}, 46), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-92,-128,-118,114,87,62,20}, 161), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{9,-1,-33,-86,-110,101,93,11,7,-3,-38,-75,-127}, 123), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{79,49,24,-18,-44,-96,-105,92,75,47}, 42), com.pp.gossiphub.Guard.d(new byte[]{68,-96,-123,-28}, 119))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-56,-85,-124,89,76,32,60,-10,-50,-85,-70,-112}, 169), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{2,-31,-62,-97,-83,-101,123,78,62,9,-15,-25,-93,-103,126,81,61}, 99), newRef)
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
        return com.pp.gossiphub.Guard.d(new byte[]{-4,-61,60}, 206);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-56,-95,-118,99,69}, 173), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{30,-29,-51}, 107), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{54,24,-29,-33,-94,-116,117,116,36,8,-27,-62}, 82), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{95,51,14,-12,-35,-121,-109,115,67,61,16,-9,-18,-71,-117}, 61), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{85,63,30,-2,-57,-112,-100,104,95,46,30}, 52), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{12,-21,-60,-83,-72,106,76,39,6,-20,-46,-91,-84}, 107));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{67,34,15,-28,-1,-42,-70}, 36), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{48,31,-32}, 91), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-40,-92,-117,115,75,61,4,-55,-44,-96}, 189), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-54,-72,-98,106,94,32,7,-23,-7,-95,-123,122,81}, 174), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-55,-75,-115,127}, 127), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{88,-15,-44,-71,-106,97,31,58,28,-31,-61}, 119), tok), com.pp.gossiphub.Guard.d(new byte[]{-25,-6,-118}, 160), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{26,53,3,-30,-18,-91,-97,106,76,56,14,-92,-61,-69,-120,104}, 53), tok), com.pp.gossiphub.Guard.d(new byte[]{125,28,44}, 58), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-106,-116,-102,101,68,63,76}, 180))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{45,15,-25,-64,-90,-72,114,64,40,6,-27,-45,-95,-78}, 76), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-121,-74,81,110,22,46,-57,-31}, 212);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{53,-11,-50,-68,-97,101,95,33,13,-77,-62,-93,-97,123,75,46,24,-30,-59,-89,-56,115,84,44,3,-28,-57,-77,-123,-101,48}, 124);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{52,-64,-11,-13,-118,-94,90,122,19,53}, 98);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{110,57,24,-17,-53,-79,-125,111,21,34,18,-25,-35,-92,-49,98,66,47,0,-17,-51,-26}, 61);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-7,-36,-126,-99,110,78,49}, 159), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-28,-61,-97,-76,-101,100}, 130), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-82,-123,89,65,38}, 200), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-114,-86,76,117,12,58,-43}, 205);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-5,-75,-119,127,91,57,4,-13,-107,-73,-100,124,87,57,8,-5,-33,-83,-97,99,70,38,71,-21,-52,-73,-112,107,79,39,113}, 189);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-1,-62,-83,-121,125,87}, 140).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{80,-1,-34,-65,-108,111,87,44,4,-84,-58,-67,-108,124,100,32,80,-27,-56,-75,-42}, 127) : com.pp.gossiphub.Guard.d(new byte[]{5,40,11,-28,-55,-80,-118,119,81,123,19,22,-7,-45,-107,-107,77,80,44,31,-58,-44,-89,-128,101,94,34,11,-79,-58,-87,-110,55}, 42);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{115,88,53,26,-2}, 22), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{54,4,-9,-48,-75,-114,114,123}, 70), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{94,46,30,-4,-38,-87,-75,96,71,54,16,-28,-12,-48,-75,-104,114}, 44), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{104,24,37,-63}, 56), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-1,-52,-81,-127,69,79}, 113), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{23,-7,-24,-76,-111,124,86}, 126), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{53,3,-29,-42,-90,-111,105,116,80,53,24,-14}, 71), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-39,-93,-118,112,74,50,5,-36,-38}, 188), com.pp.gossiphub.Guard.d(new byte[]{-2,-38,59,26}, 205))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{111,24,56,-61,-11,-116,-70,85}, 46);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{94,75,41,20,-2,-44,-83,-111,116,87,33,29,-4,-36,-15,-106,110,71,33,9,-17,-124}, 31));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{-74,-97,112,89,35}, 211), cleanEmail).toLowerCase(Locale.US);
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
                out.code = com.pp.gossiphub.Guard.d(new byte[]{120,30,44,-48,-5,-110,-87,87,117,29,60,-44,-12}, 60);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{12,55,18,-27,-19,-51,-14}, 35) + uid + com.pp.gossiphub.Guard.d(new byte[]{49,84,46,19,-11}, 31), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{60,-33,-19}, 123), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-9,-85,123,70,37,0,-83}, 213))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{49,-42,-27,-126,-128,-69,79,110}, 99);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{10,16,-4,-34,-73,-97,57,76,56,86,-12,-41,-80,-105,98,67,111,27,-2,-55,-71,-54,109,73,51,7,-25,-59,-80,-121,47}, 95));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{62,26,-30,-63}, 80).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-94,-97,113}, 215), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-99,110,71,33}, 209), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{32,10,-15,-47,-84,-66,-121,66,82,58,23,-4}, 68), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{15,-29,-34,-92,-115,87,67,35,19,-19,-64,-89,-66,105,123}, 109), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-85,-117,123,69,40,15,-42,-59,-88,-126,96,72}, 207), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{112,64,63,49,-5,-55,-71,-103,96,71,41}, 17), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-41,-74,-128,122,68,52}, 182), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{54,18,-4,-33,-75,-117}, 84), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-59,-89,-117,91,81,39,0,-13,-16,-48}, 167), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-2,-46,-79,-109,108,101,43,29,-28,-45,-95}, 159), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{62,14,-2,-37,-83,-99,115,105,52,0}, 93), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{85,57,4,-30,-22,-72,-100,117,88,62}, 57), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{42,13,-26,-49,-106,-124,110,69,32,10,-16,-57,-78}, 77), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{48,42,-54}, 96), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-79,-19,-71,-124,123,94,111}, 147))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{5,34,-47,-10,-116,-91,67,121,27,43,-46,-23,-103,-72}, 87);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{82,82,59,29,-11,-53,-18,-103,99,11,57,8,-2,-62,-26,-127,97,85,43,2,-27,-65,-36,-76,-110,127,83,55,31,-71}, 20));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-25,-58,-80,-118,116,68}, 134), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{120,88,54,25,-13,-47}, 26), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-14,-50,-96,-78,126,78,43,26,-25,-55}, 144), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{52,-41,-16,-99,-92,94,123,17,47,-51,-27,-124,-84,76}, 117);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{109,48,30,-27,-107,-75,-112,113,94,37,1,-6,-115,-92,-118,121,9,42,2,-29,-53,-28,-127,99,79,46,58,26,-78,-40,-78,-119,120,90,59,19,-15,-108,-79,-117,49,113,43,3,-28,-62,-27}, 57) : (com.pp.gossiphub.Guard.d(new byte[]{-26,-91,-122,107,86,44,21,-96,-35,-33,-77,-110,126,94,99,88}, 167) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-13,-33,-70,-128,105,115,47,15,-1,-63,-92,-125,90,77,39}, 145), "").trim();
                boolean matchesPerm = !boundId.isEmpty() && boundId.equals(devId);
                boolean matchesLegacy = !boundId.isEmpty() && !legacyDevId.isEmpty() && boundId.equals(legacyDevId);
                if (!boundId.isEmpty() && !matchesPerm && !matchesLegacy) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{39,7,-9,-55,-36,-69,-94,113,84,62,28,-12}, 67), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{105,4,37,-54,-15,-115,-74,94,100,122,8,52,-33,-2,-123,-75,87,116,29,48,-48}, 40);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-68,-111,104,82,47,90,-11,-41,-76,-99,112,80,115,6,-2,-112,-82,-128,98,88,35,15,-5,-120,-93,-125,115,77,32,7,-95,-120}, 161) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{27,127,80,-62,-37,-95,-104,98,7,45,13,-15,-49,-90,-127,35,78,46,7,22,-16,-99,-75,-120,58,87,55,3,-74,-44,-72,-97,125,70,53,11,-96,-115,-113,-124,100,93,41,4,-14,-123,-91,-121,111,72,46,127,10,-14,-100,-82,-108,123,81,57,18,-69}, 50);
                    return out;
                }
                if (boundId.isEmpty() || matchesLegacy) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{117,12,-21,-46,-92,-122,59}, 90) + uid + com.pp.gossiphub.Guard.d(new byte[]{-87,-57,-85,-106,108,69,31,59,27,-21,-43,-72,-97,70,81,51,88,-1,-57,-68,-100}, 134), idTok), com.pp.gossiphub.Guard.d(new byte[]{33,-59,-5}, 113), "\"" + devId + "\"");
                    if (matchesLegacy && !legacyDevId.equals(devId)) {
                        httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{89,-32,-57,-74,-128,98,31}, 118) + uid + com.pp.gossiphub.Guard.d(new byte[]{14,44,58,25,-4,-33,-94,-91,125,93,33,31,-10,-47,-116,-101,117,30,37,29,-30,-62}, 33), idTok), com.pp.gossiphub.Guard.d(new byte[]{-106,-80,80}, 198), JSONObject.quote(legacyDevId));
                    }
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{91,-26,-63,-76,-126,124,1}, 116) + uid + com.pp.gossiphub.Guard.d(new byte[]{113,25,-7,-51,-77,-102,125,104,59,26,-16,-42,-66,-33,122,92,33,3}, 94), idTok), com.pp.gossiphub.Guard.d(new byte[]{-112,-118,-86}, 192), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-70,-63,-96,-105,99,67,96}, 149) + uid + com.pp.gossiphub.Guard.d(new byte[]{79,30,-18,-51,-125,-115,127,75,43,30,-7,-37,-6,-103,97,94,62}, 96), idTok), com.pp.gossiphub.Guard.d(new byte[]{54,-48,-16}, 102), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{31,58,29,-24,-34,-72,-59}, 48) + uid + com.pp.gossiphub.Guard.d(new byte[]{-128,-94,-116,127,95,21,5,-25,-64,-81,-117,42,73,49,14,-18}, 175), idTok), com.pp.gossiphub.Guard.d(new byte[]{-63,-27,-101}, 145), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{109,20,-13,-6,-52,-82,-45}, 66) + uid + com.pp.gossiphub.Guard.d(new byte[]{26,49,30,-13,-40,-68,-63,100,94,35,5}, 53), idTok), com.pp.gossiphub.Guard.d(new byte[]{-105,-77,81}, 199), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-115,-86}, 194);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{14,26,42,-62,-7,-119,-88}, 64);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{45,-7,-41,-73,-104,118,18,37,31,-81,-51,-94,-126,101,79,42,28,-89,-46,-86,-60,69,75,51,5,29,-1,-50,-71,-43,58,122,48,18,-11,-34,-12,-102,124,69,53,29,-32,-56,-72,-53,105,70,38,9,-29,-58,-80,-118,109,79,110}, 120);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-50,-82,-121,-106,112}, 162), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-23,-48,-65,-103,99,69}, 154), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-44,-29,-122,-69,69,99,8,44}, 135);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-97,-101,96,86,53,3,-7,-37,-73,-51,124,89,37,29,-19,-60,-78,-116,107,77,98,21,-14,-10,-39,-70,-103,105,95,61,86}, 214);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{109,27,44,-44,-29,-119,-77,85,122,30}, 59);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-123,-112,119,70,32,24,-28,-42,-18,-101,109,94,38,29,-88,-53,-87,-122,111,70,38,79}, 214);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{72,47,51,-17,-56}, 46), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{104,71,9,25,-4,-61,-115,-99,121,76}, 24), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-56,-85,-124,89,80,45,7}, 169), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{58,-36,-26,-114,-68,64,105,10,41,-49,-11,-128,-90}, 116);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-10,-87,-127,98,81,36,64,12,-9,-38,-78,-37,115,87,120,22,-15,-44,-67,-99,60}, 166);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-108,-81,-118,125,69,37,90}, 187) + uid + com.pp.gossiphub.Guard.d(new byte[]{-81,-54,-52,-79,-109}, 129), tok), com.pp.gossiphub.Guard.d(new byte[]{-11,-108,-92}, 178), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-101,-79,71,109,20,34,-35}, 213);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{93,87,37,7,-32,-36,-90,-52,126,68,40,30,-26,-49,-87,-123,97,78,36,78}, 19);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-103,-123,-111,108,67,38,87}, 187))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-119,-107,-127,124,83,54,71,-66,-105,-14,-48}, 171))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{46,-37,-7,-124,-76,79,113,24,46,-44,-32,-128}, 111);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{46,-7,-56,-87,-112,119,89,118,16,-20,-61,-69,-125,117,75,110,2,-2,-117,-82,-120,124,70,36,4,-9,-58,-30,-109,117,115,91,46,92,-1,-33,-73,-111,114,82,123}, 125);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{124,20,36,-48,-21,-97,-66}, 50);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{-108,-125,119,82,38,16,-95,-61,-41,-69,-98,119,27,60,24,-15,-37,-77,-111,58}, 199));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{119,77,59,26}, 25).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{49,-52,-19,-126,-71,69,126,22,38,-56,-14,-102,-94,76,119,15,36}, 112);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{57,-12,-43,-70,-127,125,70,113,2,-22,-51,-94,-98,111,10,59,13,-22,-55,-77,-127,103,2,35,25,95,-33,-39,-79,-110,116,23}, 120);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{95,127,15,49,-44,-13,-118,-74,82,124,31,53,-53}, 27);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-46,-79,-123,121,89,43}, 179), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{40,8,-26,-55,-93,-127}, 74), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{70,34,12,-34,-46,-38,-65,-114,115,85}, 36), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{116,23,48,-35,-28,-98,-69,81,111,13,37,-60,-20,-116}, 53);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{126,33,1,-12,-122,-92,-121,96,77,52,14,11,-66,-44,-81,-37,120,88,54,25,-13,-47,-5,-105,123,66,49,13,-30,-56,-88,-53,104,80,104,38,-30,-56,-83,-115,44}, 42) : (com.pp.gossiphub.Guard.d(new byte[]{6,5,-26,-53,-74,-116,117,0,125,63,19,-14,-34,-66,-61,56}, 71) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-26,-52,-73,-113,100,64,90,56,10,-14,-39,-68,-89,126,82}, 132), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{48,75,46,25,-23,-55,-10}, 31) + uid + com.pp.gossiphub.Guard.d(new byte[]{-102,-74,-100,103,95,52,48,-22,-56,-70,-126,105,76,23,14,-30,-117,-82,-112,109,79}, 181), tok), com.pp.gossiphub.Guard.d(new byte[]{56,-46,-14}, 104), "\"" + devId + "\"");
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-70,-63,-96,-105,99,67,96}, 149) + uid + com.pp.gossiphub.Guard.d(new byte[]{95,-29,-53,-86,-115,104,83,22,12,-30,-48,-84,-121,102,125,40,4,81,-12,-50,-77,-107}, 112), tok), com.pp.gossiphub.Guard.d(new byte[]{-7,-99,-77}, 169), JSONObject.quote(legacyDevId));
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-109,-78,83,96,27,35,-40,-12,-114,-84,94,110,5,32,-37,-17,-115,-94,75,90,122}, 210);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-116,-126,112,76,39,6,-94,-44,-82,-67,-111,104,82,63,84,-71,-24,-69,-109,116,71,54,82,-30,-39,-88,-128,45,69,37,74,-24,-49,-90,-113,107,10}, 200) : com.pp.gossiphub.Guard.d(new byte[]{95,94,63,20,-17,-41,-84,-41,127,70,116,17,-3,-60,-66,-117,46,89,35,75,-21,-57,-89,-109,110,64,54,67,-26,-60,-74,-74,-99,120,18,123,57,-10,-42,-93,-105,118,64,115,51,-11,-35,-90,-128,45,88,36,74,-4,-58,-91,-113,107,64,109}, 30);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-26,-59,-90,-69,102,79,32,9,19}, 135), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{61,-38}, 114);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{50,-34,-18,-122,-67,69,100}, 124);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{68,94,46,12,-31,-55,-21,-98,102,8,52,31,-21,-57,-29,-107,104,84,87,126,59,-11,-55,-65,-101,121,68,51,91}, 17);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{78,121,24,37,-33,-7,-98,-70}, 29);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{112,54,3,-13,-46,-90,-102,102,72,112,31,-4,-62,-72,-114,105,93,33,8,-24,-123,-80,-111,107,70,39,58,12,-8,-40,-11}, 57);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-127,-73,64,120,7,45,-41,-15,-122,-94}, 215);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{55,-26,-63,-76,-110,-106,106,68,124,13,-5,-52,-76,-125,54,89,59,16,-7,-44,-76,-63}, 100);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-77,-106,76,86,51}, 213), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{42,-50,-18,-29,-73,60,6,115,54,-91,-6}, 113), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{103,14,51,-42,-6,-126,-73,80,109,17,39,-59}, 44);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{36,-1,-41,-80,-125,106,14,40,2,-1,-49,-69,-56,102,6,51,5,-17,-53,-91,-64,-115,123,89,57,30,-9,-103,-77,-110,111,27}, 116);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-55,-88,-88,122,93,36,44,-2,-40,-77}, 185), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{73,36,5,-38,-47,-86,-122}, 40), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{57,-39,-31,-117,-65,93,118,23,42,-54,-14,-123,-91}, 119);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-13,-82,-124,97,108,91,125,15,-14,-35,-73,-40,126,88,117,18,-6,-64,-94,-124,33}, 163);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{55,66,37,16,-26,-64,-3}, 24) + uid + com.pp.gossiphub.Guard.d(new byte[]{-120,-81,-105,108,76}, 166), tok), com.pp.gossiphub.Guard.d(new byte[]{-23,-120,-72}, 174), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{113,75,49,16}, 31).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-100,-126,-108,111,78,41,90}, 190))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-27,-122,-85,86,108,21,63,54,-48,-21,-99,-73,83,125}, 135);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{31,30,-1,-44,-81,-105,108,23,53,29,-15,-48,-71,-47,118,78,39,1,-23,-49,-28,-55,91,78,33,11,-92,-54,-84,-63,97,120,95,52,18,-75}, 94));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-34,-4,-114,-66,85,112,11,49,-45,-1,-98,-86,74}, 154);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{75,42,28,-18,-48,-96}, 42), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-50,-86,-124,103,77,35}, 172), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{116,84,58,44,-32,-44,-79,-100,97,67}, 22), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{107,10,43,-56,-13,-117,-80,92,96,0,46,49,-37,-7}, 42);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-11,-88,-74,-115,61,93,56,25,-10,-51,-71,-126,53,93,32,82,-13,-47,-95,-128,104,72,100,14,-32,-37,-90,-124,105,65,39,76}, 161) : (com.pp.gossiphub.Guard.d(new byte[]{-117,-118,107,72,51,11,-16,-125,-128,-128,110,113,91,57,70,-69}, 202) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-40,-74,-115,121,82,10,16,-10,-60,-72,-109,106,113,36,8}, 186), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{83,-18,-55,-68,-118,100,25}, 124) + uid + com.pp.gossiphub.Guard.d(new byte[]{48,92,50,9,-11,-34,-122,-100,114,64,60,23,-10,-19,-72,-108,33,68,62,3,-27}, 31), tok), com.pp.gossiphub.Guard.d(new byte[]{-53,-17,-115}, 155), "\"" + devId + "\"");
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-5,-102,-69,88,99,27,32,-52,-10,-108,-90,70,109,8,51,-57,-27,-118,-93,66,98}, 186);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{61,-8,-39,-74,-115,121,66,117,29,-32,-110,-67,-97,108,69,40,8,-85,-34,-90,-56,102,72,42,16,-21,-57,-77,-64,-101,123,75,53,24,-1,-105}, 124);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{57,89,61,16,-9,-33,-93,-118,125,2}, 22) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-95,-60,-66,-125,101}, 143), tok), com.pp.gossiphub.Guard.d(new byte[]{-8,-101,-87}, 191), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{52,12,-12,-37}, 90).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-44,-5,-124,-93,85,117,13,39,-47,-7,-128,-70,87}, 159);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-14,-38,-70,-104,121,86,122,26,-9,-45,-77,-43,122,92,38,81,-10,-64,-69,-125,104,5,106,42,-32,-62,-91,-114,36,64,45,5,-27,-65,-47,-81,-36,120,85,55,12,-10,-43,-95,-44,82,86,60,25,-31,-128}, 160);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-83,-15,-91,-104,127,90,107}, 143))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-127,-90,85,114,16,43,-33,-2}, 211);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{55,-15,-58,-94,-120,104,11,62,6,-88,-47,-93,-105,109,69,59,65,-29,-16,-38,-72,-46}, 113));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{56,27,-29,-33,-93,-111}, 89), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{21,56,-59,-28,-120,-68,78,120,29,48,-48}, 94);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-56,-45,-77,-118,56,69,51,17,-15,-42,-65,-47,115,64,42,8,-84,-61,-85,-102,40,69,35,0,-22,-125,-90,-120,115,126,92,49,25,-1,-108}, 156);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{35,12,-12,-12,-82,-116,126,78,37,0,-9}, 78), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{23,-14,-59,-37,-127,-103,121,77,51,26,-3,-60}, 98));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-58,-74,-106,116,85,34,11,-23,-13,-81,-113,127,65,36,3}, 180), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-35,-85,-119,105,78,39,12,-20}, 175), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{32,6,-12,-56,-93,-70,-95,116,88}, 68), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-36,-95,-125}, 169), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-41,-95,-121,103,68,45,58,26,-62,-34,-94}, 165), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-91,-78,-97,116,80}, 192), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-70,-102,120,89,54,31,-3,-25,-78,-101,116,93,63}, 192), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{18,26,-6,-40,-71,-106,127,93,7,22,-30}, 96), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-2,-50,-82,-116,109,74,35,1,-37,-62,-74}, 140), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId) || (!legacyDevId.isEmpty() && usedMap.has(legacyDevId))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-12,-101,-92,67,122,22,43,-35,-10,-110,-84,75,102,1,52,-44,-16,-118,-88,90,98,9,44}, 191);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-122,-103,121,92,110,1,-27,-56,-81,-121,123,66,102,14,-31,-38,-30,-120,115,63,95,49,14,-2,-37,-67,-127,55,87,54,0,-6,-60,-80,-124,106,74,109,3,-27,-118,-67,-128,110,85,101,0,-26,-44,-88,-125,-102,48}, 210);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{21,12,-5,-39,-125,-104,117,76,54,3}, 96), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-54,-78,-110,112,81,62,23,-11}, 184), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{113,28,33,-56,-9,-103,-90,86,115,21,41,-48,-4,-120,-88,78,111,4,45,-61}, 58);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{110,49,17,-28,-106,-66,-111,106,18,57,17,-4,-114,-65,-119,106,73,33,13,-29,-122,-84,-112,112,2,44,1,7,-9,-48,-87,-106,58,93,61,1,-1,-42,-79,-45,126,88,61,6,-6,-115,-28}, 58) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{71,-30,-64,-78,-118,97,68,51,118,80}, 103);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{83,50,31,-12,-17,-90,-118}, 52), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-47,-93,-126,98,91,46,14,-42,-49,-90,-117,96,87}, 176));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{25,-5,-38}, 120).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{99,24,32,-33,-29,-106,-81,70,107,0,59,-57,-21,-110,-95,-67,82,120,24}, 46);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-106,-100,96,76,44,0,-85,-115,-120,-124,107,6,2,5,-18,-57,-78,-57,-33,117,88,37,8,-70,-40,-86,-110,54,81,61,0,-13,-45,-68,-118,106,3,108,36,-28,-59,-79,-57,118,64,54,78,-14,-45,-81,-69,-117,126,72,123,17,-4,-63,-92,-42,116,70,54,82,-25,-47,-93,-121,105,2}, 209);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{97,4,41,-58,-3,-116,-87,-84,83,124,8,56,-46}, 38);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{107,54,20,-17,-101,-79,-100,97,23,63,6,-76,-43,-67,-125,48,8}, 63) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-85,-121,-22,-121,103,83,102,66}, 140) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{10,98}, 45);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-8,-50,-88,-104,108,94,57,27,-53,-41,-77,-120,99}, 156), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{52,8,-1,-57,-65,-119,120,117,40,28}, 81), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{23,-7,-35,-67,-103,83,89,47,13,-19,-62,-85,-128,96,124,35,21}, 113), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{121,20,41,-48,-21,-107,-68,66,120,12,44}, 50);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-106,-119,105,108,30,49,21,-8,-33,-73,-117,114,22,62,17,-22,-110,-71,-111,124,14,44,0,-7,-49,-88,-116,126,6,32,28,-13,-53,-77,-123,-101,48}, 194);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{84,51,28,-11,-16,-94,-124,111,78,36,26,-19,-44}, 51));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{80,44,3,-5,-61,-75,-100,81,76,56}, 53), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-44,-77,-100,117,112,39,9}, 179), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{0,-4,-45,-85,-109,101,108,97,60,8}, 101), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{47,31,-5,-55,-77,-113,106,74,28,6,-32,-39,-52}, 75), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-14,-35,-82}, 153), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-111,119,87,52,29,-22,-54,-110,-115,127}, 213), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{119,86,32,26,-28,-44}, 22), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{88,-29,-58,-79,-127,97,30}, 119) + uid + com.pp.gossiphub.Guard.d(new byte[]{-111,-70,-99,118,95,6,20,-2,-43,-80,-102,96,87,34,95}, 190) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-91,-64,-70,-121,105}, 139), tok), com.pp.gossiphub.Guard.d(new byte[]{121,29,51}, 41), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-16,-82,120,91,58,29,-82}, 210))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{15,57,-33,-1,-100,-75,72,112,20,61,-33}, 93);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{42,-22,-61,-91,-115,99,6,49,11,-93,-61,-94,-108,-106,104,92,40,30,-70,-34,-71,-102,115,21,59,29,-78,-48,-77,-116,97,88,34,31,-92}, 108));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-127,117,75,34,5,32,-9,-39}, 197), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{33,26,-10}, 84), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{68,45,62,23,-15}, 33), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-88,-127,106,67,37}, 205), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-61,-75,-117,107,72,33,14,-18,-10,-87,-109}, 177), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{108,75,50,18,-54,-48,-74,-124,120,83,42,29}, 25), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-69,-98,105,79,21,10,-25,-46,-88,-111}, 206), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{121,82,42,46,-12,-54,-72,-124,111,78,57}, 20), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-79,-121,101,69,90,51,24,-8}, 195), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{78,62,30,-4,-35,-70,-109,113,107,49,11}, 60), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{40,28,-4,-46,-77,-104,113,87,13,20,-3,-50,-89,-127}, 90), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{20,-3,-50,-89,-127}, 113), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-38,-70,-104,121,86,63,29,-57,-45,-77,-125,125,80,55}, 160), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{45,27,-7,-39,-66,-105,124,92,8,23,-31}, 95), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{92,48,10,-28,-62,-118,-122,118,86,52,21,-30,-53,-87,-77,106,94}, 58), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-50,-78,-103,97,85,35,22,-37,-62,-74}, 171), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{1,33,5,-24,-49,-89,-101,98,85,106}, 46) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{12,43,19,16,-16}, 34), tok), com.pp.gossiphub.Guard.d(new byte[]{120,6,50,-58,-20}, 40), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{-14,-80,102,89,56,27,-88}, 208))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{30,46,-50,-20,-115,-86,89,99,5,42,-50}, 76);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{-57,-63,-42,-78,-104,120,27,46,22,-72,-38,-73,-121,127,19,57,20,-23,-113,-68,-120,104,78,47,4,-19,-61,-24}, 129));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{113,8,-17,-34,-88,-118,55}, 94) + uid + com.pp.gossiphub.Guard.d(new byte[]{-5,-98,96,93,63}, 213), tok), com.pp.gossiphub.Guard.d(new byte[]{86,117,27}, 17), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-23,-62,-85,-115}, 101), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-116,-87}, 195);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-47,-5,-119,-93,94,104,11}, 159);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{22,12,-32,-62,-45,-69,-35,104,84,122,11,-3,-45,-77,-112,121,19,57,20,-23,-127,-18,-82,100,78,41,2,-88,-50,-88,-111,97,81,44,4,-12,-65,-35,-78,-110,117,95,58,12,-2,-39,-69,-38}, 67);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{39,15,-30,-47,-87}, 69), com.pp.gossiphub.Guard.d(new byte[]{-68,-102,-4,-35,63,16,119,87,-74,-109,-12}, 140));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{31,-15,-56,-81,-119}, 113), com.pp.gossiphub.Guard.d(new byte[]{-105,-9,-45,48,20,117,80,-78,-83,-114,-21}, 167));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-89,-101,112,89,52,4}, 213), com.pp.gossiphub.Guard.d(new byte[]{-92,-126,-28,-59,39,24,127,95,-66,-101,-4}, 148));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{71,58,25,-4,-40,-16,-58,39,65,47,23,-31,-48,-74,-114,114,122,16,58,19,-12,-35,-75,-99,118,70,60,7,-67,-47,-66,-99,32,88,124,67,-5,-40,-90,-126,98,69,49,23,-84,-46,-79,-115,-112,122,12,115,31,-5,-51,-71,-107,119,70,49,0,-67,-103,-76,-118,104,76,57,7,-2,-128,-25,-125,105,70,49,14,-25,-49,-76,-84,-47,126,83,53,28,-16,-33,-8,-105,101,68}, 47), com.pp.gossiphub.Guard.d(new byte[]{-123,-92,84}, 194), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-14,-38,-73,-99,116,92}, 148));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{88,50,25,-28,-34}, 58), com.pp.gossiphub.Guard.d(new byte[]{28,-16,-41,-82,-118}, 114), com.pp.gossiphub.Guard.d(new byte[]{-54,-72,-107,126,81,39}, 184)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{75,35,4,-4,-38,-76,-92,112,92,58,11}, 56), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{56,29}, 87), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-92,-121,123,65}, 183), com.pp.gossiphub.Guard.d(new byte[]{42,-20,-43,-91,-72,-116,116,72,34,90,-17,-35,-91,-97,115,93,48,19,-27,-39,-96,-128,45,74,42,3,-27,-51,-93,-56}, 99));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{51,18,-34,-52,-41,-82,-94,112,82,57}, 67), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{82,49,18,-49,-38,-89,-119}, 51), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{116,93,46,7,-31}, 17), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{5,-26,-54}, 112), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{70,36,22,22,-3,-40,-125,-110,126}, 34), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{39,62,19,-8,-29,-78,-98}, 64), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-90,-108,114,126,74,52,19,-11,-27,-67,-103,110,69}, 194), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{58,19,-31,-36,-68,-106}, 87), method == null ? com.pp.gossiphub.Guard.d(new byte[]{67,11,62,13,-11}, 33) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-47,-74,-101,93,72,36}, 165), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{29,-32,-57,-94,-126,42,0,97,29,-4,-122,-89,-122,108,10,39,16,-16,-52,-17,-112,117,122,77,41,82,-12,-44,-85,-99,121,82,48,6,-67,-47,-66,-99,32,79,61,5,-92,-58,-95,-104,40,68,48,29,-82,-55,-92,-103}, 117), com.pp.gossiphub.Guard.d(new byte[]{61,-61,-8,-98}, 109), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-93,-128}, 204), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-54,-68,-97,99,89}, 175), com.pp.gossiphub.Guard.d(new byte[]{1,9,-16,-60,-88,-118,102,1,51,58,12,-21,-39,-87,-38,107,93,36,6,-6,-38,-96,-105,63}, 72));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{60,25}, 83), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{66,52,23,-21,-47}, 39), com.pp.gossiphub.Guard.d(new byte[]{61,-23,-57,-89,-120,102,2,53,15,95,-20,-40,-67,-104,114,25,40,22,-17,-40,-79,-99,102,17,55,14,-6,-56,-69,-118,115,9,59,2,-12,-45,-95,-111,44,1,16,51,27,-4,-49,-66,-38,109,74,46,86,-12,-45,-78,-101,127,30}, 104));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
