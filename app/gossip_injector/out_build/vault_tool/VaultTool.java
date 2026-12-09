
import java.io.*;
import java.security.*;
import java.security.cert.Certificate;
import java.util.*;
import java.util.jar.*;
import java.util.zip.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public class VaultTool {
    private static final int MAGIC = 0x50505156; // "PPQV"

    private static byte[] hexToBytes(String hex) {
        hex = hex.replace(":", "").trim();
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static String bytesToHex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x & 0xff));
        return sb.toString();
    }

    private static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[32768];
        int n;
        while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
        return bos.toByteArray();
    }

    private static boolean shouldGzip(String name) {
        String l = name.toLowerCase(Locale.US);
        return l.endsWith(".json") || l.endsWith(".txt") || l.endsWith(".xml");
    }

    private static byte[] deriveAesKey(byte[] certSha, byte[] manifestSha, byte[] arscSha, String pkg, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(certSha);
        md.update((byte) '|');
        md.update(manifestSha);
        md.update((byte) '|');
        md.update(arscSha);
        md.update((byte) '|');
        md.update(pkg.getBytes("UTF-8"));
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    private static byte[] deriveHmacKey(byte[] certSha, byte[] manifestSha, byte[] arscSha, byte[] pepper) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update("MAC|".getBytes("UTF-8"));
        md.update(certSha);
        md.update((byte) '|');
        md.update(manifestSha);
        md.update((byte) '|');
        md.update(arscSha);
        md.update((byte) '|');
        md.update(pepper);
        return md.digest();
    }

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        if ("cert-sha256".equals(mode)) {
            KeyStore ks = KeyStore.getInstance("JKS");
            try (FileInputStream fis = new FileInputStream(args[1])) {
                ks.load(fis, args[3].toCharArray());
            }
            Certificate cert = ks.getCertificate(args[2]);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            System.out.println(bytesToHex(md.digest(cert.getEncoded())));
            return;
        }

        if ("encrypt-dir".equals(mode)) {
            File srcDir = new File(args[1]);
            File outFile = new File(args[2]);
            byte[] certSha = hexToBytes(args[3]);
            byte[] manifestSha = hexToBytes(args[4]);
            byte[] arscSha = hexToBytes(args[5]);
            String pkg = args[6];
            byte[] pepper = hexToBytes(args[7]);

            File[] files = srcDir.listFiles();
            if (files == null || files.length == 0) throw new RuntimeException("src_vault is empty!");
            Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));

            List<File> regularFiles = new ArrayList<>();
            for (File f : files) if (f.isFile()) regularFiles.add(f);

            ByteArrayOutputStream bundleBos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(bundleBos);
            dos.writeInt(MAGIC);
            dos.writeInt(regularFiles.size());

            long totalRaw = 0;
            for (File f : regularFiles) {
                byte[] raw;
                try (FileInputStream fis = new FileInputStream(f)) { raw = readAll(fis); }
                totalRaw += raw.length;
                String key = f.getName().toLowerCase(Locale.US);
                byte[] keyBytes = key.getBytes("UTF-8");
                boolean gz = shouldGzip(key);
                byte[] payload = raw;
                if (gz) {
                    ByteArrayOutputStream gzBos = new ByteArrayOutputStream();
                    try (GZIPOutputStream gos = new GZIPOutputStream(gzBos)) { gos.write(raw); }
                    payload = gzBos.toByteArray();
                }
                dos.writeShort(keyBytes.length);
                dos.write(keyBytes);
                dos.writeByte(gz ? 1 : 0);
                dos.writeInt(payload.length);
                dos.write(payload);
            }
            dos.flush();
            byte[] plainBundle = bundleBos.toByteArray();

            byte[] iv = new byte[16];
            new SecureRandom().nextBytes(iv);

            byte[] aesKey = deriveAesKey(certSha, manifestSha, arscSha, pkg, pepper);
            byte[] hmacKey = deriveHmacKey(certSha, manifestSha, arscSha, pepper);

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aesKey, "AES"), new IvParameterSpec(iv));
            byte[] cipherBytes = cipher.doFinal(plainBundle);

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
            mac.update(iv);
            mac.update(cipherBytes);
            byte[] tag = mac.doFinal();

            outFile.getParentFile().mkdirs();
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                fos.write(iv);
                fos.write(tag);
                fos.write(cipherBytes);
            }
            System.out.println("VAULT_OK:files=" + regularFiles.size() + ":raw=" + totalRaw + ":enc=" + (48 + cipherBytes.length));
            return;
        }

        if ("verify-apk".equals(mode)) {
            String apkPath = args[1];
            File srcDir = new File(args[2]);
            String pkg = args[3];
            byte[] pepper = hexToBytes(args[4]);

            try (JarFile jf = new JarFile(apkPath, true)) {
                JarEntry manifest = jf.getJarEntry("AndroidManifest.xml");
                JarEntry arsc = jf.getJarEntry("resources.arsc");
                if (manifest == null || arsc == null) throw new RuntimeException("Missing manifest/arsc");

                byte[] manifestBytes;
                try (InputStream is = jf.getInputStream(manifest)) { manifestBytes = readAll(is); }
                byte[] liveManifestSha = MessageDigest.getInstance("SHA-256").digest(manifestBytes);

                Certificate[] certs = manifest.getCertificates();
                if (certs == null || certs.length == 0) throw new RuntimeException("No JarFile certificates!");
                byte[] liveCertSha = MessageDigest.getInstance("SHA-256").digest(certs[0].getEncoded());

                byte[] arscBytes;
                try (InputStream is = jf.getInputStream(arsc)) { arscBytes = readAll(is); }
                byte[] liveArscSha = MessageDigest.getInstance("SHA-256").digest(arscBytes);

                JarEntry vaultEntry = jf.getJarEntry("assets/v.dat");
                if (vaultEntry == null) throw new RuntimeException("Missing assets/v.dat!");
                byte[] blob;
                try (InputStream is = jf.getInputStream(vaultEntry)) { blob = readAll(is); }

                byte[] iv = Arrays.copyOfRange(blob, 0, 16);
                byte[] storedMac = Arrays.copyOfRange(blob, 16, 48);
                byte[] cipherBytes = Arrays.copyOfRange(blob, 48, blob.length);

                byte[] aesKey = deriveAesKey(liveCertSha, liveManifestSha, liveArscSha, pkg, pepper);
                byte[] hmacKey = deriveHmacKey(liveCertSha, liveManifestSha, liveArscSha, pepper);

                Mac mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
                mac.update(iv);
                mac.update(cipherBytes);
                byte[] calcMac = mac.doFinal();
                if (!Arrays.equals(storedMac, calcMac)) throw new RuntimeException("HMAC mismatch!");

                Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, "AES"), new IvParameterSpec(iv));
                byte[] plainBundle = cipher.doFinal(cipherBytes);

                DataInputStream dis = new DataInputStream(new ByteArrayInputStream(plainBundle));
                if (dis.readInt() != MAGIC) throw new RuntimeException("Bad vault magic!");
                int count = dis.readInt();

                Map<String, byte[]> decrypted = new HashMap<>();
                for (int i = 0; i < count; i++) {
                    int nLen = dis.readUnsignedShort();
                    byte[] nBytes = new byte[nLen];
                    dis.readFully(nBytes);
                    String name = new String(nBytes, "UTF-8");
                    byte isGz = dis.readByte();
                    int pLen = dis.readInt();
                    byte[] payload = new byte[pLen];
                    dis.readFully(payload);
                    if (isGz == 1) {
                        try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(payload))) {
                            payload = readAll(gis);
                        }
                    }
                    decrypted.put(name, payload);
                }

                int checked = 0;
                for (File f : srcDir.listFiles()) {
                    if (!f.isFile()) continue;
                    byte[] expected;
                    try (FileInputStream fis = new FileInputStream(f)) { expected = readAll(fis); }
                    byte[] actual = decrypted.get(f.getName().toLowerCase(Locale.US));
                    if (actual == null || !Arrays.equals(expected, actual)) {
                        throw new RuntimeException("Mismatch for " + f.getName());
                    }
                    checked++;
                }
                System.out.println("VERIFY_OK:cert=" + bytesToHex(liveCertSha).substring(0, 12)
                        + ":manifest=" + bytesToHex(liveManifestSha).substring(0, 12)
                        + ":arsc=" + bytesToHex(liveArscSha).substring(0, 12)
                        + ":files=" + checked);
            }
        }
    }
}
