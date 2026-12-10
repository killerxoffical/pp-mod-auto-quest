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
    private static final byte XOR_MASK = (byte) 37;
    private static final byte[] ENC_CERT_SHA256 = new byte[]{-21,-1,83,-27,12,35,-6,-6,78,50,53,-86,-27,127,-4,-66,-82,53,-16,-41,3,8,-46,-97,-98,87,17,-66,81,-115,-31,-42};
    private static final byte[] ENC_MANIFEST_SHA256 = new byte[]{-1,-34,-86,-112,22,-18,-58,-126,-94,28,98,55,89,100,57,45,47,-87,76,116,-77,102,-53,49,100,106,105,42,118,-6,47,45};
    private static final byte[] ENC_ARSC_SHA256 = new byte[]{-15,-80,-48,-111,-66,-76,-21,-8,112,75,50,-67,-12,-31,-125,70,-103,108,21,-16,-34,101,16,-58,-13,22,-116,42,-9,80,-58,10};
    private static final byte[] ENC_EXPECTED_PKG = new byte[]{70,67,94,20,49,56,97,49,50,23,24,27,9,-24,-14,-20,-69,-3,-57,-57,-40,-42};
    private static final byte[] ENC_VAULT_PEPPER = new byte[]{-20,-72,-41,37,-2,-100,-92,-38,106,15,91,111,15,96,-24,-2,69,-101,-84,-87,-77,9,-88,-124};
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
        return MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-44,-18,-124,-55,49,23,119}, 135)).digest(raw);
    }

    private static boolean verifyApkJarStructure(String apkPath) {
        if (apkPath == null || apkPath.length() < 4) return false;
        try (JarFile jf = new JarFile(apkPath, true)) {
            JarEntry manifest = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{27,23,-4,-59,-71,-100,112,126,51,31,-7,-55,-85,-98,120,5,50,4,-28}, 90));
            JarEntry arsc = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-46,-38,-83,-110,105,73,57,28,-21,-103,-73,-121,103,80}, 160));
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
            String p1 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{-70,-123,100,95,96,29,-2,-60,-78,-112,64,72,53,17}, 210));
            String p2 = System.getProperty(com.pp.gossiphub.Guard.d(new byte[]{41,20,11,-18,-50,-14,-117,104,86,32,14,-34,-38,-89,-121}, 65));
            String p3 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{61,-64,-25,-126,-82,64,125,1,53,-43}, 117));
            String p4 = System.getenv(com.pp.gossiphub.Guard.d(new byte[]{48,-61,-30,-123,-89,76,98,3,63,-41,-9}, 120));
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
            s.connect(new InetSocketAddress(com.pp.gossiphub.Guard.d(new byte[]{-107,-15,-43,47,16,17,110,83,-83}, 164), port), 65);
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
                com.pp.gossiphub.Guard.d(new byte[]{83,51,91,-26,-36,-80,-121,62,78,32,9,-2,-60,-93,-115,38,95,54,10,-9,-58,-90,-49,88,111,81,46,25,-1,-8,-85,-111,115,81,48}, 55),
                com.pp.gossiphub.Guard.d(new byte[]{-39,-71,-43,104,86,58,1,-72,-44,-70,-105,96,94,57,11,-96,-43,-68,-124,121,76,44,73,-34,-43,-85,-112,103,69,8,58,18,-19,-39,-87,-119}, 189),
                com.pp.gossiphub.Guard.d(new byte[]{-5,-40,-69,-37,103,82,39,3,-7,-60,-32,-98,121,73,57,29,-6,-58,-78,-128,42,110,17}, 152),
                com.pp.gossiphub.Guard.d(new byte[]{94,57,91,-13,-38,-90,-103,101,77,96,1,-1,-37,-91,-102,109,67,104,9,-9,-45,-90,-49,99,112,76,56,82,-42,-37,-80,-106}, 55),
                com.pp.gossiphub.Guard.d(new byte[]{25,-10,-43,-7,-123,98,93,53,6,-65,-61,-82,-128,105,68,36,5,-30,-122,-108,-121,107,64,11,13,-18,-53}, 122),
                com.pp.gossiphub.Guard.d(new byte[]{105,83,43,84,-6,-39,-71,-113,124,81,125,2,-8,-34,-86,-64,93,69,37,15}, 29)
        };
        for (String cls : badClasses) {
            try {
                Class.forName(cls);
                return true;
            } catch (Throwable ignored) {}
        }

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{11,51,16,-18,-61,-112,-83,-104,112,93,117,10,-20,-42,-94,-128,103}, 36)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(com.pp.gossiphub.Guard.d(new byte[]{-64,-63,-77,-110,117,93,30,4,-24,-111}, 148))) {
                    String val = line.substring(com.pp.gossiphub.Guard.d(new byte[]{-19,-86,-106,117,80,38,35,-5,-43,-22}, 185).length()).trim();
                    if (!val.isEmpty() && !"0".equals(val)) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {}

        try (BufferedReader br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{49,77,46,20,-7,-106,-85,-110,122,83,123,30,-13,-63,-93}, 30)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.contains(com.pp.gossiphub.Guard.d(new byte[]{43,30,-30,-50,-88}, 77))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{116,71,60,93,-27,-35,-32,-128,100,69,57}, 19))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-68,-109,109,82,37,59}, 196))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-30,-34,-68,-124,121,76,44}, 142))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{12,-20,-33,-74,-118,119,70,38}, 105))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-94,-124,110,88,63,11,-5,-45,-76,-124,112,70}, 206))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{54,16,-6,-60,-73,-101,112,91,61,30,-5}, 90))
                        || low.contains(com.pp.gossiphub.Guard.d(new byte[]{-63,-91,-119,122,64,38,2}, 173))) {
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
            String expectedPkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{118,22,39,-83,-89}, 35));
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
                JarEntry ve = jf.getJarEntry(com.pp.gossiphub.Guard.d(new byte[]{-24,-37,-76,-125,113,87,108,20,-81,-60,-34,-86}, 137));
                if (ve == null) return false;
                byte[] blob;
                try (InputStream is = jf.getInputStream(ve)) {
                    blob = readAll(is);
                }
                Map<String, byte[]> entries = decryptVaultBlob(blob, new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{19,49,-62,-114,-6}, 70)));
                return entries != null && entries.containsKey(com.pp.gossiphub.Guard.d(new byte[]{-87,-122,102,65,47,2,-86,-55,-79,-114,110}, 202));
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static byte[] deriveVaultAesKey(String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{126,4,42,-89,-101,-3,-47}, 45));
        md.update(sLiveCertSha);
        md.update((byte) '|');
        md.update(sLiveManifestSha);
        md.update((byte) '|');
        md.update(sLiveArscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes(com.pp.gossiphub.Guard.d(new byte[]{123,25,42,-90,-110}, 46)));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveVaultHmacKey(byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{5,61,-43,-98,-32,-60,38}, 86));
        md.update(com.pp.gossiphub.Guard.d(new byte[]{114,31,62,-32}, 63).getBytes(com.pp.gossiphub.Guard.d(new byte[]{-125,-95,82,30,106}, 214)));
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

            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-117,-113,96,67,108,22,60,-82,-114,-20}, 195));
            mac.init(new SecretKeySpec(hmacKey, com.pp.gossiphub.Guard.d(new byte[]{24,2,-17,-50,-97,-93,75,27,125,81}, 80)));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] calcMac = mac.doFinal();
            if (!MessageDigest.isEqual(storedMac, calcMac)) {
                return null;
            }

            Cipher cipher = Cipher.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-7,-110,-91,58,119,17,49,-66,-32,-124,-83,94,25,27,11,-19,-52,-82,-120,98}, 184));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, com.pp.gossiphub.Guard.d(new byte[]{-118,-81,90}, 203)), new IvParameterSpec(iv));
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
                String name = new String(nBytes, com.pp.gossiphub.Guard.d(new byte[]{30,62,-49,-123,-1}, 75));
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
            try (InputStream is = ctx.getAssets().open(com.pp.gossiphub.Guard.d(new byte[]{-10,-79,-38,-68,-120}, 128))) {
                blob = readAll(is);
            }
            String pkg = new String(unmask(ENC_EXPECTED_PKG), com.pp.gossiphub.Guard.d(new byte[]{103,5,54,-94,-106}, 50));
            Map<String, byte[]> entries = decryptVaultBlob(blob, pkg);
            if (entries == null) return false;
            byte[] cfgRaw = entries.get(com.pp.gossiphub.Guard.d(new byte[]{-48,-67,-97,118,70,41,67,-26,-40,-91,-121}, 179));
            if (cfgRaw == null) return false;
            sVaultConfig = new JSONObject(new String(cfgRaw, com.pp.gossiphub.Guard.d(new byte[]{99,1,50,-66,-118}, 54)));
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
        return cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-58,-74,-117,109,68,96,55,25}, 164), "");
    }

    private static volatile String sCachedDeviceId = null;

    private static String normalizeHwVal(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.isEmpty()) return "";
        String tl = t.toLowerCase(Locale.US);
        if (com.pp.gossiphub.Guard.d(new byte[]{78,52,18,-10,-40,-95,-101}, 59).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-25,-35,-85,-118}, 137).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{51,19,-11,-33}, 93).equals(tl)
                || "0".equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{-11,-44,51,18,113,80,79,-82,-115,-20,-53,42,9,104,71,-90}, 197).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{47,15,111,79,-81,-113,-17,-49,47,15,52,22,-16,-42,-76,-106}, 31).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{3,98,65,-96,-97,-2,-35,60,27,122}, 51).equals(tl)
                || com.pp.gossiphub.Guard.d(new byte[]{45,10,-13,-55,-91,-105,103,69}, 72).equals(tl) || com.pp.gossiphub.Guard.d(new byte[]{35,1,-18,-51,-89,-126,102,91,51}, 79).equals(tl)) {
            return "";
        }
        return t;
    }

    private static String getSysProp(String key) {
        try {
            Class<?> sp = Class.forName(com.pp.gossiphub.Guard.d(new byte[]{-26,-56,-95,-106,108,75,37,78,16,-19,-109,-113,-126,105,77,61,26,-58,-57,-69,-125,119,67,36,6,-21,-34}, 135));
            java.lang.reflect.Method m = sp.getMethod(com.pp.gossiphub.Guard.d(new byte[]{54,21,-5}, 81), String.class, String.class);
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
            br = new BufferedReader(new FileReader(com.pp.gossiphub.Guard.d(new byte[]{9,53,22,-20,-63,-18,-125,-113,107,84,50,29,-11}, 38)));
            String line;
            while ((line = br.readLine()) != null) {
                String low = line.toLowerCase(Locale.US);
                if (low.startsWith(com.pp.gossiphub.Guard.d(new byte[]{28,-21,-33,-91,-118,102}, 111))) {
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
                    sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{80,-92,-127,-86}, 117), b & 0xff));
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
            String cmd = com.pp.gossiphub.Guard.d(new byte[]{94,61,3,-26,-57,-69,-125,50,67,63,65,-20,-62,-93,-97,36,90,45,21,-17,-60,-88,-115,109,26,96,58,29,-11,-45,-5,-35,52,21,122,81,-82,-108}, 57)
                    + com.pp.gossiphub.Guard.d(new byte[]{-27,-60,-76,-81,-116,114,76,123,8,-10,-106,-92,-109,103,93,50,30,-1,-33,-12,-50,104,79,35,5,-87,-113,-22,-53,40,3,120,66}, 130)
                    + com.pp.gossiphub.Guard.d(new byte[]{11,-26,-46,-27,-53,112,91,50,79,27,-5,-53,-75,-104,127,74,119,4,-7,-42,-28,-36,97,84,34,6,-17,-63,-109,-123,127,68,42,2,-12,-123,-10,-35,45,69,37,41,81,-13,-55,-73,-106,34,24,50,21,-3,-37,-13,-43,60,29,98,73,-74,-116}, 104)
                    + com.pp.gossiphub.Guard.d(new byte[]{-16,-45,-91,-48,32,93,52,31,-92,-56,-91,-121,100,77,106,9,-18,-63,-93,-116,-108,46,18,56,30,-20,-48,-69,-110,57,86,61,23,-78,-125,-18,-64,106,72,58,68,-28,-36,-92,-117,61,5,33,0,-22,-50,-32,-8,-45,48,17,124,65,-71}, 147)
                    + com.pp.gossiphub.Guard.d(new byte[]{-1,-59,-77,-123,52,30,61,81,-73,-63,-81,-128,105,22,104,28,-5,-62,-76,-114,97,90,96,65,-10,-2,-46,-88,-103,38,24,2,38,-75,-21,-1,-42,52,18,126,20,-18,-38,-84,-61,120,83,58,28,-30,-53,-22,-111,112,71,51,19,80,-82,-110,-81,-98,110,77,49,25,-15,-58,-117,-128,97,80,57,11,-96,-43,-95,-121,42,27,118,72,-30,-64,-78,-52,108,84,44,51,94,-31,-100,-77,-97,120,92,119,91,-5,-108,-30,-55,49,85,44,6,-30,-116,-20,-57,36,5,96,93,-91}, 152)
                    + com.pp.gossiphub.Guard.d(new byte[]{75,38,18,-91,-117,-89,-125,117,65,16,50,18,-1,-38,-74,-42,108,90,38,90,-70,-61,-94,-82,124,71,62,50,-28,-36,-107,-120,102,68,46,10,-10,-125,-16,-33,47,123,91,43,83,-11,-49,-75,-108}, 40);
            p = Runtime.getRuntime().exec(new String[] { com.pp.gossiphub.Guard.d(new byte[]{41,12}, 90), com.pp.gossiphub.Guard.d(new byte[]{-83,-4}, 128), cmd });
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
            String[] parts = out.split(com.pp.gossiphub.Guard.d(new byte[]{21,122,91}, 56), -1);
            String s0 = parts.length > 0 ? normalizeHwVal(parts[0]) : "";
            String s1 = parts.length > 1 ? normalizeHwVal(parts[1]) : "";
            String soc = parts.length > 2 ? normalizeHwVal(parts[2]) : "";
            String cid = parts.length > 3 ? normalizeHwVal(parts[3]) : "";
            String ukeyRaw = parts.length > 4 ? parts[4].trim() : "";
            String ukey = "";
            if (ukeyRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-71,-113,97,89,46,87,-85}, 207))) {
                int a = ukeyRaw.indexOf(com.pp.gossiphub.Guard.d(new byte[]{-91,-109,125,69,42,83,-81}, 211)) + 7;
                int b = ukeyRaw.indexOf('"', a);
                if (b > a) ukey = normalizeHwVal(ukeyRaw.substring(a, b));
            }
            String anchor = parts.length > 5 ? normalizeHwVal(parts[5]) : "";
            String combined = s0 + "|" + s1 + "|" + soc + "|" + cid + "|" + ukey;
            if (!s0.isEmpty() || !s1.isEmpty() || !soc.isEmpty() || !cid.isEmpty() || !ukey.isEmpty()) {
                return combined;
            }
            if (!anchor.isEmpty()) {
                return com.pp.gossiphub.Guard.d(new byte[]{16,62,-52,-108}, 81) + anchor;
            }
            String newAnchor = java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.US);
            try {
                Process pW = Runtime.getRuntime().exec(new String[] {
                        com.pp.gossiphub.Guard.d(new byte[]{-66,-103}, 205), com.pp.gossiphub.Guard.d(new byte[]{-28,-117}, 201), com.pp.gossiphub.Guard.d(new byte[]{-29,-64,-72,-98,123,72,109,75,-82,-39,-18,-56,32}, 147) + newAnchor + com.pp.gossiphub.Guard.d(new byte[]{54,16,113,78,-94,-56,-86,-98,104,7,43,9,-26,-59,-81,-51,117,77,79,113,83,-20,-53,-123,-107,112,71,9,29,-29,-20,-77,-97,115,71,33,31,-84,-115,-20,-55,107,79,43,10,-32,-125,-12,-43,52,63,17,57,29,-17,-37,-10,-108,120,85,52,24,-68,-58,-68,-128,32,0,61,28,-44,-58,-95,-104,88,78,50,59,-30,-52,-94,-120,-112,108}, 17)
                });
                pW.waitFor();
            } catch (Throwable ignored) {}
            return com.pp.gossiphub.Guard.d(new byte[]{-109,-65,83,21}, 210) + newAnchor;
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
        String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{79,51,85,-8,-42,-73,-125,56,70,49,1,-5,-48,-68,-127,97}, 61));
        String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-35,-95,-61,127,78,56,0,-23,-53,-88,-118}, 175));
        String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{122,7,-22,-63,-2,-108,106,88,36,15,-18,-39,-26,-101,104,69,117,75,-16,-57,-77,-119,-98,114,98,50,14,-9,-37,-67,-123}, 85));
        String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-77,-56,-93,-118,55,85,58,26,-9,-40,-3,-100,125,76,44,1,-25,-101,-27,-115,109,81,47,6,-31,-116,-95,-120,100}, 156));
        String cpuS = readCpuSerialSafe();
        String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-114,-92,-66,-118,124,19,55,21,-6,-39,-69,-39,97,89,35,93,-65,-64,-65,-79,97,68,59,53,-31,-33,-104,-121,107,71,43,13,-13}, 161));
        return wv.isEmpty() && sBoot.isEmpty() && sNo.isEmpty() && soc.isEmpty() && cid.isEmpty() && cpuS.isEmpty() && anc.isEmpty();
    }

    @SuppressLint("HardwareIds")
    public static String getLegacyDeviceId(Context ctx) {
        try {
            String aid = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (aid == null) aid = com.pp.gossiphub.Guard.d(new byte[]{-26,-36,-70,-98,96,89,35}, 147);
            String abi0 = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : "";
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-63,-32,-125,-90,93,30,55}, 145) + aid + "|" + Build.FINGERPRINT + "|" + Build.BOOTLOADER + "|"
                    + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD + "|"
                    + Build.HARDWARE + "|" + Build.BRAND + "|" + Build.DEVICE + "|"
                    + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{58,-38,-21,-31,-45}, 111)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-41,-14,-119,-43}, 155));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{62,10,107,32}, 27), dig[i] & 0xff));
            }
            return sb.toString();
        } catch (Throwable t) {
            return com.pp.gossiphub.Guard.d(new byte[]{36,-49,-10,-24,-44,51,18,113,80,79,-82,-115,-20,-53,42,9,104,71,-90,-123}, 104);
        }
    }

    public static String getDeviceId(Context ctx) {
        if (sCachedDeviceId != null) return sCachedDeviceId;
        try {
            String wv = getWidevineIdHex();
            String sBoot = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{28,-30,-126,-87,-123,102,92,105,21,-32,-42,-86,-125,109,78,80}, 110));
            String sNo = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-72,-122,38,84,35,23,-19,-62,-82,-113,111}, 202));
            String vb = getSysProp(com.pp.gossiphub.Guard.d(new byte[]{-92,-102,58,81,61,30,-28,-127,-72,-113,97,78,62,8,-90,-61,-81,-126,97,80,54}, 214));
            String soc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{-87,-42,-67,-112,45,69,37,41,23,-2,-39,-88,-43,106,87,52,70,-70,-57,-74,-128,120,81,35,49,-29,-39,-90,-120,108,90}, 134));
            String cid = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{19,40,3,-22,-105,-75,-102,122,87,56,93,-4,-35,-84,-116,97,71,123,69,-19,-51,-79,-113,102,65,108,1,-24,-60}, 60));
            String ufs = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{69,-6,-47,-76,-55,103,72,44,1,-22,-113,-52,-70,-100,51,95,63,15,-15,-44,-77,-38,97,93,59,5,-49,-36,-85,-97,101,74,38,54,-26,-46,-85,-121,97,81}, 106));
            String cpuS = readCpuSerialSafe();
            String anc = readFirstLineSafe(com.pp.gossiphub.Guard.d(new byte[]{24,50,20,-32,-46,-3,-99,127,76,47,1,-93,-33,-89,-103,39,9,54,21,-37,-49,-86,-111,95,119,73,2,29,-11,-39,-79,-105,101}, 55));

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
            String raw = com.pp.gossiphub.Guard.d(new byte[]{-11,-108,-81,74,113,115,35}, 165) + wv + "|" + sBoot + "|" + sNo + "|" + vb + "|"
                    + soc + "|" + cid + "|" + ufs + "|" + cpuS + "|" + anc + "|" + rootHw + "|"
                    + Build.BOOTLOADER + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|"
                    + Build.BOARD + "|" + Build.HARDWARE + "|" + Build.BRAND + "|"
                    + Build.DEVICE + "|" + Build.PRODUCT + "|" + Runtime.getRuntime().availableProcessors() + "|" + abi0;
            byte[] dig = sha256(raw.getBytes(com.pp.gossiphub.Guard.d(new byte[]{67,97,18,94,-86}, 22)));
            StringBuilder sb = new StringBuilder(com.pp.gossiphub.Guard.d(new byte[]{5,32,-41,-117}, 73));
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-122,-14,-45,88}, 163), dig[i] & 0xff));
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
            MessageDigest kd = MessageDigest.getInstance(com.pp.gossiphub.Guard.d(new byte[]{15,51,-37,-108,-22,-62,32}, 92));
            kd.update(com.pp.gossiphub.Guard.d(new byte[]{-24,-97,-72,84,104,0,71,-24}, 187).getBytes(com.pp.gossiphub.Guard.d(new byte[]{34,-62,-13,-7,-53}, 119)));
            kd.update(sLiveCertSha);
            kd.update((byte) '|');
            kd.update(ctx.getPackageName().getBytes(com.pp.gossiphub.Guard.d(new byte[]{-54,-22,-101,-47,35}, 159)));
            byte[] keyBytes = kd.digest();

            String payload = com.pp.gossiphub.Guard.d(new byte[]{123,30,37,-24}, 55) + getDeviceId(ctx) + "|"
                    + (email == null ? "" : email.trim().toLowerCase(Locale.US)) + "|"
                    + (uid == null ? "" : uid.trim()) + "|"
                    + (glJson == null ? "" : glJson) + "|"
                    + (allowReset ? "1" : "0");
            Mac mac = Mac.getInstance(com.pp.gossiphub.Guard.d(new byte[]{-22,-84,-127,-100,77,117,29,73,-81,-113}, 162));
            mac.init(new SecretKeySpec(keyBytes, com.pp.gossiphub.Guard.d(new byte[]{116,54,27,-6,-21,-97,-73,39,1,101}, 60)));
            byte[] tag = mac.doFinal(payload.getBytes(com.pp.gossiphub.Guard.d(new byte[]{111,13,62,-70,-114}, 58)));
            StringBuilder hex = new StringBuilder();
            for (byte b : tag) hex.append(String.format(Locale.US, com.pp.gossiphub.Guard.d(new byte[]{-23,-37,56,81}, 204), b & 0xff));
            return hex.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void writeSignedGameLicenses(Context ctx, String glJson) {
        if (ctx == null) return;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-36,-69,-75,101,64,55,57,-23,-51,-96}, 172), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-53,-86,-117,88,67,40,5,-22,-50}, 170), "");
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-75,-112,113,110,37,6,-22}, 212), "");
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{-46,-75}, 169) : glJson;
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-4,-33,-72,-91,120,84,59,25,-30,-21,-95,-105,98,85,59}, 157), false);
        String seal = computeAccountSeal(ctx, em, uid, cleanGl, allowReset);
        sp.edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{8,-21,-60,-103,-126,101,78,39,62,-20,-10,-35,-72,-110,104,95,42,39,-3,-59,-70,-102}, 105), cleanGl)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{120,91,52,41,-26,-47,-78,-98}, 25), seal)
                .apply();
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson) {
        saveSignedAccountPrefs(ctx, email, uid, glJson, false);
    }

    public static void saveSignedAccountPrefs(Context ctx, String email, String uid, String glJson, boolean allowReset) {
        if (ctx == null) return;
        String cleanEm = email == null ? "" : email.trim().toLowerCase(Locale.US);
        String cleanUid = uid == null ? "" : uid.trim();
        String cleanGl = glJson == null ? com.pp.gossiphub.Guard.d(new byte[]{22,-15}, 109) : glJson;
        String seal = computeAccountSeal(ctx, cleanEm, cleanUid, cleanGl, allowReset);
        ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{6,-27,-21,-65,-102,97,111,35,7,-18}, 118), Context.MODE_PRIVATE).edit()
                .putString(com.pp.gossiphub.Guard.d(new byte[]{51,18,-13,-16,-85,-128,109,66,38}, 82), cleanEm)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{76,47,8,-43,-36,-95,-125}, 45), cleanUid)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-51,-88,-119,86,79,38,11,-32,-5,-81,-117,98,69,81,45,24,-17,-28,-80,-118,119,89}, 172), cleanGl)
                .putBoolean(com.pp.gossiphub.Guard.d(new byte[]{116,87,48,45,-16,-36,-93,-127,122,115,57,15,-6,-51,-77}, 21), allowReset)
                .putString(com.pp.gossiphub.Guard.d(new byte[]{-17,-50,-81,-76,121,76,41,11}, 142), seal)
                .apply();
    }

    public static boolean verifySignedAccountPrefs(Context ctx) {
        if (ctx == null) return false;
        if (isAdminBuild()) return verify(ctx);
        if (!verify(ctx)) return false;
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{89,56,56,-22,-51,-76,-68,110,72,35}, 41), Context.MODE_PRIVATE);
        String em = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{87,54,23,-52,-41,-68,-111,102,66}, 54), "");
        if (em == null || em.trim().isEmpty()) return false;
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-85,-118,107,120,51,12,-32}, 202), "");
        String glJson = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{92,63,24,-59,-34,-71,-102,115,106,56,26,-15,-44,-66,-100,107,94,19,1,-7,-58,-90}, 61), "");
        boolean allowReset = sp.getBoolean(com.pp.gossiphub.Guard.d(new byte[]{-15,-52,-83,-78,109,71,38,6,-1,-8,-76,-128,119,70,54}, 144), false);
        String storedSeal = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{64,35,60,33,-18,-39,-70,-106}, 33), "");
        String expectedSeal = computeAccountSeal(ctx, em, uid, glJson, allowReset);
        if (storedSeal == null || storedSeal.isEmpty() || expectedSeal.isEmpty()) {
            wipeTamperedAccountPrefs(sp);
            return false;
        }
        try {
            byte[] a = storedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{3,33,-46,-98,-22}, 86));
            byte[] b = expectedSeal.getBytes(com.pp.gossiphub.Guard.d(new byte[]{98,2,51,-71,-117}, 55));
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
                .remove(com.pp.gossiphub.Guard.d(new byte[]{1,28,-3,-30,-71,-106,123,80,52}, 96))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{78,45,14,-45,-34,-93,-115}, 47))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-91,-128,97,126,46,62,19,-8}, 196))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{10,-23,-54,-105,-114,98,122,48,12,-23,-60,-82}, 107))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-78,-111,114,111,61,11,-21,-34,-82,-103,97,119,51,9,-18,-63,-83}, 211))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-95,-68,-99,66,72,52,17,-4,-42,-120,-109,109,68}, 192))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{57,20,-11,-22,-77,-110,127,84,15,3,-25,-50,-87,-123,121,76,59,56,-20,-42,-85,-115}, 88))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-59,-96,-127,94,65,83,50,18,-21,-28,-88,-100,107,82,34}, 164))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-5,-38,-69,-88,101,80,53,31}, 154))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{-29,-57,-82,-119,101,89,44,55,-20,-61,-68}, 143))
                .remove(com.pp.gossiphub.Guard.d(new byte[]{90,46,24,-32,-50,-82,-125,97,123,34,22}, 44))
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
            String rawGl = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{92,59,53,-27,-64,-73,-71,105,77,32}, 44), Context.MODE_PRIVATE)
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{-15,-52,-83,-78,107,74,39,12,-41,-53,-81,-122,97,77,49,4,-13,-64,-44,-82,-109,117}, 144), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            long nowSec = System.currentTimeMillis() / 1000L;
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                JSONObject item = obj.optJSONObject(keys.next());
                if (item != null && item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{71,38,16,-22,-44,-92}, 38), false)) {
                    long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{0,-4,-45,-85,-109,101,108,97,60,8}, 101), 0L);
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
                    .getString(com.pp.gossiphub.Guard.d(new byte[]{67,34,3,32,-7,-36,-79,-98,69,85,49,20,-13,-37,-89,-106,97,110,58,28,-31,-61}, 34), "");
            if (rawGl == null || rawGl.trim().isEmpty()) return false;
            JSONObject obj = new JSONObject(rawGl);
            JSONObject item = obj.optJSONObject(gameId.trim().toLowerCase(Locale.US));
            if (item == null || !item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-13,-46,-92,-122,120,72}, 146), false)) return false;
            long expAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{83,45,4,-6,-64,-76,-125,80,79,57}, 54), 0L);
            long nowSec = System.currentTimeMillis() / 1000L;
            return expAt == 0L || nowSec <= expAt;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String checkDeviceBanReason(String fbDb, String devId, String tok) {
        try {
            String bRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{81,-1,-35,-75,-108,124,92,8,18,-16,-62,-70,-111,116,67,96}, 126) + devId + com.pp.gossiphub.Guard.d(new byte[]{-113,-86,-84,-111,115}, 161), tok), com.pp.gossiphub.Guard.d(new byte[]{107,14,62}, 44), null);
            if (bRaw != null && bRaw.trim().startsWith("{") && !bRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-113,-109,-125,126,93,56,69}, 173))) {
                JSONObject bObj = new JSONObject(bRaw);
                if (bObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{95,61,21,-12,-36,-68}, 61), true)) {
                    String r = bObj.optString(com.pp.gossiphub.Guard.d(new byte[]{13,-5,-36,-81,-108,116}, 127), "").trim();
                    return r.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{96,59,27,-30,-112,-85,-117,123,69,40,15,-87,-63,-76,-58,117,65,49,15,-32,-50,-38,-80,-119,112,66,122,27,-7,-39,-72,-112,112,19,48,8,-80,-18,-86,-128,101,69,100}, 52) : (com.pp.gossiphub.Guard.d(new byte[]{23,23,-25,-39,-84,-117,45,110,42,4,-25,-51,-93,-36,37}, 83) + r);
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
        if (com.pp.gossiphub.Guard.d(new byte[]{47,-33,-23,-97,-77}, 127).equalsIgnoreCase(method)) {
            conn.setRequestMethod(com.pp.gossiphub.Guard.d(new byte[]{-22,-106,-85,67}, 186));
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{105,125,39,-38,-7,-100,-58,71,76,60,15,-23,-63,-23,-84,116,68,50,45,23,-7,-39}, 49), com.pp.gossiphub.Guard.d(new byte[]{-126,-80,68,108,6}, 210));
        } else {
            conn.setRequestMethod(method);
        }
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{9,4,-27,-64,-76,-105}, 72), com.pp.gossiphub.Guard.d(new byte[]{-82,-98,125,64,34,9,-24,-36,-82,-119,107,11,41,17,-18,-50}, 207));
        conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{2,5,-16,-58,-2,-77,118,85,33,26}, 87), com.pp.gossiphub.Guard.d(new byte[]{0,63,-62,-27,-100,-58,73,69,33,2,-24,-47,-21,-46,44,17}, 80));
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{44,-31,-61,-72,-114,100,93,101,51,-1,-43,-95}, 111), com.pp.gossiphub.Guard.d(new byte[]{-18,-34,-67,-128,98,73,40,28,-18,-55,-85,-53,105,81,46,14,68,-66,-34,-76,-102,104,74,61,3,-85,-32,-128,-75,63,9}, 143));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(com.pp.gossiphub.Guard.d(new byte[]{59,-39,-22,-26,-46}, 110)));
            }
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return com.pp.gossiphub.Guard.d(new byte[]{75,109,49,-27,-40,-65,-102,43,18}, 48) + code + com.pp.gossiphub.Guard.d(new byte[]{25,118,22,-32,-61,-65,-99,44,23,110,35,-34,-3,-104,-57}, 53) + code + com.pp.gossiphub.Guard.d(new byte[]{21,43}, 55);
        byte[] resp = readAll(is);
        is.close();
        conn.disconnect();
        String s = new String(resp, com.pp.gossiphub.Guard.d(new byte[]{4,36,-55,-125,-11}, 81)).trim();
        if (code >= 400 && s.startsWith("{") && !s.contains(com.pp.gossiphub.Guard.d(new byte[]{-67,-31,-75,-120,111,74,123}, 159))) {
            s = com.pp.gossiphub.Guard.d(new byte[]{78,118,44,-6,-59,-92,-97,44,23}, 53) + code + "," + s.substring(1);
        }
        return s;
    }

    private static JSONArray normalizeGamesNode(String rawGames) {
        JSONArray out = new JSONArray();
        if (rawGames == null) return out;
        String t = rawGames.trim();
        if (t.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-54,-74,-114,109}, 164).equals(t)) return out;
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
                        if (!g.has(com.pp.gossiphub.Guard.d(new byte[]{-52,-96}, 165))) g.put(com.pp.gossiphub.Guard.d(new byte[]{-49,-95}, 166), k);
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
            return baseUrl + sep + com.pp.gossiphub.Guard.d(new byte[]{-41,-96,-128,123,15}, 182) + java.net.URLEncoder.encode(idToken.trim(), com.pp.gossiphub.Guard.d(new byte[]{50,-46,-29,-23,-37}, 103));
        } catch (Throwable t) {
            return baseUrl;
        }
    }

    private static String extractFirebaseError(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(raw);
            if (obj.has(com.pp.gossiphub.Guard.d(new byte[]{26,-20,-49,-77,-119}, 127))) {
                Object errObj = obj.get(com.pp.gossiphub.Guard.d(new byte[]{-87,-103,120,70,58}, 204));
                if (errObj instanceof JSONObject) {
                    String m = ((JSONObject) errObj).optString(com.pp.gossiphub.Guard.d(new byte[]{-51,-38,-83,-114,125,92,63}, 160), "");
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-63,-18,-125,-88,76,64,123,5,53,-56,-18,-118}, 132))) return com.pp.gossiphub.Guard.d(new byte[]{-46,-37,-76,-99,127,18,48,28,-3,-53,-84,-120,114,10,44,16,-18,-43,-79,-105,45,2,18,23,22,-22,-34,-76,-37,110,86,120,36,-1,-46,-70,-45,91,95,126}, 151);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{13,42,-57,-20,-120,-68,76,110,20,0,56,-46,-23,-107,-66}, 72)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{112,22,33,-41,-7,-99,-73,77,125,31,40,-57,-29,-109,-88,88,108,12,34,-56,-15,-115,-94,78,114}, 57)) || m.contains(com.pp.gossiphub.Guard.d(new byte[]{-103,-95,88,108,0,34,-50,-10,-104,-90,85,118,19,44,-48,-27}, 208))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-53,-49,-74,-66,-110,116,88,123,31,-12,-39,-66,-102,53,91,33,82,-31,-47,-68,-99,122,67,57,14,-89}, 130);
                    }
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{-52,-1,-104,-77,72,102,20,39,-64,-27,-98,-94,75}, 155))) return com.pp.gossiphub.Guard.d(new byte[]{-63,-47,-68,-99,122,67,57,14,-87,-59,-78,-107,113,4,33,7,-95,-63,-53,-2,-111,121,90,41,13,-72,-127,-10,-106,124,82,32,16,-13,-37,-85,-97,127,5}, 145);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{59,-33,-26,-114,-94,68,104,20,47,-60,-23,-114,-86}, 114))) return com.pp.gossiphub.Guard.d(new byte[]{-2,-95,-119,106,89,44,72,-30,-56,-79,-127,113,2,32,64,9,-1,-47,-75,-97,58,92,53,22,-1,-39,-12,-110,118,85,34,10,-3,-34,-30}, 174);
                    if (m.contains(com.pp.gossiphub.Guard.d(new byte[]{126,6,39,-40,-21,-124,-86,90,125,0,52,43,-37,-16,-116,-81,73}, 42))) return com.pp.gossiphub.Guard.d(new byte[]{112,44,13,-95,-51,-34,-80,-124,60,90,46,13,-3,-38,-90,-127,103,29,114,38,-15,-58,-70,-51,109,11,39,0,-26,-46,-78,-128,36,66,44,5,-96,-21,-52,-92,-36,122,93,56,17,-7,-104}, 36);
                    if (!m.isEmpty()) return m;
                } else if (errObj instanceof String) {
                    String es = (String) errObj;
                    if (es.toLowerCase(Locale.US).contains(com.pp.gossiphub.Guard.d(new byte[]{48,58,12,-16,-43,-88,-119,112,87,57,86,-15,-47,-67,-101,116,84}, 64))) {
                        return com.pp.gossiphub.Guard.d(new byte[]{-51,-61,-69,-115,101,71,54,1,-93,-16,-107,-92,-67,62,77,57,9,-9,-48,-85,-124,127,90,58,83,-10,-44,-66,-122,107,73,98,75,-38,-36,-86,-117,111,86,44,67,-46,-15,-32,-109,-74,77,28,9,46,-35,-6,-9,-124,96,88,54,1,-79,-39,-95,-50,75,69,57,15,-21,-55,-76,-125,37,103,44,12,-14,-49,-45,-69,-45}, 139);
                    }
                    return es;
                }
            }
        } catch (Throwable ignored) {}
        return fallback;
    }

    public static LicenseResult verifyLicenseWithServer(Context ctx, String licenseKey, String gameId) {
        LicenseResult out = new LicenseResult();
        out.code = com.pp.gossiphub.Guard.d(new byte[]{-36,-14,-122,-89,81,112,19,37,-43,-21}, 152);
        out.error = com.pp.gossiphub.Guard.d(new byte[]{-6,-67,-120,44,74,41,10,-25,-46,-88,-111,36,79,45,6,-23,-15,-98,-5,-36,105,95,61,29,-14,-37,-5}, 175);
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
                if (au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{30,-13,-40,-66,-101,107,67,45,5,-23,-52,-105,-118,105,65,33}, 115), false)) {
                    String msg = au.optString(com.pp.gossiphub.Guard.d(new byte[]{35,12,-27,-59,-66,-116,102,70,40,6,-31,-4,-81,-124,115,108,95,58,25}, 78), "").trim();
                    if (msg.isEmpty()) msg = com.pp.gossiphub.Guard.d(new byte[]{105,55,22,-91,-51,-80,-62,98,85,77,44,24,-14,-49,-74,-128,56,66,56,17,-15,-63,-14,-100,113,70,32,25,-23,-59,-85,-121,107,66,104,69,-44,-49,-89,-128,115,122,30,41,14,-30,-102,-72,-97,118,95,59,84,-32,-38,-66,-126,123,66,52,66}, 40);
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-52,-31,-10,-112,-87}, 129), msg, "", "" };
                }
                int latestVer = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{-20,-2,-54,-72,-113,111,101,47,29,-27,-59,-68,-101,125,109,50,31,-21,-53}, 128), 1);
                int minReq = au.optInt(com.pp.gossiphub.Guard.d(new byte[]{67,36,2,-44,-40,-84,-103,114,79,55,1,-25,-3,-73,-123,-115,109,84,51,21,-59,-38,-73,-109,115}, 46), 1);
                boolean forceUpd = au.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{56,3,-48,-56,-94,-98,104,79,22,29,-9,-62,-92,-112,102}, 81), true);
                String latestBid = au.optString(com.pp.gossiphub.Guard.d(new byte[]{11,-25,-47,-95,-112,118,126,34,42,23,-15,-40,-124,-109,125}, 103), "").trim();
                String verName = au.optString(com.pp.gossiphub.Guard.d(new byte[]{60,14,-6,-56,-65,-97,85,95,45,21,-11,-52,-85,-115,93,79,33,50,27}, 80), com.pp.gossiphub.Guard.d(new byte[]{88,-89,-104}, 106)).trim();
                String notes = au.optString(com.pp.gossiphub.Guard.d(new byte[]{-89,-111,127,87,48,3,-22,-15,-93,-125,127,79,58}, 213), "").trim();
                String dlUrl = au.optString(com.pp.gossiphub.Guard.d(new byte[]{36,48,9,-13,-48,-76,-101,125,103,34,4,-7}, 64), "").trim();
                boolean bidMismatch = (myVer == latestVer) && !latestBid.isEmpty() && !localBid.isEmpty() && !latestBid.equalsIgnoreCase(localBid);
                if (myVer < minReq || (forceUpd && (myVer < latestVer || bidMismatch))) {
                    return new String[] { com.pp.gossiphub.Guard.d(new byte[]{-12,-112,-101,-65,73,121}, 161), "v" + verName + com.pp.gossiphub.Guard.d(new byte[]{-30,-55,66,106,87,49,24,-69}, 194) + latestVer + ")", notes, dlUrl };
                }
            } catch (Throwable ignored) {}
        }
        if (gamesJson != null && gamesJson.trim().startsWith("[")) {
            try {
                JSONArray arr = new JSONArray(gamesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.optJSONObject(i);
                    if (g == null) continue;
                    boolean enabled = g.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{120,82,58,24,-11,-35,-77}, 29), true);
                    int minV = g.optInt(com.pp.gossiphub.Guard.d(new byte[]{79,40,14,32,-24,-40,-82,-120,115,86,54,40,-11,-38,-80,-106}, 34), 1);
                    if (enabled && myVer < minV) {
                        String title = g.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-6,-58,-67,-107}, 116), com.pp.gossiphub.Guard.d(new byte[]{4,3,-20,-59}, 67));
                        return new String[] { com.pp.gossiphub.Guard.d(new byte[]{27,61,-56,-22,-98,-84}, 78), title + com.pp.gossiphub.Guard.d(new byte[]{63,76,56,13,-18,-45,-85,-99,100,22,23,1,-6,-34,-75,-48}, 31) + minV + "+", "", "" };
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
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{34,1,-35,-59,-94}, 68), "");
        if (fbDb.isEmpty()) return null;
        String tok = ensureFreshIdToken(ctx);
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{121,18,-11,-34,-73,-126,62,69,61,2,-30}, 86), tok), com.pp.gossiphub.Guard.d(new byte[]{110,13,51}, 41), null);
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{120,23,-27,-60,-116,-121,97,84,46,26,-24,-126,-95,-103,102,70}, 87), tok), com.pp.gossiphub.Guard.d(new byte[]{27,62,-50}, 92), null);
            JSONObject wrap = new JSONObject();
            wrap.put(com.pp.gossiphub.Guard.d(new byte[]{71,44}, 40), true);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-40,-65,-112,121,72}, 191), arr);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{-86,-8,-82,-111,112,83,96}, 136))) {
                wrap.put(com.pp.gossiphub.Guard.d(new byte[]{-29,-47,-80,-128,-117,109,88,58,14,-4}, 130), new JSONObject(rawAu));
            }
            if (arr.length() > 0 || wrap.has(com.pp.gossiphub.Guard.d(new byte[]{-57,-75,-108,92,87,49,4,30,-22,-40}, 166))) return wrap.toString();
        } catch (Throwable ignored) {}
        return null;
    }

    public static String fetchGamesFromServer(Context ctx) {
        String raw = fetchGamesAndConfigFromServer(ctx);
        if (raw == null) return null;
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-57,-34,-77,-104,111}, 160));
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
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-88,-121,73,89,60,3,-51,-35,-71,-116}, 216), Context.MODE_PRIVATE);
            String tok = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{117,80,49,46,-7,-53,-111,-103,99,64,47,7}, 20), "");
            String ref = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{95,62,31,-60,-56,-68,-98,101,83,38,28,-52,-58,-66,-101,106,64}, 62), "");
            long expAt = sp.getLong(com.pp.gossiphub.Guard.d(new byte[]{-23,-60,-91,-70,112,76,41,4,-18,-64,-37,-91,-116}, 136), 0L);
            long now = System.currentTimeMillis() / 1000L;
            if (tok != null && !tok.isEmpty() && expAt > (now + 120L)) {
                return tok;
            }
            if (ref == null || ref.isEmpty()) return tok == null ? "" : tok;
            JSONObject cfg = getVaultConfig(ctx);
            if (cfg == null) return tok == null ? "" : tok;
            String fbTok = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-5,-34,-124,-114,118,83}, 157), "");
            String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{39,2,32,-11,-40,-91}, 65), "");
            if (fbTok.isEmpty() || fbKey.isEmpty()) return tok == null ? "" : tok;
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{69,51,1,17,-22,-30,-88,-126,106,92}, 34), com.pp.gossiphub.Guard.d(new byte[]{104,92,62,5,-13,-58,-68,-84,102,94,59,10,-32}, 26));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{67,53,9,-4,-56,-65,-125,85,93,39,12,-29,-53}, 49), ref);
            String raw = httpRequestDirect(fbTok + com.pp.gossiphub.Guard.d(new byte[]{-92,-47,-68,-127,42}, 155) + fbKey, com.pp.gossiphub.Guard.d(new byte[]{118,10,55,-41}, 38), body.toString());
            JSONObject r = new JSONObject(raw);
            String newId = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-4,-48,-116,-122,126,91,42,0}, 149), "");
            String newRef = r.optString(com.pp.gossiphub.Guard.d(new byte[]{-76,-128,98,81,39,18,-24,-64,-54,-78,-105,126,84}, 198), ref);
            long expIn = 3600L;
            try { expIn = Long.parseLong(r.optString(com.pp.gossiphub.Guard.d(new byte[]{-5,-59,-84,-110,104,92,43,40,-1,-37}, 158), com.pp.gossiphub.Guard.d(new byte[]{37,3,100,67}, 22))); } catch (Throwable ignored) {}
            if (!newId.isEmpty()) {
                sp.edit()
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{124,95,56,37,-16,-36,-120,-126,122,95,54,28}, 29), newId)
                        .putString(com.pp.gossiphub.Guard.d(new byte[]{2,-31,-62,-97,-83,-101,123,78,62,9,-15,-25,-93,-103,126,81,61}, 99), newRef)
                        .putLong(com.pp.gossiphub.Guard.d(new byte[]{-84,-113,104,117,61,7,-20,-61,-85,-69,102,90,49}, 205), now + expIn)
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
        return com.pp.gossiphub.Guard.d(new byte[]{25,100,89}, 43);
    }

    private static void populateUserLicenses(AccountResult out, JSONObject userObj) {
        if (out == null || userObj == null) return;
        out.email = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{59,16,-3,-46,-74}, 94), out.email).toLowerCase(Locale.US);
        out.uid = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{17,-22,-58}, 100), out.uid);
        out.displayName = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{94,48,11,-25,-38,-76,-115,76,92,48,29,-22}, 58), out.displayName);
        out.boundDeviceId = userObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-59,-87,-112,106,71,29,5,-27,-23,-41,-66,-103,68,83,61}, 167), out.boundDeviceId);
        out.allowReset = userObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{35,13,-20,-16,-55,-126,-114,126,73,60,12}, 66), false);
        JSONObject gl = userObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{47,6,-21,-64,-101,-113,107,66,37,49,13,-8,-49}, 72));
        long nowSec = System.currentTimeMillis() / 1000L;
        if (gl != null) {
            java.util.Iterator<String> keys = gl.keys();
            while (keys.hasNext()) {
                String gid = keys.next();
                JSONObject item = gl.optJSONObject(gid);
                if (item == null) continue;
                GameLicInfo info = new GameLicInfo();
                info.gameId = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-46,-75,-98,119,110,57,11}, 181), gid).toLowerCase(Locale.US);
                info.key = item.optString(com.pp.gossiphub.Guard.d(new byte[]{-70,-107,118}, 209), "");
                info.expiresAt = item.optLong(com.pp.gossiphub.Guard.d(new byte[]{-56,-76,-101,99,91,45,20,-39,-60,-80}, 173), 0L);
                info.durationDays = item.optInt(com.pp.gossiphub.Guard.d(new byte[]{-13,-61,-89,-107,103,91,62,30,-48,-54,-84,-107,120}, 151), 0);
                info.isExpired = info.expiresAt > 0L && nowSec > info.expiresAt;
                info.active = item.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{23,-10,-64,-70,-124,116}, 118), true) && !info.isExpired;
                out.gameLicenses.put(info.gameId, info);
            }
        }
    }

    private static void fetchCatalogIntoAccountResult(String fbDb, String tok, AccountResult out) {
        try {
            String rawG = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-127,-86,-115,102,79,58,70,-19,-43,-86,-118}, 174), tok), com.pp.gossiphub.Guard.d(new byte[]{-8,-101,-87}, 191), null);
            JSONArray arr = normalizeGamesNode(rawG);
            if (arr.length() > 0) out.gamesJson = arr.toString();
        } catch (Throwable ignored) {}
        try {
            String rawAu = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-31,-116,124,91,21,28,-8,-61,-89,-111,97,13,40,18,-17,-15}, 206), tok), com.pp.gossiphub.Guard.d(new byte[]{12,47,-35}, 75), null);
            if (rawAu != null && rawAu.trim().startsWith("{") && !rawAu.contains(com.pp.gossiphub.Guard.d(new byte[]{115,47,-25,-38,-71,-100,41}, 81))) {
                out.appUpdateJson = rawAu.trim();
                JSONObject au = new JSONObject(rawAu);
                out.adminTelegram = au.optString(com.pp.gossiphub.Guard.d(new byte[]{72,44,10,-17,-53,-101,-105,103,77,37,56,12,-4,-47}, 41), "").trim();
            }
        } catch (Throwable ignored) {}
    }

    private static AccountResult authAndBindDevice(Context ctx, String mode, String name, String email, String password) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{49,-60,-29,-32,-104,-68,85,119}, 98);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-22,-84,-107,101,120,76,52,8,-30,-102,-87,-118,120,66,48,23,-25,-37,-66,-98,47,90,63,5,-20,-51,-84,-102,98,66,107}, 163);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-107,-93,84,108,107,1,59,-35,-14,-106}, 195);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{64,87,50,5,-3,-57,-71,-107,43,92,40,29,-21,-46,-27,-120,108,65,42,5,27,-80}, 19);
            return out;
        }
        String fbAuth = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-64,-89,-69,98,87,53,8}, 166), "");
        String fbKey = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{6,29,-63,-42,-71,-126}, 96), "");
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{93,56,38,-4,-43}, 59), "");
        if (fbAuth.isEmpty() || fbKey.isEmpty() || fbDb.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-101,-79,81,106,17,33,-64}, 216);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-125,-115,113,71,35,1,12,-5,-99,-65,-108,116,95,49,16,-29,-57,-75,-121,123,94,62,79,-29,-60,-65,-104,99,71,47,73}, 197);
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
            String ep = com.pp.gossiphub.Guard.d(new byte[]{-18,-43,-68,-108,108,72}, 157).equals(mode) ? com.pp.gossiphub.Guard.d(new byte[]{17,60,31,-8,-43,-84,-106,99,69,111,7,-6,-43,-65,-91,127,17,38,9,-14,-105}, 62) : com.pp.gossiphub.Guard.d(new byte[]{62,81,44,13,-30,-39,-91,-98,122,18,52,15,-30,-54,-118,-116,86,73,75,54,45,-3,-56,-87,-114,119,69,50,74,-1,-42,-85,-52}, 17);
            JSONObject authBody = new JSONObject();
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{36,13,30,-9,-47}, 65), cleanEmail);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{94,44,31,-8,-35,-90,-102,99}, 46), password == null ? "" : password);
            authBody.put(com.pp.gossiphub.Guard.d(new byte[]{79,57,15,-17,-53,-74,-92,115,86,33,1,-9,-27,-65,-124,107,67}, 61), true);
            String authRaw = httpRequestDirect(fbAuth + ep + fbKey, com.pp.gossiphub.Guard.d(new byte[]{42,-42,-21,-125}, 122), authBody.toString());
            JSONObject authRes = new JSONObject(authRaw);
            String uid = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{37,7,-28,-57,-87,-83,103}, 73), "");
            String idTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{58,22,-59,-33,-92,-117,99}, 83), "");
            String refTok = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{78,62,28,-21,-35,-92,-98,65,91,56,23,-1}, 60), "");
            long expIn = 3600L;
            try { expIn = Long.parseLong(authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{16,-20,-61,-69,-125,117,92,7,3}, 117), com.pp.gossiphub.Guard.d(new byte[]{-94,-122,-1,-34}, 145))); } catch (Throwable ignored) {}
            if (uid.isEmpty() || idTok.isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-60,-15,-105,-86,94,101,109,12}, 133);
                out.error = extractFirebaseError(authRaw, com.pp.gossiphub.Guard.d(new byte[]{59,-20,-52,-65,-109,123,64,58,17,-16,-60,-90,-127,99,12,45,11,-32,-60,-94,-126,43}, 122));
                return out;
            }

            out.uid = uid;
            out.email = authRes.optString(com.pp.gossiphub.Guard.d(new byte[]{0,-23,-62,-85,-115}, 101), cleanEmail).toLowerCase(Locale.US);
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
                out.code = com.pp.gossiphub.Guard.d(new byte[]{25,57,-51,-13,-102,-67,72,116,20,58,-35,-9,-107}, 93);
                out.error = devBanErr;
                return out;
            }

            String userUrl = appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{77,-12,-45,-38,-84,-114,51}, 98) + uid + com.pp.gossiphub.Guard.d(new byte[]{-85,-50,-80,-115,111}, 133), idTok);
            String curRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{58,-39,-17}, 125), null);
            if (curRaw != null && curRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-108,-118,-100,103,70,33,82}, 182))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-17,-120,-65,88,102,29,37,-60}, 189);
                out.error = extractFirebaseError(curRaw, com.pp.gossiphub.Guard.d(new byte[]{12,22,-10,-44,-71,-111,51,70,62,80,-18,-51,-82,-119,120,89,105,29,-12,-61,-73,-60,103,67,53,1,29,-1,-50,-71,-43}, 89));
                return out;
            }

            if (curRaw == null || curRaw.trim().isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{-11,-49,-75,-108}, 155).equals(curRaw.trim())) {
                JSONObject newUser = new JSONObject();
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{68,57,11}, 49), uid);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-81,-124,105,78,42}, 202), out.email);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{3,-17,-42,-76,-113,99,88,31,49,31,-16,-39}, 103), cleanName);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-15,-35,-92,-98,107,113,41,9,-3,-61,-86,-115,88,79,33}, 147), devId);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{39,7,-9,-55,-36,-69,-94,113,84,62,28,-12}, 67), devModel);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-49,-67,-100,84,92,44,26,-12,-49,-86,-118}, 174), appVer);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{119,86,32,26,-28,-44}, 22), true);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{10,-26,-56,-85,-127,103}, 104), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-70,-106,120,106,38,22,-13,-62,-65,-127}, 216), "");
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-7,-37,-70,-102,99,108,32,20,-29,-54,-70}, 152), false);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{42,26,-30,-57,-79,-127,103,125,32,20}, 73), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{-23,-59,-80,-106,94,76,80,57,20,-14}, 133), nowSec);
                newUser.put(com.pp.gossiphub.Guard.d(new byte[]{123,90,55,28,-57,-37,-65,-106,113,93,33,20,-29}, 28), new JSONObject());
                String putRaw = httpRequestDirect(userUrl, com.pp.gossiphub.Guard.d(new byte[]{-24,-126,-94}, 184), newUser.toString());
                if (putRaw != null && putRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{112,46,-8,-37,-70,-99,46}, 82))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-8,-99,-84,69,121,18,54,-54,-10,-124,-65,-70,76,111}, 170);
                    out.error = extractFirebaseError(putRaw, com.pp.gossiphub.Guard.d(new byte[]{96,36,13,-17,-57,-91,-64,-117,113,29,47,26,-20,-36,-8,-109,115,67,61,16,-9,-111,-78,-122,96,73,37,5,-19,-121}, 38));
                    return out;
                }
                out.boundDeviceId = devId;
            } else {
                JSONObject uObj = new JSONObject(curRaw);
                if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-14,-47,-91,-103,121,75}, 147), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-39,-69,-105,118,82,50}, 187), false)) {
                    String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-16,-48,-66,-80,124,72,45,24,-27,-57}, 146), "").trim();
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-127,-100,-67,82,105,21,46,-58,-6,-106,-72,91,113,23}, 192);
                    out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-54,-43,-75,-120,58,88,59,20,-7,-64,-70,-121,50,89,49,28,-82,-49,-87,-114,100,9,42,6,-24,-53,-95,-121,45,69,41,44,31,-1,-48,-66,-98,57,90,46,86,-44,-48,-66,-101,127,30}, 158) : (com.pp.gossiphub.Guard.d(new byte[]{127,62,31,-12,-49,-73,-116,55,116,52,26,-3,-41,-75,-54,47}, 62) + br);
                    return out;
                }
                String boundId = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{58,24,-29,-37,-80,-84,118,84,38,6,-19,-56,-109,-126,110}, 88), "").trim();
                boolean matchesPerm = !boundId.isEmpty() && boundId.equals(devId);
                boolean matchesLegacy = !boundId.isEmpty() && !legacyDevId.isEmpty() && boundId.equals(legacyDevId);
                if (!boundId.isEmpty() && !matchesPerm && !matchesLegacy) {
                    String prevModel = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{93,61,1,-1,-42,-79,-84,127,94,52,10,-30}, 57), boundId);
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{92,127,24,53,-52,-10,-125,-87,81,113,5,59,-46,-11,-112,-94,66,111,0,47,-51}, 29);
                    out.boundDeviceId = boundId;
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-120,-117,100,73,48,10,-9,-126,-83,-113,-100,117,88,56,91,-18,-42,-8,-106,120,90,32,27,-9,-61,-16,-117,107,91,37,8,-17,-119,-32}, 201) + prevModel + com.pp.gossiphub.Guard.d(new byte[]{-101,-1,-48,66,91,33,24,-30,-121,-83,-115,113,79,38,1,-93,-50,-82,-121,-106,112,29,53,8,-70,-41,-73,-125,54,84,56,31,-3,-58,-75,-117,32,13,15,4,-28,-35,-87,-124,114,5,37,7,-17,-56,-82,-1,-118,114,28,46,20,-5,-47,-71,-110,59}, 178);
                    return out;
                }
                if (boundId.isEmpty() || matchesLegacy) {
                    httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-26,-99,116,67,55,23,-84}, 201) + uid + com.pp.gossiphub.Guard.d(new byte[]{-123,-85,-121,114,72,33,59,-25,-57,-73,-119,-100,123,98,53,31,-76,-45,-85,-104,120}, 170), idTok), com.pp.gossiphub.Guard.d(new byte[]{61,-39,-1}, 109), "\"" + devId + "\"");
                    if (matchesLegacy && !legacyDevId.equals(devId)) {
                        httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-77,-50,-87,-100,106,68,121}, 156) + uid + com.pp.gossiphub.Guard.d(new byte[]{-18,-116,-102,121,92,63,2,-59,-35,-67,-127,127,86,49,44,-5,-43,-2,-123,125,66,34}, 193), idTok), com.pp.gossiphub.Guard.d(new byte[]{61,-39,-1}, 109), JSONObject.quote(legacyDevId));
                    }
                }
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-75,-52,-85,-110,100,70,123}, 154) + uid + com.pp.gossiphub.Guard.d(new byte[]{111,59,27,-21,-43,-72,-97,70,85,56,18,-16,-40,-3,-104,98,95,33}, 64), idTok), com.pp.gossiphub.Guard.d(new byte[]{-32,-102,-70}, 176), JSONObject.quote(devModel));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-23,-112,119,70,48,18,-81}, 198) + uid + com.pp.gossiphub.Guard.d(new byte[]{94,-15,-33,-66,-78,122,78,56,26,-31,-56,-88,-53,110,80,45,15}, 113), idTok), com.pp.gossiphub.Guard.d(new byte[]{49,-43,-53}, 97), JSONObject.quote(appVer));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{122,1,-32,-41,-93,-125,32}, 85) + uid + com.pp.gossiphub.Guard.d(new byte[]{-27,-123,105,84,50,58,-24,-52,-91,-120,110,49,84,46,19,-11}, 202), idTok), com.pp.gossiphub.Guard.d(new byte[]{119,19,49}, 39), String.valueOf(nowSec));
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-123,-68,-101,98,84,54,75}, 170) + uid + com.pp.gossiphub.Guard.d(new byte[]{24,51,24,-11,-38,-66,-33,122,92,33,3}, 55), idTok), com.pp.gossiphub.Guard.d(new byte[]{-54,-20,-116}, 154), JSONObject.quote(out.email));
                populateUserLicenses(out, uObj);
                out.boundDeviceId = devId;
            }

            fetchCatalogIntoAccountResult(fbDb, idTok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-35,-6}, 146);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-128,-88,88,116,15,59,-38}, 206);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{73,85,59,27,-12,-46,-10,-127,123,19,49,30,-2,-63,-85,-114,120,11,62,6,-88,-31,-81,-105,97,65,35,18,-27,-79,-98,-98,-108,126,89,50,88,-2,-40,-95,-111,97,92,52,4,-81,-51,-94,-126,101,79,42,28,-18,-55,-85,-54}, 28);
            return out;
        }
    }

    public static AccountResult loginAccountWithEmail(Context ctx, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{85,55,16,-1,-37}, 57), "", email, password);
    }

    public static AccountResult registerAccountWithEmail(Context ctx, String name, String email, String password) {
        return authAndBindDevice(ctx, com.pp.gossiphub.Guard.d(new byte[]{-59,-68,-109,125,71,33}, 182), name, email, password);
    }

    public static AccountResult checkAccountStatus(Context ctx, String email) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{20,35,-58,-5,-123,-93,72,108}, 71);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-49,-53,-80,-122,101,83,41,43,7,-67,-52,-87,-107,109,93,52,2,-4,-37,-67,-46,101,66,38,9,-22,-55,-71,-113,109,6}, 134);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{22,30,43,-47,-24,-124,-68,88,113,27}, 64);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-11,-96,-121,118,80,40,20,6,-66,-53,-67,-114,118,77,120,27,-7,-42,-65,-106,118,31}, 166);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-53,-82,-76,110,75}, 173), "");
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{60,27,-43,-59,-96,-105,89,73,45,0}, 76), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-29,-62,-93,-128,-117,116,88}, 130), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-46,-12,-114,-90,84,120,17,50,-47,-9,-115,-72,94}, 156);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{20,15,-25,-64,-77,-70,-34,110,85,60,20,-71,-47,-71,-42,116,83,50,27,-1,-98}, 68);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;
        try {
            String raw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-32,-101,126,73,57,25,-90}, 207) + uid + com.pp.gossiphub.Guard.d(new byte[]{-101,-66,-128,125,95}, 181), tok), com.pp.gossiphub.Guard.d(new byte[]{9,40,-40}, 78), null);
            if (raw == null || raw.trim().isEmpty()) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-122,-94,82,122,1,49,-48}, 200);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-122,-126,114,82,43,17,-23,-127,-75,-79,-97,107,93,50,22,-8,-38,-69,-109,59}, 200);
                return out;
            }
            if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-89,-5,-85,-106,117,80,29}, 133))) {
                if (raw.contains(com.pp.gossiphub.Guard.d(new byte[]{-15,-83,121,68,59,30,-81,-106,-1,-38,56}, 211))) {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{-126,-73,85,104,96,27,37,-52,-14,-120,-68,92}, 195);
                    out.error = com.pp.gossiphub.Guard.d(new byte[]{-56,-33,-86,-117,126,89,59,84,-10,-54,-95,-103,125,75,41,76,-28,-40,-23,-116,102,82,36,6,-30,-47,-92,-64,-115,107,81,57,8,-70,-35,-67,-103,127,80,48,93}, 155);
                } else {
                    out.code = com.pp.gossiphub.Guard.d(new byte[]{52,-36,-20,-120,-77,71,102}, 122);
                    out.error = extractFirebaseError(raw, com.pp.gossiphub.Guard.d(new byte[]{105,60,10,-31,-45,-89,-44,112,90,52,19,-28,-114,-85,-115,98,70,44,12,-87}, 58));
                }
                return out;
            }
            if (com.pp.gossiphub.Guard.d(new byte[]{-30,-34,-90,-123}, 140).equals(raw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-25,-122,-89,76,119,15,52,32,-48,-14,-120,-92,92,118,13,57,-46}, 166);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{127,62,31,-12,-49,-73,-116,55,68,48,23,-4,-64,-75,-48,125,75,32,3,-3,-49,-83,-56,101,95,101,37,-25,-49,-88,-114,-47}, 62);
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{114,16,34,-38,-15,-108,-81,77,111,3,34,-50,-18}, 54);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(raw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{12,-17,-33,-93,-97,109}, 109), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{2,30,-16,-45,-71,-97}, 96), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-3,-33,-77,-93,105,95,56,11,-8,-40}, 159), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{15,46,-49,-28,-97,-89,92,120,4,36,-54,-19,-121,-91}, 78);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{-44,-9,-41,-82,-36,122,89,58,23,-30,-40,-95,-44,122,65,113,18,-18,-64,-93,-119,111,5,45,1,-12,-57,-89,-120,102,70,97,2,6,-66,-4,-72,-106,115,87,118}, 128) : (com.pp.gossiphub.Guard.d(new byte[]{109,40,9,-26,-35,-87,-110,37,102,34,12,-17,-59,-37,-28,-35}, 44) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{127,83,46,20,-3,-25,-77,-109,99,93,48,23,-50,-39,-85}, 29), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-31,-104,127,78,56,26,-89}, 206) + uid + com.pp.gossiphub.Guard.d(new byte[]{78,-30,-16,-53,-77,-104,68,94,60,14,-2,-43,-80,-85,122,86,127,26,-4,-63,-93}, 97), tok), com.pp.gossiphub.Guard.d(new byte[]{-99,-71,95}, 205), "\"" + devId + "\"");
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{105,16,-9,-58,-80,-110,47}, 70) + uid + com.pp.gossiphub.Guard.d(new byte[]{48,82,56,27,-6,-39,-96,-89,115,83,35,29,-16,-41,-114,-103,107,0,39,31,-28,-60}, 31), tok), com.pp.gossiphub.Guard.d(new byte[]{5,33,-57}, 85), JSONObject.quote(legacyDevId));
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-6,-103,-70,87,98,24,33,-53,-9,-105,-89,89,108,11,50,-64,-28,-119,-94,77,99}, 187);
                out.error = bound.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{33,-31,-43,-85,-126,101,63,75,51,30,-12,-49,-73,-100,57,22,5,24,-10,-45,-94,-107,47,93,36,11,-27,-118,-96,-122,39,71,34,5,-22,-52,-17}, 101) : com.pp.gossiphub.Guard.d(new byte[]{-44,-41,-80,-99,100,94,59,78,-28,-33,-21,-120,102,93,41,2,-91,-48,-84,-62,96,78,80,42,21,-7,-55,-6,-99,125,65,63,22,-15,-99,-14,-78,127,65,58,12,-17,-33,-22,-88,108,74,47,11,-92,-41,-83,-63,117,113,92,52,18,-1,-108}, 149);
                return out;
            }
            out.uid = uid;
            out.email = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-16,-45,-84,-79,104,65,42,3,-27}, 145), "");
            out.idToken = tok;
            out.serverTime = nowSec;
            populateUserLicenses(out, uObj);
            fetchCatalogIntoAccountResult(fbDb, tok, out);
            out.ok = true;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{101,2}, 42);
            return out;
        } catch (Throwable t) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-128,-88,88,116,15,59,-38}, 206);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{10,16,-4,-34,-73,-97,57,76,56,86,-26,-51,-67,-111,49,71,38,26,-27,-116,-115,-125,123,77,37,7,-10,-63,-19}, 95);
            return out;
        }
    }

    public static AccountResult redeemGameKey(Context ctx, String email, String redeemKey, String targetGameId) {
        AccountResult out = new AccountResult();
        if (!verify(ctx)) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-4,-117,-82,83,109,11,32,-60}, 175);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{100,34,31,-17,-50,-70,-114,114,92,100,19,-16,-50,-76,-70,-99,105,85,52,20,-71,-52,-91,-97,114,83,54,0,-12,-44,-31}, 45);
            return out;
        }
        JSONObject cfg = getVaultConfig(ctx);
        if (cfg == null) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-14,-126,-73,77,116,96,24,60,-43,-9}, 164);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{102,49,16,-25,-61,-71,-101,119,13,58,10,-1,-59,-68,-57,106,74,39,8,-25,-59,-18}, 53);
            return out;
        }
        String fbDb = cfg.optString(com.pp.gossiphub.Guard.d(new byte[]{-12,-45,-113,-117,108}, 146), "");
        String cleanKey = redeemKey == null ? "" : redeemKey.trim().toUpperCase(Locale.US).replaceAll(com.pp.gossiphub.Guard.d(new byte[]{119,21,43,-92,-14,-9,-53,60,123,110,63}, 44), "");
        String targetGid = targetGameId == null ? "" : targetGameId.trim().toLowerCase(Locale.US);
        if (cleanKey.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-63,-20,-111,-72,84,96,21,54,-53,-13,-123,-101}, 138);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{-47,-52,-38,-65,-114,121,27,63,23,-20,-46,-92,-43,117,19,36,16,-4,-58,-86,-51,126,78,46,12,-19,-54,-26,-114,97,90,108}, 129);
            return out;
        }
        android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{74,41,39,-5,-34,-91,-85,127,91,50}, 58), Context.MODE_PRIVATE);
        String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{-11,-48,-79,-82,101,70,42}, 148), "");
        String tok = ensureFreshIdToken(ctx);
        if (uid == null || uid.trim().isEmpty() || tok.isEmpty()) {
            out.code = com.pp.gossiphub.Guard.d(new byte[]{11,43,-41,-3,-115,-81,-72,89,120,24,36,-45,-9}, 69);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{22,9,-31,-62,-79,-124,32,108,87,58,18,-69,-45,-73,-40,113,95,39,7,-25,-100}, 70);
            return out;
        }
        String devId = getDeviceId(ctx);
        String legacyDevId = getLegacyDeviceId(ctx);
        long nowSec = System.currentTimeMillis() / 1000L;

        try {
            String uRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-78,-55,-88,-97,107,75,120}, 157) + uid + com.pp.gossiphub.Guard.d(new byte[]{-110,-79,-119,118,86}, 188), tok), com.pp.gossiphub.Guard.d(new byte[]{113,16,32}, 54), null);
            if (uRaw == null || com.pp.gossiphub.Guard.d(new byte[]{-28,-36,-92,-117}, 138).equals(uRaw.trim()) || uRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{125,33,-11,-56,-81,-118,59}, 95))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{10,41,-54,-25,-110,-88,81,123,10,44,-41,-31,-13,-105,-71}, 75);
                out.error = extractFirebaseError(uRaw, com.pp.gossiphub.Guard.d(new byte[]{30,29,-2,-45,-82,-108,109,24,52,30,-16,-41,-72,-46,119,81,38,2,-24,-56,-27,-54,90,65,32,8,-91,-51,-83,-62,96,71,94,55,19,-78}, 95));
                return out;
            }
            String devBanErr = checkDeviceBanReason(fbDb, devId, tok);
            if (devBanErr == null && !legacyDevId.isEmpty() && !legacyDevId.equals(devId)) {
                devBanErr = checkDeviceBanReason(fbDb, legacyDevId, tok);
            }
            if (devBanErr != null) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-1,-97,-81,81,116,19,42,-42,-14,-100,-65,85,107}, 187);
                out.error = devBanErr;
                return out;
            }
            JSONObject uObj = new JSONObject(uRaw);
            if (!uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{54,21,-31,-35,-91,-105}, 87), true) || uObj.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-58,-94,-116,111,69,91}, 164), false)) {
                String br = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-93,-127,-111,65,79,57,26,-23,-42,-74}, 193), "").trim();
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-124,-89,64,109,20,46,43,-63,-1,-99,-75,84,124,28}, 197);
                out.error = br.isEmpty() ? com.pp.gossiphub.Guard.d(new byte[]{119,42,8,-13,-65,-33,-66,-97,116,79,55,12,-73,-33,-90,-44,113,83,63,30,-22,-54,-30,-120,98,89,40,10,-21,-61,-95,-54}, 35) : (com.pp.gossiphub.Guard.d(new byte[]{37,-32,-63,-82,-107,-111,106,29,30,26,-12,-41,-67,-109,44,21}, 100) + br);
                return out;
            }
            String bound = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{126,84,47,23,-4,-24,-78,-112,98,90,49,20,-49,-58,-86}, 28), "").trim();
            boolean matchesLegacy = !bound.isEmpty() && !legacyDevId.isEmpty() && bound.equals(legacyDevId);
            if (matchesLegacy && !legacyDevId.equals(devId)) {
                httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-119,-80,-105,102,80,50,79}, 166) + uid + com.pp.gossiphub.Guard.d(new byte[]{-120,-92,-118,113,77,38,62,-28,-6,-56,-76,-97,126,101,48,28,-71,-36,-90,-101,125}, 167), tok), com.pp.gossiphub.Guard.d(new byte[]{-123,-95,71}, 213), "\"" + devId + "\"");
                bound = devId;
            }
            if (bound.isEmpty() || !bound.equals(devId)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-3,-104,-71,86,109,25,34,-54,-16,-106,-92,88,115,10,49,-63,-29,-120,-95,76,108}, 188);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-105,-106,119,92,39,31,-28,-113,-89,-98,44,71,37,10,-29,-62,-94,-59,112,76,98,0,-18,-16,-54,-75,-103,105,26,61,29,-31,-33,-74,-111,61}, 214);
                return out;
            }

            String kRaw = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-17,-77,-105,126,89,53,9,-4,-53,-8}, 192) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{-76,-45,-85,-104,120}, 154), tok), com.pp.gossiphub.Guard.d(new byte[]{21,52,-60}, 82), null);
            if (kRaw == null || com.pp.gossiphub.Guard.d(new byte[]{67,57,7,-26}, 45).equals(kRaw.trim())) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-103,-76,73,112,0,34,-40,-12,-116,-90,93,105,2}, 210);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{16,4,-28,-6,-37,-80,-36,120,85,61,29,-73,-40,-70,-128,51,84,62,5,-31,-54,-29,-52,72,66,44,11,-20,-122,-90,-117,103,71,97,15,13,-66,-34,-77,-107,110,88,59,3,-74,-12,-80,-98,123,95,126}, 66);
                return out;
            }
            if (kRaw.contains(com.pp.gossiphub.Guard.d(new byte[]{-84,-14,-92,-97,126,89,106}, 142))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{17,54,-59,-30,-32,-101,-81,78}, 67);
                out.error = extractFirebaseError(kRaw, com.pp.gossiphub.Guard.d(new byte[]{119,49,6,-30,-56,-88,-53,126,70,104,17,-29,-41,-83,-123,123,1,35,48,26,-8,-110}, 49));
                return out;
            }
            JSONObject lic = new JSONObject(kRaw);
            if (!lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-81,-114,120,66,60,12}, 206), true)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{85,120,5,36,-56,-4,-114,-72,93,112,16}, 30);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-116,-97,127,70,116,1,-9,-43,-75,-118,99,13,47,4,-18,-52,-24,-113,103,86,100,1,-25,-60,-82,-1,-102,116,79,58,24,-11,-35,-77,-40}, 216);
                return out;
            }
            int maxDev = Math.max(1, lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-32,-51,-77,-75,109,77,49,15,-26,-63,-80}, 141), 1));
            JSONObject usedMap = lic.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{92,59,2,-30,-6,-96,-122,116,72,35,58,13}, 41));
            if (usedMap == null) usedMap = new JSONObject();
            String legacyDev = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{77,59,25,-7,-34,-73,-100,124,104,50,16,-30,-38,-79,-108}, 63), "").trim();
            if (usedMap.length() == 0 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-43,-93,-127,97,70,47,4,-28}, 167), false) && !legacyDev.isEmpty()) {
                JSONObject leg = new JSONObject();
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{65,33,21,-21,-62,-91,-128,-105,121}, 37), legacyDev);
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{105,82,62}, 28), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{-48,-92,-124,-102,123,80,57,31,-59,-37,-95}, 162), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{75,32,13,-30,-58}, 46), lic.optString(com.pp.gossiphub.Guard.d(new byte[]{20,-32,-64,-90,-121,108,69,91,1,24,-15,-38,-77,-107}, 102), ""));
                leg.put(com.pp.gossiphub.Guard.d(new byte[]{2,-22,-54,-88,-119,102,79,45,55,-26,-46}, 112), lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{29,-21,-55,-87,-114,103,76,44,56,-25,-47}, 111), 0L));
                usedMap.put(legacyDev, leg);
            }
            if (usedMap.has(devId) || (!legacyDevId.isEmpty() && usedMap.has(legacyDevId))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{106,5,6,33,-36,-16,-119,-65,88,124,14,41,-64,-25,-106,-74,78,116,10,56,-60,-17,-114}, 33);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-111,-116,106,81,97,12,22,-3,-40,-78,-120,127,25,51,18,-17,-107,-67,-128,50,80,60,29,-21,-52,-88,-110,42,72,43,19,-17,-45,-91,-105,103,69,96,48,16,-67,-56,-77,-109,106,24,51,19,-29,-35,-80,-105,63}, 197);
                return out;
            }
            int curUsedCnt = Math.max(usedMap.length(), lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{42,13,-8,-40,-124,-103,118,77,57,2}, 95), 0));
            if (curUsedCnt >= maxDev || (maxDev <= 1 && lic.optBoolean(com.pp.gossiphub.Guard.d(new byte[]{-53,-67,-109,115,80,57,22,-10}, 185), false))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-61,-30,-97,-70,69,111,16,36,-63,-37,-25,-126,-82,94,126,28,61,-38,-13,-111}, 136);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{-13,-82,-116,119,3,41,4,-7,-65,-42,-68,-113,59,72,60,25,-12,-34,-80,-112,51,91,37,3,-81,-61,-84,-108,98,71,60,5,-89,-62,-96,-110,106,65,36,64,19,-9,-48,-75,-113,58,17}, 167) + curUsedCnt + "/" + maxDev + com.pp.gossiphub.Guard.d(new byte[]{6,33,1,-11,-53,-94,-123,-116,55,19}, 38);
                return out;
            }
            String licGame = lic.optString(com.pp.gossiphub.Guard.d(new byte[]{2,-27,-50,-89,-66,105,123}, 101), "").trim().toLowerCase(Locale.US);
            if (licGame.isEmpty()) {
                JSONArray ag = lic.optJSONArray(com.pp.gossiphub.Guard.d(new byte[]{-89,-119,104,76,53,4,-28,-64,-39,-68,-111,126,73}, 198));
                if (ag != null && ag.length() > 0) licGame = ag.optString(0, "").trim().toLowerCase(Locale.US);
            }
            if (licGame.isEmpty() || com.pp.gossiphub.Guard.d(new byte[]{89,59,26}, 56).equals(licGame) || "*".equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{31,36,-36,-5,-121,-78,75,106,7,44,-41,-29,-113,-74,69,97,14,36,-60}, 82);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{117,61,31,-19,-49,-95,-52,44,107,37,4,-89,-31,-92,-119,102,81,102,64,20,-5,-60,-81,-37,123,75,61,87,-14,-36,-89,-110,112,93,53,11,-96,-115,-125,-123,102,80,104,23,-29,-41,-23,-109,112,78,36,42,29,-23,-100,-80,-97,96,75,119,23,-25,-47,-13,-124,112,92,38,10,-93}, 50);
                return out;
            }
            if (!targetGid.isEmpty() && !targetGid.equals(licGame)) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{84,115,28,53,-48,-29,-124,-65,70,107,29,43,-49}, 19);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{1,28,-6,-63,-15,-101,106,87,109,5,-8,-118,-81,-121,117,6,98}, 85) + licGame + com.pp.gossiphub.Guard.d(new byte[]{80,-70,-107,-70,-100,102,17,119}, 119) + targetGid + com.pp.gossiphub.Guard.d(new byte[]{-9,-63}, 208);
                return out;
            }

            int durDays = lic.optInt(com.pp.gossiphub.Guard.d(new byte[]{-40,-82,-120,120,76,62,25,-5,-21,-73,-109,104,67}, 188), 0);
            long licExpiresAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{-24,-44,-69,-125,123,77,52,57,-28,-48}, 141), 0L);
            long firstRedeemedAt = lic.optLong(com.pp.gossiphub.Guard.d(new byte[]{55,25,-3,-35,-71,-77,121,79,45,13,-30,-53,-96,-128,92,67,53}, 81), 0L);
            if (durDays > 0 && licExpiresAt > 0L && nowSec >= licExpiresAt) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{-51,-32,-99,-68,71,121,16,22,44,-40,-8}, 134);
                out.error = com.pp.gossiphub.Guard.d(new byte[]{79,82,48,11,-73,-38,-68,-105,118,92,34,21,-81,-59,-88,-107,43,66,40,27,-89,-57,-87,-106,102,67,37,25,95,-5,-59,-84,-110,104,92,60,89}, 27);
                return out;
            }
            JSONObject curGl = uObj.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{88,63,16,-7,-28,-74,-112,123,82,56,6,-15,-64}, 63));
            long curExp = 0L;
            if (curGl != null && curGl.optJSONObject(licGame) != null) {
                curExp = curGl.optJSONObject(licGame).optLong(com.pp.gossiphub.Guard.d(new byte[]{-15,-53,-94,-104,98,74,61,50,-19,-33}, 148), 0L);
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
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-26,-63,-46,-69,-94,117,95}, 129), licGame);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{93,47,6,-4,-58,-74,-127,78,81,59}, 56), newExp);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-12,-38,-68,-116,120,66,37,7,-41,-61,-89,-100,119}, 144), durDays);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{11,26,-25}, 96), cleanKey);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{40,28,-4,-46,-77,-104,113,87,13,16,-28}, 90), nowSec);
            entry.put(com.pp.gossiphub.Guard.d(new byte[]{-47,-84,-102,100,90,46}, 176), true);
            String pUser = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-68,-57,-94,-107,125,93,98}, 147) + uid + com.pp.gossiphub.Guard.d(new byte[]{99,12,-21,-60,-83,-72,106,76,39,6,-20,-46,-91,-84,-47}, 76) + licGame + com.pp.gossiphub.Guard.d(new byte[]{6,45,21,-22,-54}, 40), tok), com.pp.gossiphub.Guard.d(new byte[]{20,54,-42}, 68), entry.toString());
            if (pUser != null && pUser.contains(com.pp.gossiphub.Guard.d(new byte[]{-11,-87,125,64,39,2,-77}, 215))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{35,-43,-21,-117,-88,65,116,12,40,-63,-21}, 113);
                out.error = extractFirebaseError(pUser, com.pp.gossiphub.Guard.d(new byte[]{-106,-114,103,65,41,15,-86,-35,-89,-57,103,70,48,10,-12,-64,-76,-70,-34,122,93,54,31,-71,-41,-71,-42,116,87,48,29,-28,-34,-69,-64}, 208));
                return out;
            }

            JSONObject devRec = new JSONObject();
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-69,-117,117,88,63,38,-15,-45}, 191), devId);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{93,46,2}, 40), uid);
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{82,59,20,-3,-33}, 55), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{59,16,-3,-46,-74}, 94), email));
            devRec.put(com.pp.gossiphub.Guard.d(new byte[]{56,12,-20,-62,-93,-120,97,71,29,0,-12}, 74), nowSec);
            usedMap.put(devId, devRec);
            int newUsedCnt = usedMap.length();

            JSONObject licPatch = new JSONObject();
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{49,16,-25,-59,-97,-69,-101,107,85,56,31,-22}, 68), usedMap);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{55,18,-27,-5,-31,-66,-109,110,84,45}, 66), newUsedCnt);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-54,-89,-99,91,71,39,23,-23,-4,-37,-82}, 167), maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-71,-113,109,77,34,11,-32,-64}, 203), newUsedCnt >= maxDev);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-29,-43,-85,-117,104,65,46,14,-42,-54,-66}, 145), uid);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{82,90,58,24,-7,-42,-65,-99,71,82,59,20,-3,-33}, 32), uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{-62,-85,-124,109,79}, 167), email));
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{84,32,0,-26,-57,-84,-123,-101,65,89,57,13,-13,-38,-67}, 38), devId);
            licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{-30,-54,-86,-120,105,70,47,13,-41,-58,-78}, 144), nowSec);
            if (firstRedeemedAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{51,29,-31,-63,-91,-81,125,75,41,9,-18,-57,-84,-116,88,71,49}, 85), nowSec);
            if (durDays > 0 && licExpiresAt == 0L) licPatch.put(com.pp.gossiphub.Guard.d(new byte[]{127,65,40,30,-28,-48,-89,-84,115,69}, 26), newExp);
            String pLic = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{84,-10,-48,-69,-110,120,70,49,0,-67}, 123) + cleanKey + com.pp.gossiphub.Guard.d(new byte[]{83,-10,-56,-75,-105}, 125), tok), com.pp.gossiphub.Guard.d(new byte[]{8,54,-62,-10,-100}, 88), licPatch.toString());
            if (pLic != null && pLic.contains(com.pp.gossiphub.Guard.d(new byte[]{-114,-108,-126,125,92,55,68}, 172))) {
                out.code = com.pp.gossiphub.Guard.d(new byte[]{9,63,-35,-3,-110,-69,74,114,18,59,-35}, 91);
                out.error = extractFirebaseError(pLic, com.pp.gossiphub.Guard.d(new byte[]{24,28,-11,-41,-65,-99,56,67,57,85,-7,-46,-96,-102,48,68,43,20,-84,-39,-81,-115,109,66,43,0,-32,-115}, 94));
                return out;
            }

            String freshU = httpRequestDirect(appendAuth(fbDb + com.pp.gossiphub.Guard.d(new byte[]{-8,-125,102,81,33,1,-66}, 215) + uid + com.pp.gossiphub.Guard.d(new byte[]{0,39,31,-28,-60}, 46), tok), com.pp.gossiphub.Guard.d(new byte[]{-127,-96,80}, 198), null);
            out.uid = uid;
            out.email = uObj.optString(com.pp.gossiphub.Guard.d(new byte[]{121,86,59,16,-12}, 28), email);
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
            out.code = com.pp.gossiphub.Guard.d(new byte[]{52,-47}, 123);
            return out;
        } catch (Throwable t) {
            out.ok = false;
            out.code = com.pp.gossiphub.Guard.d(new byte[]{-12,-100,-84,72,115,7,38}, 186);
            out.error = com.pp.gossiphub.Guard.d(new byte[]{50,-24,-60,-90,-113,103,1,52,48,94,-17,-39,-65,-97,124,85,119,29,-16,-51,-3,-46,82,88,42,13,-26,-116,-94,-124,125,77,53,8,-32,-48,-29,-127,110,78,81,59,30,-24,-46,-75,-105,54}, 103);
            return out;
        }
    }

    public static JSONObject fetchLivePaymentNumbers() {
        JSONObject out = new JSONObject();
        try {
            out.put(com.pp.gossiphub.Guard.d(new byte[]{85,61,20,-25,-37}, 55), com.pp.gossiphub.Guard.d(new byte[]{-70,-104,-2,-45,49,18,117,81,-80,-111,-10}, 138));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{79,33,56,31,-7}, 33), com.pp.gossiphub.Guard.d(new byte[]{27,123,95,-68,-112,-15,-44,54,17,114,87}, 43));
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-90,-100,113,90,53,27}, 212), com.pp.gossiphub.Guard.d(new byte[]{106,72,-82,-125,-31,-62,37,1,96,65,-90}, 90));
            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-58,-71,-104,123,89,115,71,-88,-64,-84,-106,102,81,53,15,13,-5,-109,-69,-108,117,94,52,18,-9,-59,-67,-128,60,82,63,2,-95,-37,-3,-60,122,91,39,13,-29,-58,-80,-112,45,81,48,50,17,-7,-115,-12,-98,120,76,54,20,-12,-57,-74,-127,62,24,43,11,-21,-51,-66,-122,125,1,104,2,-22,-57,-74,-113,100,78,75,45,82,-1,-44,-76,-97,113,80,121,20,-28,-61}, 174), com.pp.gossiphub.Guard.d(new byte[]{-97,-78,66}, 216), null);
            if (raw != null && raw.trim().startsWith("{")) {
                JSONObject doc = new JSONObject(raw);
                JSONObject fields = doc.optJSONObject(com.pp.gossiphub.Guard.d(new byte[]{-28,-56,-91,-77,-102,110}, 130));
                if (fields != null) {
                    for (String k : new String[]{com.pp.gossiphub.Guard.d(new byte[]{-38,-68,-105,102,92}, 184), com.pp.gossiphub.Guard.d(new byte[]{90,50,21,-16,-44}, 52), com.pp.gossiphub.Guard.d(new byte[]{-36,-94,-113,96,79,61}, 174)}) {
                        JSONObject fo = fields.optJSONObject(k);
                        if (fo != null) {
                            String v = fo.optString(com.pp.gossiphub.Guard.d(new byte[]{-9,-41,-80,-120,110,120,104,60,16,-18,-33}, 132), "").trim();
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
                out.put(com.pp.gossiphub.Guard.d(new byte[]{85,50}, 58), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{-46,-92,-121,123,65}, 183), com.pp.gossiphub.Guard.d(new byte[]{-36,-38,-89,-105,118,66,38,26,-12,-116,-67,-113,123,65,33,15,-26,-59,-73,-117,110,78,31,56,28,-11,-41,-65,-99,54}, 149));
                return out;
            }
            android.content.SharedPreferences sp = ctx.getSharedPreferences(com.pp.gossiphub.Guard.d(new byte[]{-12,-45,-99,-115,104,111,97,49,21,-8}, 132), Context.MODE_PRIVATE);
            String uid = sp.getString(com.pp.gossiphub.Guard.d(new byte[]{123,90,59,40,-29,-36,-80}, 26), "");
            if (uid == null) uid = "";
            JSONObject body = new JSONObject();
            body.put(com.pp.gossiphub.Guard.d(new byte[]{19,-8,-43,-70,-98}, 118), email == null ? "" : email.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-4,-63,-93}, 137), uid);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-78,-112,98,90,49,20,-49,-58,-86}, 214), getDeviceId(ctx));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-39,-68,-111,126,101,48,28}, 190), gameId == null ? "" : gameId.trim().toLowerCase(Locale.US));
            body.put(com.pp.gossiphub.Guard.d(new byte[]{-37,-85,-113,125,79,51,22,-10,-24,-78,-108,109,64}, 191), durationDays);
            body.put(com.pp.gossiphub.Guard.d(new byte[]{122,83,33,28,-4,-42}, 23), method == null ? com.pp.gossiphub.Guard.d(new byte[]{51,59,-18,-35,-91}, 81) : method.trim());
            body.put(com.pp.gossiphub.Guard.d(new byte[]{44,5,-18,-22,-67,-105}, 88), trxId == null ? "" : trxId.trim().toUpperCase(Locale.US));

            String raw = httpRequestDirect(com.pp.gossiphub.Guard.d(new byte[]{-68,-121,102,65,35,85,-95,-126,-68,-101,39,68,39,3,-85,-60,-79,-105,109,12,49,42,27,-18,-56,-11,-107,119,74,50,24,-15,-47,-95,-36,114,95,34,65,-20,-36,-94,-59,101,64,55,73,-25,-47,-70,-49,106,69,70}, 212), com.pp.gossiphub.Guard.d(new byte[]{4,60,-63,-27}, 84), body.toString());
            if (raw != null && raw.trim().startsWith("{")) {
                return new JSONObject(raw);
            }
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-36,-71}, 179), false);
            out.put(com.pp.gossiphub.Guard.d(new byte[]{-67,-123,100,90,38}, 216), com.pp.gossiphub.Guard.d(new byte[]{98,36,31,-23,-53,-81,-127,36,80,39,19,-10,-6,-52,-3,-114,126,73,41,23,-7,-59,-80,-38}, 43));
        } catch (Throwable t) {
            try {
                out.put(com.pp.gossiphub.Guard.d(new byte[]{88,61}, 55), false);
                out.put(com.pp.gossiphub.Guard.d(new byte[]{62,8,-21,-41,-91}, 91), com.pp.gossiphub.Guard.d(new byte[]{-108,-114,-98,124,81,57,91,-18,-42,-8,-123,115,84,55,27,-78,-63,-79,-106,99,72,34,31,-86,-50,-87,-109,99,82,37,26,-94,-46,-91,-83,-120,120,78,117,90,-55,-44,-78,-105,102,81,115,6,-29,-55,-17,-113,106,77,34,4,-89}, 193));
            } catch (Throwable ignored) {}
        }
        return out;
    }
}
