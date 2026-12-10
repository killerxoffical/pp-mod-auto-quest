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
    private static final byte XOR_MASK = (byte) -68;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{114,16,-86,14,-107,-76,83,65,-25,-83,92,-47,-116,-24,101,21,23,-102,105,60,-6,-1,59,4,55,-24,-72,37,56,-6,-104,-67};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{72,82,42,104,-76,-14,-3,115,-59,91,-27,-91,27,-2,47,32,-27,-31,8,13,-18,14,42,30,-84,113,70,-75,122,117,52,6};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{104,95,41,122,39,35,66,67,-39,-44,91,-58,-99,118,26,-19,32,-61,-116,27,39,-110,-7,93,90,-87,37,-79,-98,39,-65,97};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{-33,-84,-89,-1,-88,-81,-56,-118,-101,-120,113,96,96,127,107,71,2,82,94,44,33,33};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{108,-50,-33,24,96,-12,56,21,87,-8,49,55,-42,-83,-107,29,58,97,4,-83,-92,5,0,92};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{117,13,37,-82,-112,-12,-42}, 38)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-44,-38,-73,-128,126,89,43,35,-20,-62,-94,-116,108,91,51,72,-3,-55,-81}, 149));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{64,52,3,-32,-37,-65,-113,110,89,103,9,-11,-43,-90}, 50));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-38,-91,-124,127,0,61,30,-28,-46,-80,-96,104,85,49}, 178));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{72,75,42,13,-17,-107,-86,-117,119,79,47,61,-5,-64,-90}, 32));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{13,48,-41,-14,-98,-80,-83,81,101,5}, 69));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{31,127,91,-91,-102,-25,-40,41,23}, 46), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{-50,-84,-58,117,73,39,18,-83,-61,-81,-124,-115,113,84,56,85,-30,-55,-73,-124,115,81,122,43,-30,-34,-93,-118,106,111,62,2,-18,-50,-83}, 170),
                com.pp.gossiphub.Guard.d(new byte[]{123,91,115,14,-12,-40,-81,-42,118,88,49,6,-4,-37,-75,-34,119,94,34,31,-18,-50,-25,-80,119,73,54,1,-25,-22,-92,-116,-113,123,79,47}, 31),
                com.pp.gossiphub.Guard.d(new byte[]{80,61,28,-66,-36,-81,-104,126,66,33,71,-5,-46,-92,-106,112,81,35,21,-27,-79,-13,-114}, 51),
                com.pp.gossiphub.Guard.d(new byte[]{-95,-120,40,66,45,23,-22,-44,-94,-15,-110,110,76,52,9,-4,-36,-7,-102,102,68,55,92,-14,-33,-67,-117,35,97,42,3,-25}, 200),
                com.pp.gossiphub.Guard.d(new byte[]{91,56,27,-69,-57,-92,-101,119,68,97,29,-20,-62,-81,-126,102,71,44,72,-42,-59,-83,-122,73,79,80,53}, 56),
                com.pp.gossiphub.Guard.d(new byte[]{-73,-115,113,14,92,63,19,-27,-46,-65,-41,104,94,56,16,-70,-29,-69,-97,117}, 195)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-5,-125,96,94,51,64,-3,-56,-96,-115,37,90,60,6,-14,-48,-73}, 212)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{27,28,-20,-49,-82,-104,89,65,35,92}, 79))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{67,68,52,23,-10,-64,-127,-103,107,20}, 23).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-74,-56,-91,-103,118,27,32,23,-3,-42,-32,-125,108,92,56}, 153)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{-49,-70,-114,98,68}, 169))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{61,12,-11,-102,-68,-122,57,95,61,30,-32}, 90))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{91,50,14,-13,-6,-38}, 35))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{114,78,44,20,-23,-36,-68}, 30))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-90,-122,121,80,80,45,24,-8}, 195))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-33,-69,-109,99,90,44,30,-8,-39,-85,-99,109}, 179))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{75,47,7,-9,-62,-84,-123,104,112,81,54}, 39))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-90,-128,106,87,47,11,-31}, 202))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-35,-13,-128,-56,60}, 136));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-87,-108,117,64,48,16,-83,-41,-18,-69,-97,105}, 200));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-6,-102,-85,33,19}, 175)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{117,90,58,21,-5,-42,-2,-123,125,66,34}, 22));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{120,2,40,-91,-107,-13,-45}, 43));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{30,62,-49,-123,-1}, 75)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-6,-128,-90,43,23,113,85}, 169));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{82,127,30,0}, 31).getBytes(com.pp.gossiphub.Guard.d(new byte[]{110,14,63,-75,-113}, 59)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{118,48,29,-8,-23,-111,-71,37,3,99}, 62));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{10,12,-31,-4,-19,-107,-67,41,15,111}, 66)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-13,-108,-93,32,109,15,47,-92,-6,-126,-85,84,19,21,5,-25,-58,-88,-114,-104}, 178));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{17,42,-35}, 80)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{105,15,60,-76,-128}, 60));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{-54,-11,-98,120,76}, 188))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{-3,-109,-96,40,28}, 168));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{-45,-96,-128,107,69,44,68,-29,-37,-88,-120}, 176));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{56,-40,-19,-25,-47}, 109)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{16,-28,-39,-93,-118,82,69,47}, 114), "");
    }

    private static volatile String sCachedDeviceId = null;

    private static String normalizeHwVal(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.isEmpty()) return "";
        String tl = t.toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{64,58,24,-4,-34,-89,-127}, 53).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{26,-26,-34,-67}, 116).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{112,82,50,30}, 30).equals(tl)
                || "0".equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{109,76,-85,-118,-23,-56,39,6,101,68,-93,-126,-31,-64,63,30}, 93).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{-119,-23,-59,37,1,97,69,-91,-119,-23,-114,108,78,40,14,-20}, 185).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{91,-70,-103,-8,-41,54,21,116,83,-78}, 107).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{-58,-81,-108,108,126,74,56,24}, 163).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-30,-62,-81,-118,102,65,39,20,-14}, 142).equals(tl)) {
            return "";
        }
        return t;
    }

    private static String getSysProp(String key) {
        try {
            Class<?> sp = Class.forName(com.pp.gossiphub.Guard.d(new byte[]{92,50,31,-24,-42,-79,-109,56,90,39,93,-63,-56,-93,-101,107,64,28,25,-27,-39,-83,-107,114,76,33,16}, 61));
            java.lang.reflect.Method m = sp.getMethod(com.pp.gossiphub.Guard.d(new byte[]{-22,-55,-65}, 141), String.class, String.class);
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
            br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{-92,-38,-69,-121,100,9,38,20,-10,-53,-81,-122,-112}, 139)));
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.startsWith(com.pp.gossiphub.Guard.d(new byte[]{55,6,-16,-56,-95,-77}, 68))) {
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
                    sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{74,-66,-97,-76}, 111), b & 0xff));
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
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{3,-26,-42,-79,-110,-112,110,29,46,20,-76,-37,-73,-104,98,27,39,22,-32,-40,-79,-125,96,66,119,75,-17,-54,-96,-120,38,2,105,78,-81,-122,-5,-1}, 100)
                    + com.pp.gossiphub.Guard.d(new byte[]{-23,-56,-72,-101,120,70,56,71,-12,-54,-22,-112,103,83,41,62,18,-13,-45,-32,-38,124,91,63,25,-75,-109,-2,-33,60,23,116,78}, 142)
                    + com.pp.gossiphub.Guard.d(new byte[]{80,51,5,-80,-128,-67,-108,127,4,46,12,-2,-50,-91,-128,119,12,49,14,-29,-81,-111,-82,-103,105,83,56,20,-56,-40,-96,-103,113,87,35,80,-67,-112,-30,-120,110,92,102,6,-14,-54,-87,-33,35,71,34,8,16,-66,-102,-15,-42,55,30,99,87}, 51)
                    + com.pp.gossiphub.Guard.d(new byte[]{72,43,29,-88,-120,-75,-100,119,12,32,13,-17,-4,-43,-14,-111,118,89,59,20,-4,-122,-6,-112,118,68,56,19,-22,-127,-82,-123,111,10,123,86,-88,-62,-96,-110,44,76,52,12,19,-91,-99,-71,-104,114,86,120,80,-69,-104,-7,-44,41,17}, 43)
                    + com.pp.gossiphub.Guard.d(new byte[]{-46,-90,-106,98,17,125,0,-82,-118,-94,-118,103,76,117,69,-13,-42,-95,-111,105,68,57,125,94,-21,-35,-73,-113,124,5,117,45,-53,-106,-114,-40,51,23,111,65,-23,-51,-65,-117,38,91,62,21,-15,-63,-82,-51,116,83,90,44,14,-77,-117,-11,-118,125,67,34,28,-6,-44,-95,-82,99,92,47,4,-24,-123,-78,-124,100,7,116,91,-85,-57,-89,-105,47,113,75,49,16,-69,-58,-7,-112,114,87,49,84,-66,-36,-15,-63,52,14,40,15,-29,-59,-23,-49,42,11,104,67,-72,-126}, 181)
                    + com.pp.gossiphub.Guard.d(new byte[]{3,30,-22,-99,-13,-97,123,77,57,88,-6,-38,-73,-110,126,30,36,2,-2,-126,-30,-101,122,118,36,15,-10,-6,-84,-108,93,64,46,60,22,-14,-50,-5,-56,39,23,51,19,-29,-101,-67,-121,125,92}, 96);
            p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{-92,-125}, 215), com.pp.gossiphub.Guard.d(new byte[]{-67,-52}, 144), cmd });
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
            String[] parts = out.split(com.pp.gossiphub.Guard.d(new byte[]{-117,-24,-55}, 166), -1);
            String s0 = parts.length > 0 ? normalizeHwVal(parts[0]) : "";
            String s1 = parts.length > 1 ? normalizeHwVal(parts[1]) : "";
            String soc = parts.length > 2 ? normalizeHwVal(parts[2]) : "";
            String cid = parts.length > 3 ? normalizeHwVal(parts[3]) : "";
            String ukeyRaw = parts.length > 4 ? parts[4].trim() : "";
            String ukey = "";
            if (ukeyRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-55,-65,-111,105,94,103,91}, 191))) {
                int a = ukeyRaw.indexOf(com.pp.gossiphub.Guard.d(new byte[]{25,-17,-63,-71,-114,55,11}, 111)) + 7;
                int b = ukeyRaw.indexOf('"', a);
                if (b > a) ukey = normalizeHwVal(ukeyRaw.substring(a, b));
            }
            String anchor = parts.length > 5 ? normalizeHwVal(parts[5]) : "";
            String combined = s0 + "|" + s1 + "|" + soc + "|" + cid + "|" + ukey;
            if (!s0.isEmpty() || !s1.isEmpty() || !soc.isEmpty() || !cid.isEmpty() || !ukey.isEmpty()) {
                return combined;
            }
            if (!anchor.isEmpty()) {
                return com.pp.gossiphub.Guard.d(new byte[]{-46,-4,-110,-54}, 147) + anchor;
            }
            String newAnchor = java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.US);
            try {
                Process pW = Runtime.getRuntime().exec(new String[] {
                        com.pp.gossiphub.Guard.d(new byte[]{26,-3}, 105), com.pp.gossiphub.Guard.d(new byte[]{67,-18}, 110), com.pp.gossiphub.Guard.d(new byte[]{110,79,53,21,-18,-33,-8,-48,51,70,115,83,-75}, 30) + newAnchor + com.pp.gossiphub.Guard.d(new byte[]{70,-96,-95,-98,-14,-104,122,78,56,87,-5,-39,-74,-107,127,29,37,29,-1,-127,-29,-100,123,117,37,0,-9,-7,-83,-109,92,67,47,3,23,-15,-49,-4,-35,60,25,59,31,-5,-38,-80,-45,36,5,100,79,-95,-55,-83,-97,107,6,36,8,-27,-60,-88,-52,118,76,48,112,80,-19,-52,-124,-106,113,72,8,30,-30,-21,-78,-100,114,88,32,28}, 97)
                });
                pW.waitFor();
            } catch (Throwable ignored) {}
            return com.pp.gossiphub.Guard.d(new byte[]{47,-61,-17,-15}, 110) + newAnchor;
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
        String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{84,42,74,-31,-51,-82,-108,-47,109,88,46,18,-5,-43,-74,-104}, 38));
        String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-31,-35,-1,-125,106,92,36,13,-25,-60,-90}, 147));
        String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{102,27,-2,-43,-22,-128,102,84,40,3,26,-19,-110,-81,-108,121,9,119,4,-13,-57,-67,-110,126,110,62,26,-29,-49,-87,-103}, 73));
        String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-126,-65,-110,121,6,42,11,-23,-58,-81,-52,111,76,35,61,18,-10,-116,-12,-98,124,78,62,21,-16,-101,-80,-101,117}, 173));
        String cpuS = readCpuSerialSafe();
        String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-125,-81,-117,125,73,104,10,-22,-57,-94,-114,46,84,82,46,82,-78,-53,-86,-90,116,95,38,42,-4,-60,-115,-112,126,76,38,2,-2}, 172));
        return wv.isEmpty() && sBoot.isEmpty() && sNo.isEmpty() && soc.isEmpty() && cid.isEmpty() && cpuS.isEmpty() && anc.isEmpty();
    }

    @SuppressLint("HardwareIds")
    public static String getLegacyDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-59,-95,-123,99,67,60,4}, 176);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-99,-68,71,98,25,90,-5}, 205) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{77,99,16,88,-84}, 24)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{18,53,-52,-106}, 94));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-108,-32,-35,86}, 177), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{117,16,39,-69,-123,-28,-61,34,1,96,95,-66,-99,-4,-37,58,25,120,87,-74}, 57);
        }
    }

    public static String getDeviceId(Context ctx) {
        if (sCachedDeviceId != null) return sCachedDeviceId;
        try {
            String wv = getWidevineIdHex();
            String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{51,15,81,-4,-46,-77,-113,52,74,61,5,-1,-44,-72,-99,125}, 65));
            String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{55,11,-83,-47,-92,-110,-106,127,81,50,20}, 69));
            String vb = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{73,53,87,-6,-40,-71,-127,58,69,48,28,-11,-37,-81,-61,104,66,45,12,-5,-45}, 59));
            String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{102,27,-2,-43,-22,-128,102,84,40,3,26,-19,-110,-81,-108,121,9,119,4,-13,-57,-67,-110,126,110,62,26,-29,-49,-87,-103}, 73));
            String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{119,4,-17,-58,-5,-111,126,94,51,4,-95,-64,-95,-120,104,69,35,87,-87,-63,-95,-107,107,66,37,112,29,-12,-40}, 88));
            String ufs = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-105,-92,-113,102,27,49,30,-2,-45,-92,-63,126,72,42,69,-19,-51,-79,-113,102,65,108,23,-17,-55,-53,-127,-114,121,73,51,24,-12,-24,-72,-128,121,81,55,3}, 184));
            String cpuS = readCpuSerialSafe();
            String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{51,95,59,13,-7,-104,-70,-102,119,82,62,94,-28,-62,-66,-62,34,91,58,54,-28,-49,-74,-70,108,84,29,0,-18,-4,-42,-78,-114}, 28));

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
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-55,-24,-101,-66,69,7,47}, 153) + wv + "|" + sBoot + "|" + sNo + "|" + vb + "|"
                    + soc + "|" + cid + "|" + ufs + "|" + cpuS + "|" + anc + "|" + rootHw + "|"
                    + Build.BOOTLOADER + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|"
                    + Build.BOARD + "|" + Build.HARDWARE + "|" + Build.BRAND + "|"
                    + Build.DEVICE + "|" + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{18,50,-61,-119,-5}, 71)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-17,-118,-79,45}, 163));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{49,3,96,41}, 20), dig[i] & 0xff));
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
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-28,-98,-76,57,1,103,71}, 183));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{46,-39,-6,-106,-90,78,5,42}, 125).getBytes(com.pp.gossiphub.Guard.d(new byte[]{37,-37,-24,-32,-44}, 112)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-98,-66,79,5,127}, 203)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{-28,-113,-74,121}, 168) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{82,84,57,20,-59,-3,-107,-63,39,7}, 26));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{-6,-68,-111,108,125,5,45,-71,-97,-1}, 178)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{13,35,-48,-104,-20}, 88)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-112,-28,-63,106}, 181), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{12,-21,-27,-75,-112,103,105,57,29,-16}, 124), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{77,40,9,-42,-51,-86,-121,108,72}, 44), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-54,-87,-118,87,82,47,1}, 171), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-18,-55}, 149) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-59,-96,-127,94,65,83,50,18,-21,-28,-88,-100,107,82,34}, 164), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-93,-126,99,64,89,60,17,-2,-27,-75,-111,116,83,59,7,-10,-63,-114,-102,124,65,35}, 194), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-24,-53,-92,-71,118,65,34,14}, 137), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{50,21}, 73) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-17,-50,-126,-112,115,74,6,20,-2,-43}, 159), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{89,52,21,-54,-47,-66,-109,120,92}, 56), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{65,92,61,34,-23,-46,-66}, 32), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{21,-16,-47,-114,-105,110,67,40,51,-25,-61,-86,-115,105,85,32,23,-36,-56,-78,-113,-111}, 116), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{-27,-64,-95,-66,97,115,82,50,11,-60,-56,-68,-117,114,66}, 132), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{45,8,-23,-10,-69,-126,103,73}, 76), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-22,-55,-121,-101,126,69,11,31,-5,-46}, 154), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-69,-88,115,88,53,26,-2}, 154), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-103,70,77,62,18}, 188), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{53,16,-15,-18,-73,-114,99,72,19,7,-29,-54,-83,-119,117,64,55,60,-24,-46,-81,-79}, 84), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-126,95,126,82,49,19,-20,-27,-85,-99,100,83,33}, 163), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{35,2,-29,-64,-51,-72,-99,119}, 66), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{30,62,-49,-123,-1}, 75));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{61,-45,-32,-24,-36}, 104));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-13,-46,-77,-80,107,64,45,2,-26}, 146))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-109,80,91,36,8}, 178))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{78,45,14,-45,-59,-85,-124,109}, 47))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-81,-114,111,116,35,13,-41,-45,-87,-114,97,77}, 206))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-93,-128,-116,120,90,41,31,-22,-48,-120,-126,122,95,54,28}, 130))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-117,88,82,42,15,-26,-52,-98,-123,-121,110}, 170))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{93,56,25,-58,-33,-74,-101,112,107,63,27,-14,-43,-95,-99,104,95,20,0,-6,-57,-87}, 60))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{32,3,28,-63,-36,-80,-105,117,78,7,5,-13,-58,-79,-121}, 65))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{9,-28,-59,-102,-105,102,67,45}, 104))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{75,47,6,-31,-51,-79,-124,95,116,91,36}, 39))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-11,-57,-77,-119,-103,119,88,56,36,-5,-51}, 131))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-33,-66,-78,96,67,58,54,-28,-50,-91}, 175), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-117,88,65,36,9,-26,-3,-83,-119,-100,123,83,47,30,-23,-26,-78,-124,121,91}, 170), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{121,84,34,28,-30,-42}, 24), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{22,-22,-63,-71,-99,107,94,19,10,-2}, 115), 0L);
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{4,-29,-19,-67,-104,127,113,33,5,-24}, 116), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-62,-95,-126,95,120,95,48,25,-60,-42,-80,-101,114,88,38,17,-32,-19,-69,-125,96,64}, 163), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{39,6,-16,-54,-76,-124}, 70), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-26,-38,-79,-119,-115,123,78,3,26,-18}, 131), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-28,-120,104,70,41,3,-31,-5,-89,-121,119,73,92,59,14,-77}, 203) + devId + com.pp.gossiphub.Guard.d(new byte[]{63,90,60,1,-29}, 17), tok), com.pp.gossiphub.Guard.d(new byte[]{107,14,62}, 44), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-128,-98,-120,-117,106,77,126}, 162))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-18,-54,-92,-121,109,67}, 140), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{7,-15,-46,-95,-98,126}, 117), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{47,-14,-48,-85,-41,114,80,34,26,-15,-44,-16,-122,125,13,60,14,-8,-60,-87,-119,99,75,48,15,-5,-127,-94,-66,-112,115,89,63,90,-5,-63,-9,-73,113,89,58,28,-65}, 123) : (com.pp.gossiphub.Guard.d(new byte[]{-26,-92,-106,-106,125,88,124,57,-5,-41,-74,-110,114,15,116}, 162) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{58,-56,-4,-124,-82}, 106).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{63,-63,-2,-104}, 111));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{68,22,18,45,-52,-25,-5,-72,113,71,58,30,-12,-126,-127,-101,105,89,56,0,-20,-62}, 28), com.pp.gossiphub.Guard.d(new byte[]{-1,-113,-71,79,99}, 175));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-117,-118,107,66,54,17}, 202), com.pp.gossiphub.Guard.d(new byte[]{23,-27,-60,-65,-101,114,81,59,7,-30,-62,-28,-128,122,71,41}, 118));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-109,-106,97,81,111,32,-25,-6,-48,-87}, 198), com.pp.gossiphub.Guard.d(new byte[]{38,-59,-8,-101,-94,60,115,35,7,-24,-62,-65,-59,56,6,119}, 118));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-7,-74,-106,99,83,59,0,-66,-26,-88,-128,106}, 186), com.pp.gossiphub.Guard.d(new byte[]{-63,-49,-82,-111,117,88,59,13,-15,-40,-72,-38,126,64,61,31,-85,-113,-83,-123,109,89,57,12,-4,-102,-109,-79,66,14,122}, 160));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{125,19,32,-88,-100}, 40)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{-39,-29,-65,-105,106,73,44,89,-96}, 162) + code + com.pp.gossiphub.Guard.d(new byte[]{-4,-51,107,95,62,4,-8,-117,-14,-59,78,113,16,51,-94}, 208) + code + com.pp.gossiphub.Guard.d(new byte[]{25,39}, 59);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{-107,-117,-72,48,4}, 192)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-115,-111,-123,120,95,58,75}, 175))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{-22,-110,-112,-122,121,88,59,72,-77}, 145) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-43,-81,-107,116}, 187).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{19,-3}, 122))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-16,-36}, 153), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{-83,-98,126,65,117}, 204) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{73,111,28,84,-96}, 28));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{-73,-125,98,64,60}, 210))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{122,76,47,19,-23}, 31));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{83,56,15,-24,-37,-66,-99}, 62), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{94,119,24,49,-37,-23,-112,-84,90,97,5,35}, 27))) return com.pp.gossiphub.Guard.d(new byte[]{-126,-117,100,77,47,66,-32,-52,-51,-69,-100,120,66,122,28,-32,-34,-91,-127,103,29,114,34,-25,-58,-70,-114,100,11,62,6,-88,-12,-81,-126,106,3,11,15,-82}, 199);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{55,-36,-15,-122,-94,82,98,4,62,-42,-18,-120,-77,75,96}, 114)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{87,115,10,58,-42,-16,-100,-88,90,122,19,58,-36,-18,-109,-67,75,105,9,37,-34,-32,-119,-85,85}, 30)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{4,34,-35,-21,-123,-95,67,121,21,37,-48,-15,-106,-81,-83,90}, 77))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{117,53,12,-8,-44,-66,-110,53,81,62,19,-8,-36,-17,-127,127,12,59,11,-6,-37,-80,-119,119,64,109}, 60);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-2,-115,-90,77,122,20,34,-47,-14,-105,-112,-84,89}, 169))) return com.pp.gossiphub.Guard.d(new byte[]{-53,-37,-86,-117,96,89,39,16,-77,-33,-92,-125,123,14,47,9,-85,-53,-67,-56,107,67,36,23,-9,-126,-9,-64,-100,118,92,46,26,-7,-51,-67,-123,101,27}, 155);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-124,-65,73,107,15,33,-37,-26,-113,-96,73,83}, 171))) return com.pp.gossiphub.Guard.d(new byte[]{46,-15,-39,-70,-119,124,24,50,24,-31,-47,-95,-46,112,16,57,15,-31,-59,-81,-54,108,69,38,15,-23,-124,-94,-122,101,82,90,45,14,-78}, 126);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{32,-36,-3,-114,-67,78,96,20,51,-54,-2,-99,-83,74,118,17,55}, 116))) return com.pp.gossiphub.Guard.d(new byte[]{-27,-65,-128,46,64,45,5,-13,-119,-87,-109,114,64,41,19,-10,-46,-18,-1,-87,124,85,47,90,-8,-104,-70,-97,123,65,39,23,-79,-47,-95,-118,45,88,57,19,-87,-55,-96,-121,108,74,109}, 177);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{16,26,-20,-48,-75,-120,105,80,55,25,-74,-47,-79,-99,123,84,52}, 96))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-2,-66,-124,112,86,50,1,-12,-112,-99,-70,73,110,107,26,-20,-38,-86,-113,118,87,42,13,-17,-128,-37,-69,-109,117,94,62,87,-72,-25,-93,-105,120,90,33,25,-80,-1,-98,-51,64,99,26,73,-38,-13,-126,-89,36,81,55,13,-27,-20,-98,-76,-110,59,124,48,10,-14,-44,-76,-121,118,18,18,31,-31,-35,-94,-128,110,4}, 184);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{94,124,8,37,-45,-10,-107,-89,87,117}, 26);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{76,75,50,86,-12,-41,-80,-99,100,94,59,78,-31,-61,-84,-125,103,8,97,70,-9,-63,-89,-121,100,77,17}, 25);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-35,-82,-121,99,88,46,4,-24,-58,-92,-125,90,73,44,6,-28}, 176), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{118,91,48,22,-29,-45,-69,-107,125,81,52,47,-30,-53,-66,-97,106,77,44}, 27), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{-4,-84,-117,58,80,43,87,-11,-64,-90,-127,119,95,36,3,-9,-115,-71,-123,110,76,58,71,-21,-60,-83,-115,118,68,46,62,16,-2,-39,-11,-38,73,84,50,23,-26,-47,-13,-122,99,73,111,15,-22,-51,-94,-124,41,91,47,9,-9,-48,-81,-101,47}, 189);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-63,-22,-125,-89,92}, 140), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-38,-76,-128,118,65,37,47,-7,-53,-65,-97,98,69,39,55,-28,-55,-95,-127}, 182), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{62,27,-1,-17,-67,-117,124,89,34,24,-20,-52,-104,-112,96,86,48,11,-18,-50,-32,-67,-110,120,94}, 83), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-63,-76,-71,99,75,49,1,-28,-1,-54,-82,-103,125,79,63}, 168), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-95,-115,127,79,58,28,-40,-60,-80,-115,111,70,30,9,27}, 205), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{5,-23,-45,-93,-106,112,124,52,4,-14,-20,-41,-78,-110,68,84,56,21,-14}, 105), com.pp.gossiphub.Guard.d(new byte[]{-7,-60,57}, 203)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{110,94,54,28,-7,-60,-77,-86,122,92,38,20,-29}, 28), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-63,-85,-108,108,77,47,62,26,-62,-55,-87,-106}, 165), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{117,111,26,60,-56,-2}, 32), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{-67,-108,-103,-113,112,84,51,86}, 157) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-45,-69,-107,113,94,52,20}, 182), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{-36,-71,-127,81,91,41,25,-7,-64,-89,-119,89,70,43,7,-25}, 177), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{75,55,9,-16,-34}, 63), com.pp.gossiphub.Guard.d(new byte[]{-17,-90,-117,96}, 168));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-59,-1,-118,-84,88,110}, 144), title + com.pp.gossiphub.Guard.d(new byte[]{-9,-124,112,69,38,27,-29,-43,-68,-50,79,89,34,6,-19,-120}, 215) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{14,-27,-7,-95,-122}, 104), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{106,3,-30,-49,-92,-109,-47,116,78,51,21}, 69), tok), com.pp.gossiphub.Guard.d(new byte[]{-32,-125,-79}, 167), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-72,-41,-91,-124,76,71,33,20,-18,-38,-88,-62,97,89,38,6}, 151), tok), com.pp.gossiphub.Guard.d(new byte[]{-48,-13,-127}, 151), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{90,63}, 53), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-15,-44,-71,-106,97}, 150), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{120,38,-16,-61,-94,-123,54}, 90))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{62,14,-19,-29,-82,-118,125,89,35,19}, 95), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{-54,-70,-103,87,82,54,1,-27,-41,-89}, 171))) return wrap.toString();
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{104,71,9,25,-4,-61,-115,-99,121,76}, 24), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{69,32,1,-34,-55,-37,-127,-119,115,80,63,23}, 36), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{73,36,5,-38,-42,-90,-124,115,69,76,54,34,-24,-44,-79,-100,118}, 40), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{67,34,3,32,-22,-46,-73,-98,116,102,61,15,-26}, 34), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{124,91,7,3,-7,-34}, 26), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{23,-14,-16,-91,-120,117}, 113), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{2,-10,-62,-84,-107,95,107,71,45,25}, 101), com.pp.gossiphub.Guard.d(new byte[]{-5,-51,-95,-108,96,87,43,61,-11,-49,-44,-69,-109}, 137));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{103,81,53,0,-12,-61,-89,-79,121,67,32,15,-25}, 21), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{116,1,-20,-47,-6}, 75) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-52,-12,-119,-83}, 156), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{126,82,10,0,-4,-39,-76,-98}, 23), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{9,-1,-33,-86,-110,101,93,11,7,-3,-38,-75,-127}, 123), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{-31,-37,-78,-120,114,122,77,2,21,-11}, 132), com.pp.gossiphub.Guard.d(new byte[]{32,4,97,64}, 19))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-67,-94,117,95,5,13,-9,-36,-77,-101}, 160), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{-51,-88,-119,86,90,34,0,-9,-63,-80,-118,94,84,80,53,24,-14}, 172), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{39,6,-25,-4,-74,-114,107,122,80,2,25,-29,-54}, 70), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{22,109,82}, 36);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{42,3,-20,-59,-89}, 79), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-20,-47,-77}, 153), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{120,82,41,9,-12,-42,-81,-86,122,82,63,20}, 28), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-85,-121,114,72,33,59,-25,-57,-73,-119,-100,123,98,53,31}, 201), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{85,63,30,-2,-57,-112,-100,104,95,46,30}, 52), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-12,-45,-68,-107,80,66,36,15,-18,-60,-70,-115,116}, 147));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-89,-66,-109,120,99,50,30}, 192), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{72,39,24}, 35), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{20,-24,-33,-89,-97,105,88,21,8,-4}, 113), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{120,78,40,24,-20,-34,-71,-101,75,87,51,8,-29}, 28), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{47,14,-8,-62,-68,-116}, 78), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{123,20,-13,-36,-75,-100,32,71,63,4,-28}, 84), tok), com.pp.gossiphub.Guard.d(new byte[]{-11,-108,-92}, 178), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{96,15,-3,-36,-108,-97,121,76,38,18,-32,-118,-87,-111,110,78}, 79), tok), com.pp.gossiphub.Guard.d(new byte[]{60,-33,-19}, 123), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{49,109,57,4,-5,-34,-17}, 19))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{71,33,9,-22,-52,-98,-108,-102,114,88,59,9,-5,-44}, 38), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{30,41,-56,-11,-113,-87,78,106}, 77);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{119,51,8,-2,-35,-85,-111,99,79,117,4,-31,-35,-91,-107,108,90,36,3,-27,-118,-67,-102,110,65,34,1,-15,-57,-91,-50}, 62);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-58,-18,-101,-95,88,116,12,40,-63,-21}, 144);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{127,46,9,-4,-38,-82,-110,124,4,53,3,-12,-52,-53,-2,-111,115,88,49,28,-4,-103}, 44);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-78,-111,77,80,37,27,-26}, 212), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-35,-72,-90,115,82,47}, 187), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-57,-94,-128,-102,127}, 161), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-116,-88,74,115,14,56,-37}, 207);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{14,14,-12,-64,-90,-126,113,68,96,60,17,-13,-38,-78,-99,108,74,54,2,-4,-37,-67,-46,124,89,60,29,-28,-62,-84,-60}, 72);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-96,-101,118,94,58,30}, 211).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{3,42,9,-22,-57,-78,-120,113,87,121,17,-24,-57,-47,-117,-115,35,80,63,0,-91}, 44) : com.pp.gossiphub.Guard.d(new byte[]{-86,-59,-96,-127,110,85,81,42,14,-90,-56,-77,-98,118,126,56,34,-3,-57,-70,-95,113,92,61,26,-29,-39,-82,-42,99,66,63,88}, 133);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-14,-37,-76,-99,127}, 151), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{-32,-50,-67,-98,123,68,56,13}, 144), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{109,91,41,9,-23,-44,-118,-99,116,67,39,17,-57,-35,-70,-107,97}, 31), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{-32,-128,-67,89}, 176), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{92,32,13,-20,-64,-126,-114}, 48), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{80,60,35,-7,-34,-79,-99}, 57), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{90,34,0,-9,-63,-80,-118,85,79,84,59,19}, 40), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{113,75,34,24,-30,-54,-67,-92,98}, 20), com.pp.gossiphub.Guard.d(new byte[]{99,89,-66,-99}, 80))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-14,-121,-91,88,112,11,63,-34}, 179);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{-103,-126,98,93,49,29,-26,-40,-77,-114,122,68,35,5,-86,-49,-87,-114,106,64,32,77}, 216));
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
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, idTok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{15,47,-33,-31,-124,-93,90,102,2,44,-49,-27,-5}, 75);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{123,6,-31,-44,-94,-100,33}, 84) + uid + com.pp.gossiphub.Guard.d(new byte[]{-73,-46,-92,-103,123}, 153), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-111,-80,64}, 214), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{20,10,28,-25,-58,-95,-46}, 54))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{42,-61,-14,-105,-85,86,96,3}, 120);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{78,84,56,26,-5,-45,-11,-128,124,18,48,19,-20,-53,-66,-97,43,95,58,13,-11,-122,-95,-123,119,67,35,1,12,-5,-109}, 27));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{95,37,3,-30}, 49).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{14,-13,-35}, 123), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-24,-63,-86,-125,101}, 141), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{76,46,21,-11,-56,-94,-101,94,78,94,51,24}, 40), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{93,49,8,-14,-33,-123,-99,125,65,63,22,-15,-20,-69,-107}, 63), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-83,-115,113,79,38,1,-36,-49,-82,-124,-102,114}, 201), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{53,3,-30,-18,-90,-118,124,94,37,4,-28}, 84), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{87,54,0,-6,-60,-76}, 54), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{72,40,6,-23,-61,-95}, 42), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-17,-51,-91,-75,123,77,38,21,-22,-54}, 141), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-75,-108,120,65,10,6,-10,-63,-76,-124}, 186), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{92,44,24,-3,-49,-65,-99,71,86,34}, 63), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{36,6,-11,-47,-101,-113,109,70,41,49}, 72), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{42,13,-26,-49,-106,-124,110,69,32,10,-16,-57,-78}, 77), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-4,-98,-66}, 172), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{111,51,-29,-34,-67,-104,37}, 77))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-63,-26,-107,-78,80,121,31,37,-33,-17,-106,-83,85,116}, 147);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{24,28,-11,-41,-65,-99,56,67,57,85,-25,-46,-92,-108,48,75,43,27,-27,-56,-81,-55,106,78,40,1,-19,-51,-91,-49}, 94));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-64,-93,-85,-105,107,89}, 161), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-27,-57,-85,-118,102,70}, 135), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-76,-108,122,108,32,20,-15,-36,-95,-125}, 214), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-62,-31,-126,-81,-86,80,105,3,57,-37,-9,-106,-78,82}, 131);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-50,-47,-79,-124,54,84,55,16,-3,-60,-66,-101,46,69,45,24,-86,-53,-83,-126,104,5,38,2,-20,-49,-91,-69,-47,121,85,40,27,-5,-44,-78,-110,53,86,42,82,-48,-44,-94,-121,99,2}, 154) : (com.pp.gossiphub.Guard.d(new byte[]{27,26,-5,-40,-93,-101,96,19,16,16,-2,-63,-85,-119,54,11}, 90) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{84,58,1,-3,-42,-114,-108,106,88,36,15,-18,-11,-96,-116}, 54), "").trim();
                boolean matchesPerm = !boundId.isEmpty() && boundId.equals(devId);
                boolean matchesLegacy = !boundId.isEmpty() && !legacyDevId.isEmpty() && boundId.equals(legacyDevId);
                if (!boundId.isEmpty() && !matchesPerm && !matchesLegacy) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{55,23,-25,-39,-84,-117,82,65,36,14,-20,-60}, 83), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-123,-96,65,110,21,17,42,-62,-8,-98,-84,80,123,18,41,-39,-5,-112,-71,84,116}, 196);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{80,83,44,1,-8,-62,-65,-54,101,71,36,13,-32,-64,-29,-106,110,0,94,48,18,-24,-45,-65,-117,56,83,51,3,-3,-48,-73,-47,56}, 17) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{59,31,112,34,-5,-63,-72,-126,39,77,45,17,-17,-58,-95,-61,110,78,39,54,16,-67,-43,-88,-38,119,87,35,86,-12,-40,-65,-99,102,85,43,64,-83,-17,-92,-124,125,73,36,18,-91,-59,-89,-113,104,78,31,42,18,-68,-50,-76,-101,113,89,50,91}, 18);
                    return out;
                }
                if (boundId.isEmpty() || matchesLegacy) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-18,-107,-116,123,79,47,84}, 193) + uid + com.pp.gossiphub.Guard.d(new byte[]{100,8,-26,-35,-87,-126,90,64,38,20,-24,-61,-38,-127,-108,120,21,48,10,-9,-39}, 75), idTok), com.pp.gossiphub.Guard.d(new byte[]{-31,-123,-69}, 177), "\"" + devId + "\"");
                    if (matchesLegacy && !legacyDevId.equals(devId)) {
                        httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{52,79,42,29,-27,-59,-6}, 27) + uid + com.pp.gossiphub.Guard.d(new byte[]{-18,-116,-102,121,92,63,2,-59,-35,-67,-127,127,86,49,44,-5,-43,-2,-123,125,66,34}, 193), idTok), com.pp.gossiphub.Guard.d(new byte[]{-9,-109,-79}, 167), JSONObject.quote(legacyDevId));
                    }
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{60,71,34,21,-3,-35,-30}, 19) + uid + com.pp.gossiphub.Guard.d(new byte[]{-125,-81,-113,127,65,36,3,-38,-55,-84,-122,100,76,17,52,14,-13,-43}, 172), idTok), com.pp.gossiphub.Guard.d(new byte[]{62,-40,-8}, 110), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{87,-30,-59,-80,-122,96,29}, 120) + uid + com.pp.gossiphub.Guard.d(new byte[]{97,12,-4,-37,-107,-97,109,85,53,12,-21,-51,-20,-117,115,112,80}, 78), idTok), com.pp.gossiphub.Guard.d(new byte[]{-121,-93,65}, 215), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-7,-128,103,86,32,2,-65}, 214) + uid + com.pp.gossiphub.Guard.d(new byte[]{-24,-118,100,87,55,61,-19,-49,-40,-73,-109,50,81,41,22,-10}, 199), idTok), com.pp.gossiphub.Guard.d(new byte[]{79,107,9}, 31), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-123,-68,-101,98,84,54,75}, 170) + uid + com.pp.gossiphub.Guard.d(new byte[]{-124,-81,-124,105,78,42,75,-18,-48,-83,-113}, 171), idTok), com.pp.gossiphub.Guard.d(new byte[]{-108,-74,86}, 196), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-55,-18}, 134);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-103,-77,65,107,22,32,-61}, 215);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-59,-63,-81,-113,96,78,106,29,-25,-121,-91,-118,106,77,39,2,-12,-65,-54,-78,-36,93,83,43,29,-11,-41,-90,-111,61,18,18,24,-22,-51,-90,-52,98,68,61,13,-11,-56,-96,-112,35,65,46,14,17,-5,-34,-88,-110,117,87,118}, 144);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-26,-58,-81,-114,104}, 138), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-56,-77,-98,118,66,38}, 187), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-122,-79,80,109,23,49,-58,-30}, 213);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-42,-48,-87,-103,124,72,48,12,-18,-106,-91,-122,124,70,52,19,-5,-57,-94,-126,43,94,59,1,-32,-63,-96,-106,102,70,111}, 159);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-44,-32,-107,-109,-86,66,122,26,51,-43}, 130);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{17,4,-29,-22,-52,-76,-120,98,26,47,25,-30,-38,-95,-44,127,93,50,27,-22,-54,-29}, 66);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{29,-8,-26,-68,-107}, 123), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-68,-101,85,69,32,23,-39,-55,-83,-128}, 204), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{78,45,14,-45,-34,-93,-115}, 47), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{22,56,-62,-22,-104,-68,85,118,21,43,-47,-28,-126}, 88);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-86,-113,126,73,107,25,-32,-49,-87,-58,108,74,99,3,-26,-63,-42,-80,-45}, 145);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-28,-97,122,77,53,21,-86}, 203) + uid + com.pp.gossiphub.Guard.d(new byte[]{74,-23,-47,-82,-114}, 100), tok), com.pp.gossiphub.Guard.d(new byte[]{-55,-24,-104}, 142), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-43,-1,-115,-89,82,100,7}, 155);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-106,-110,98,66,59,1,-7,-111,-91,-127,111,91,45,2,-26,-56,-86,-117,99,11}, 216);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-122,-100,-118,117,84,79,124}, 164))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{68,-38,-52,-73,-106,113,2,5,106,77,-83}, 102))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-106,-93,65,124,12,55,-55,-32,-122,-68,72,104}, 215);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{12,27,-18,-49,-78,-107,119,24,50,14,-27,-35,-95,-105,117,16,32,28,-83,-56,-86,-98,104,74,38,21,-32,-124,-79,-105,109,69,76,126,25,-7,-43,-77,-100,124,25}, 95);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{116,28,44,-56,-13,-121,-90}, 58);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{-121,-106,96,71,53,29,-82,-50,-92,-114,105,66,104,1,-25,-52,-88,-122,102,15}, 212));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{74,54,14,-19}, 36).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-127,-100,-67,82,105,21,46,-58,-10,-104,-94,74,114,28,39,-33,-12}, 192);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-11,-80,-111,126,69,33,26,-83,-34,-82,-119,102,90,35,70,-9,-63,-82,-115,119,69,91,126,31,-27,-101,-101,-99,117,94,56,91}, 180);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-6,-104,-86,82,121,28,39,-43,-9,-101,-70,86,118}, 190);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{62,29,-23,-43,-83,-97}, 95), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-45,-79,-127,96,72,40}, 177), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{34,62,16,-62,-50,-66,-101,106,87,57}, 64), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-7,-108,-75,90,97,29,38,-50,-14,-114,-96,67,105,15}, 184);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-108,-73,-105,110,28,58,25,-6,-41,-94,-104,97,20,58,1,-79,-46,-82,-128,99,73,47,69,-19,-63,-76,-121,103,72,38,6,-95,-62,-58,-2,-68,120,86,51,23,-74}, 192) : (com.pp.gossiphub.Guard.d(new byte[]{38,-27,-58,-85,-106,108,85,96,29,31,-13,-46,-66,-98,35,24}, 103) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{5,-23,-48,-86,-121,93,69,37,41,23,-2,-39,-124,-109,125}, 103), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{59,70,33,20,-30,-36,-31}, 20) + uid + com.pp.gossiphub.Guard.d(new byte[]{52,88,54,13,-7,-46,-118,-112,118,68,56,19,-22,-15,-92,-120,37,64,58,7,-23}, 27), tok), com.pp.gossiphub.Guard.d(new byte[]{62,-40,-8}, 110), "\"" + devId + "\"");
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{81,-24,-49,-66,-120,106,23}, 126) + uid + com.pp.gossiphub.Guard.d(new byte[]{57,89,49,20,-13,-46,-87,-80,106,72,58,2,-23,-52,-105,-114,98,11,46,16,-19,-49}, 22), tok), com.pp.gossiphub.Guard.d(new byte[]{65,101,27}, 17), JSONObject.quote(legacyDevId));
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{31,62,-33,-12,-113,-73,76,104,18,48,-62,-6,-111,-76,79,99,1,46,-57,-18,-114}, 94);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-26,-92,-106,-106,125,88,124,14,-12,-37,-73,-126,120,81,122,83,-62,-35,-75,-114,125,72,108,24,-29,-50,-90,-57,111,75,100,2,-27,-64,-87,-79,-48}, 162) : com.pp.gossiphub.Guard.d(new byte[]{-46,-47,-78,-97,122,64,57,76,-30,-39,-23,-118,104,83,43,0,-93,-42,-82,-64,-98,112,82,40,19,-1,-53,-8,-109,115,67,61,16,-9,-97,-16,-84,97,67,56,10,-23,-35,-24,-90,98,72,45,13,-94,-43,-81,-1,-117,115,94,50,20,-3,-106}, 147);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-45,-78,-109,80,75,32,13,-30,-58}, 178), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{80,117}, 31);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-25,-115,-77,89,96,22,49}, 169);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-34,-60,-88,-118,107,67,101,16,-20,-126,-78,-103,-111,125,29,43,18,-18,-47,-8,-79,127,71,49,17,-13,-62,-75,-63}, 139);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-57,-10,-111,-82,86,110,7,33}, 148);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{18,20,-19,-35,-80,-124,124,64,42,82,-31,-62,-96,-102,104,79,63,3,-26,-58,-25,-110,119,77,36,5,-28,-46,-38,-70,-45}, 91);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{122,10,63,-59,-4,-104,-96,68,109,15}, 44);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-57,-42,-79,-124,98,70,58,20,-84,-35,-85,-100,100,83,102,9,-21,-64,-87,-124,100,49}, 148);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{68,35,63,27,-4}, 34), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{109,11,53,-66,-24,-31,-35,54,113,96,49}, 54), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-118,-91,-90,65,111,25,42,-49,-16,-118,-78,82}, 193);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-38,-59,-83,-122,117,64,100,6,-20,-43,-91,-83,-34,124,28,45,27,-11,-47,-77,-42,103,81,55,23,-12,-35,-17,-123,104,85,101}, 138);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{30,-3,-13,-89,-126,121,119,43,15,-26}, 110), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-112,109,71}, 105), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{40,-54,-16,-100,-82,78,103,120,27,57,-61,-14,-108}, 102);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-51,-48,-66,-101,106,93,119,5,-4,-45,-67,-46,120,94,111,8,-28,-34,-72,-98,39}, 157);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{126,5,-4,-53,-65,-97,36}, 81) + uid + com.pp.gossiphub.Guard.d(new byte[]{1,36,30,-29,-59}, 47), tok), com.pp.gossiphub.Guard.d(new byte[]{-9,-118,-70}, 176), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-68,-124,124,67}, 210).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-10,-84,122,69,36,31,-84}, 212))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{112,19,44,-63,-8,-126,-65,85,96,6,49,-57,-23,-115,-89}, 49);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{111,46,15,-28,-33,-89,-100,39,69,45,1,-32,-55,-31,-122,-98,119,81,57,31,-76,-103,-117,-98,113,91,116,26,-4,-111,-79,-120,111,68,34,69}, 46));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{53,-43,-7,-121,-82,73,116,8,40,-58,-23,-125,-95}, 113);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{124,95,47,19,-17,-35}, 29), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{22,-14,-36,-65,-107,107}, 116), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{63,29,-11,-27,-85,-99,118,69,58,26}, 93), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-63,-36,-3,-110,-87,85,110,6,58,-42,-8,-101,-79,87}, 128);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-108,-73,-105,110,28,58,25,-6,-41,-94,-104,97,20,58,1,-79,-46,-82,-128,99,73,47,69,-19,-63,-76,-121,103,72,38,6,-81}, 192) : (com.pp.gossiphub.Guard.d(new byte[]{-18,-83,-114,99,94,36,29,-88,-27,-89,-117,106,70,38,91,-96}, 175) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{118,92,39,31,-12,-16,-86,-120,122,66,41,12,-41,-50,-94}, 20), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{48,75,46,25,-23,-55,-10}, 31) + uid + com.pp.gossiphub.Guard.d(new byte[]{96,12,-30,-39,-91,-114,86,76,34,16,-20,-57,-90,-67,104,68,17,52,14,-13,-43}, 79), tok), com.pp.gossiphub.Guard.d(new byte[]{31,59,-39}, 79), "\"" + devId + "\"");
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{49,-52,-19,-126,-71,69,126,22,44,-62,-16,-116,-89,70,125,13,47,60,-43,-8,-104}, 112);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{27,26,-5,-40,-93,-101,96,19,59,2,-80,-61,-95,-114,103,78,46,73,-4,-56,-26,-124,106,76,54,9,-27,-19,-98,-71,-103,109,83,58,29,-71}, 90);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{107,15,-21,-62,-91,-79,-115,120,79,116}, 68) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{110,53,13,-14,-46}, 64), tok), com.pp.gossiphub.Guard.d(new byte[]{20,55,-59}, 83), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{70,50,10,-23}, 40).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{33,-52,-15,-104,-88,74,112,28,36,-50,-11,-15,-102}, 106);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-13,-91,-69,-101,120,81,123,25,-10,-36,-78,-42,123,91,39,82,-9,-33,-70,-128,105,2,107,41,-31,-51,-92,-115,37,71,44,6,-28,-128,-48,-84,-35,127,84,52,13,-7,-44,-94,-43,85,87,63,24,-2,-127}, 161);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{79,-45,-61,-66,-99,120,5}, 109))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{52,-47,-32,-127,-67,68,114,109}, 102);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{-12,-80,-103,99,75,41,76,-1,-59,-23,-98,98,84,44,2,-6,-126,-94,-113,-101,123,19}, 178));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{22,-11,-63,-67,-123,119}, 119), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-45,-14,-113,-86,70,118,4,62,-37,-22,-118}, 152);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-127,-100,122,65,113,2,-22,-54,-88,-119,102,10,42,7,-29,-61,-27,-116,98,81,97,2,26,-5,-45,-4,-97,115,74,57,21,-6,-48,-80,-35}, 213);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-17,-64,-72,-128,-102,120,74,50,25,-4,-53}, 130), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{39,2,-11,-53,-111,-119,105,93,35,10,-19,-44}, 82));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-93,-107,107,75,40,1,-18,-50,-106,-116,98,80,44,7,-26}, 209), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{26,-30,-62,-96,-127,110,71,37}, 104), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{32,6,-12,-56,-93,-70,-95,116,88}, 68), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-65,-111}, 183), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{96,84,52,10,-21,-64,-87,-113,85,75,49}, 18), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-99,110,71,33}, 209), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{54,6,-26,-60,-91,-78,-101,121,99,62,23,-8,-47,-69}, 68), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{-8,-52,-84,-126,99,72,33,7,-35,-64,-76}, 138), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-33,-87,-113,111,76,37,2,-30,-6,-91,-105}, 173), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId) || (!legacyDevId.isEmpty() && usedMap.has(legacyDevId))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{7,46,-45,-10,-119,-85,84,96,5,39,-37,-2,-107,-116,-69,89,99,31,63,-49,-15,-108,-77}, 76);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-29,-66,-100,103,19,62,24,-13,-54,-96,-98,105,11,33,12,-15,-121,-81,-106,36,66,46,19,-27,-2,-38,-92,-36,122,89,45,17,-31,-41,-95,-111,119,18,62,30,-81,-38,-91,-123,120,10,45,13,-15,-49,-90,-127,45}, 183);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{43,14,-7,-33,-123,-102,119,66,56,1}, 94), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-35,-85,-119,105,78,39,12,-20}, 175), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{108,3,60,-37,-30,-114,-77,69,94,122,4,35,-55,-1,-99,-67,82,123,16,48}, 39);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-102,-123,101,88,106,2,-19,-34,-26,-115,101,80,98,19,-27,-2,-35,-75,-103,127,26,48,12,-28,-106,-72,-107,107,91,60,5,-30,-114,-87,-119,125,67,42,13,-89,-54,-84,-119,106,86,97,72}, 206) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{102,1,-31,-43,-85,-126,101,108,23,115}, 70);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-51,-88,-123,98,121,44,0}, 170), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-61,-83,-116,-112,105,88,56,36,-3,-40,-75,-110,101}, 162));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-58,-86,-119}, 167).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-12,-115,-69,66,124,11,52,-45,-4,-107,-80,74,100,31,42,-56,-27,-115,-93}, 185);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{9,1,-29,-55,-85,-123,40,0,7,9,-24,-125,-123,-128,109,122,77,122,92,-16,-33,-96,-117,55,87,39,17,-77,-42,-72,-125,110,76,33,9,-17,-124,-23,-89,105,74,60,68,-13,-57,-77,-51,-113,108,82,56,14,-7,-51,-8,-100,115,76,39,83,-13,-61,-75,-49,120,76,32,2,-18,-121}, 78);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{38,-63,-46,-5,-126,-79,82,105,20,57,-61,-11,-99}, 97);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-45,-50,-84,-105,35,73,36,25,95,-9,-50,-4,-99,117,75,120,80}, 135) + licGame + com.pp.gossiphub.Guard.d(new byte[]{13,101,72,-23,-55,-79,-60,36}, 42) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{48,24}, 23);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-80,-122,96,80,36,6,-31,-61,-109,-113,107,80,59}, 212), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{83,45,4,-6,-64,-76,-125,80,79,57}, 54), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{74,34,24,-6,-36,-104,-108,96,64,38,7,-20,-59,-37,-127,-100,104}, 44), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{112,31,32,-57,-14,-114,-91,93,97,23,53}, 59);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-64,-37,-69,-126,48,67,39,14,-23,-59,-71,-116,40,76,35,28,-92,-53,-93,-110,32,126,82,47,25,-6,-34,-96,-40,114,78,37,29,-31,-41,-75,-34}, 148);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{126,89,58,19,-54,-40,-70,-111,116,94,60,11,-2}, 25));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{8,-12,-37,-93,-101,109,84,25,4,-16}, 109), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{1,-28,-55,-90,-67,104,68}, 102), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{123,69,44,18,-24,-36,-85,-88,119,65}, 30), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-29,-45,-73,-123,119,75,46,14,32,-6,-36,-91,-120}, 135), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{58,21,-10}, 81), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-10,-58,-90,-124,101,114,91,57,35,-6,-50}, 132), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{46,13,-7,-59,-67,-113}, 79), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{49,72,47,30,-24,-54,-9}, 30) + uid + com.pp.gossiphub.Guard.d(new byte[]{-2,-105,110,67,40,51,-25,-61,-86,-115,105,85,32,23,-84}, 209) + licGame + com.pp.gossiphub.Guard.d(new byte[]{-123,-96,-102,103,73}, 171), tok), com.pp.gossiphub.Guard.d(new byte[]{-112,-118,-86}, 192), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{91,-57,-33,-94,-127,100,17}, 121))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{25,47,-51,-19,-126,-85,90,98,2,43,-51}, 75);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{-19,-85,-128,100,66,34,69,-16,-52,-30,-128,99,107,87,43,29,-17,-33,-7,-97,118,91,48,84,-4,-36,-15,-111,108,77,34,25,-27,-34,-25}, 171));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-74,-108,102,70,45,8,-45,-62,-82}, 210), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{29,-18,-62}, 104), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-62,-85,-124,109,79}, 167), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-3,-38,-73,-100,120}, 152), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-128,96,70,39,12,-27,-5,-31,-68,-120}, 198), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{97,64,55,21,-49,-53,-85,-101,101,72,47,26}, 20), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-31,-64,-73,-107,79,76,33,24,-30,-33}, 148), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{87,56,0,-56,-46,-80,-126,122,81,52,3}, 58), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-43,-93,-127,97,70,47,4,-28}, 167), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{102,86,54,20,-11,-62,-85,-119,83,73,51}, 20), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-19,-37,-71,-103,126,87,60,28,-56,-45,-72,-107,122,94}, 159), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{19,-8,-43,-70,-98}, 118), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{52,0,-32,-58,-89,-116,101,123,97,57,25,-19,-45,-70,-99}, 70), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{82,90,58,24,-7,-42,-65,-99,71,86,34}, 32), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-31,-49,-73,-105,119,125,51,5,27,-5,-40,-79,-98,126,102,57,3}, 135), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{72,52,27,-29,-37,-83,-108,89,68,48}, 45), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-68,-34,-72,-109,106,64,62,9,-8,-123}, 147) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{108,11,-13,-16,-48}, 66), tok), com.pp.gossiphub.Guard.d(new byte[]{-6,-120,-68,68,110}, 170), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{-70,-24,-66,-127,96,67,112}, 152))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-28,-112,-80,86,119,28,47,-55,-17,-124,-96}, 182);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{87,81,38,2,-24,-56,-21,-98,102,8,42,7,-9,-49,-29,-119,100,89,31,44,24,-8,-34,-65,-108,125,83,120}, 17));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{9,48,23,-26,-48,-78,-49}, 38) + uid + com.pp.gossiphub.Guard.d(new byte[]{123,30,-32,-35,-65}, 85), tok), com.pp.gossiphub.Guard.d(new byte[]{-62,-31,-105}, 133), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-22,-57,-84,-120}, 104), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-37,-8}, 148);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{12,36,-44,-64,-5,-113,-82}, 66);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-121,-97,113,77,34,8,-84,-33,-91,-55,122,66,34,0,-31,-50,-30,-118,101,102,16,125,63,-13,-33,-70,-109,55,95,59,0,-10,-64,-65,-107,123,14,46,3,-27,-60,-84,-117,115,79,42,10,-83}, 210);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{16,-6,-47,-68,-122}, 114), com.pp.gossiphub.Guard.d(new byte[]{-76,-110,-12,-43,55,40,15,111,78,-85,-116}, 132));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{26,-14,-43,-80,-108}, 116), com.pp.gossiphub.Guard.d(new byte[]{118,84,-78,-105,-11,-42,49,45,12,109,74}, 70));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{42,24,-11,-34,-79,-121}, 88), com.pp.gossiphub.Guard.d(new byte[]{94,-68,-102,-1,-35,62,25,117,84,-75,-110}, 110));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-96,-109,114,85,55,89,-83,-114,-90,-74,-116,120,79,47,21,-21,-35,-7,-111,122,91,52,30,-12,-47,-65,-121,126,2,40,5,-28,-121,-79,-41,42,84,49,13,-21,-59,-36,-86,-114,51,75,42,20,-9,-45,-25,-38,112,82,38,16,-14,-50,-67,-120,127,4,98,13,-19,-63,-89,-112,104,87,107,78,-28,-16,-35,-88,-111,126,84,45,11,-72,-43,-70,-102,117,91,54,95,-18,-34,-67}, 200), com.pp.gossiphub.Guard.d(new byte[]{106,9,63}, 45), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{71,41,58,18,-7,-49}, 33));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{-18,-64,-85,-102,96}, 140), com.pp.gossiphub.Guard.d(new byte[]{36,8,-17,-58,-94}, 74), com.pp.gossiphub.Guard.d(new byte[]{57,5,-22,-61,-94,-110}, 75)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-46,-73,-115,109,69,23,1,19,-21,-40}, 135), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{3,-32}, 108), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-76,-126,125,65,63}, 209), com.pp.gossiphub.Guard.d(new byte[]{-53,-49,-76,-70,-103,111,85,47,3,-71,-50,-78,-124,124,82,58,17,-16,-60,-90,-127,99,12,45,11,-32,-60,-94,-126,43}, 130));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{47,14,-62,-48,-77,-118,70,84,62,21}, 95), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-56,-85,-124,89,80,45,7}, 169), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-95,-114,99,72,44}, 196), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-32,-35,-73}, 149), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{6,-28,-42,-42,-67,-104,67,82,62}, 98), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-36,-69,-108,125,104,63,17}, 187), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{8,-2,-40,-88,-100,110,73,43,59,-25,-61,-72,-109}, 108), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-13,-40,-88,-109,117,93}, 158), method == null ? com.pp.gossiphub.Guard.d(new byte[]{125,117,60,15,-13}, 31) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{37,2,-9,-15,-92,-120}, 81), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{80,35,2,-27,-57,-23,-35,62,64,63,67,-32,-61,-81,-57,104,93,51,9,-88,-43,-74,-121,114,84,17,49,19,-18,-34,-76,-99,125,69,120,22,-5,-34,-3,-112,96,70,97,1,-28,-37,-27,-117,125,94,107,14,-31,-38}, 56), com.pp.gossiphub.Guard.d(new byte[]{108,20,41,-51}, 60), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{24,-3}, 119), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-88,-98,121,69,59}, 205), com.pp.gossiphub.Guard.d(new byte[]{19,23,-18,-42,-70,-100,112,19,33,20,-30,-39,-85,-97,44,89,47,26,-8,-56,-88,-106,97,13}, 90));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-58,-93}, 169), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{73,57,24,-26,-38}, 44), com.pp.gossiphub.Guard.d(new byte[]{-23,-75,-101,123,84,50,86,-31,-37,-13,-128,116,81,44,6,-83,-36,-86,-109,100,77,41,18,-91,-61,-94,-106,100,87,94,39,93,-17,-34,-88,-113,125,69,120,85,-60,-33,-73,-112,99,74,110,25,-2,-46,-22,-120,111,70,47,11,-86}, 188));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
