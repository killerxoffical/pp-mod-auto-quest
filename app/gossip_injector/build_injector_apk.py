import os
import re
import sys
import shutil
import struct
import secrets
import zipfile
import hashlib
import json
import subprocess
import argparse
import urllib.parse
import requests

INJ_DIR = os.path.dirname(os.path.abspath(__file__))
APP_DIR = os.path.dirname(INJ_DIR)
ROOT_DIR = os.path.dirname(APP_DIR)

ANDROID_SDK = r"C:\Users\Rubel\AppData\Local\Android\Sdk"
BUILD_TOOLS = os.path.join(ANDROID_SDK, "build-tools", "34.0.0")
ANDROID_JAR = os.path.join(ANDROID_SDK, "platforms", "android-34", "android.jar")
AAPT2 = os.path.join(BUILD_TOOLS, "aapt2.exe")
D8_JAR = os.path.join(BUILD_TOOLS, "lib", "d8.jar")
APKSIGNER_JAR = os.path.join(BUILD_TOOLS, "lib", "apksigner.jar")
ZIPALIGN = os.path.join(BUILD_TOOLS, "zipalign.exe")


def find_java():
    candidates = [
        r"C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot\bin\java.exe",
    ]
    javac_path = shutil.which("javac")
    if javac_path:
        sibling = os.path.join(os.path.dirname(os.path.abspath(javac_path)), "java.exe")
        if os.path.exists(sibling):
            candidates.insert(0, sibling)
    for c in candidates:
        if os.path.exists(c):
            return c
    return "java"


JAVA_BIN = find_java()
JAVAC_BIN = shutil.which("javac") or os.path.join(os.path.dirname(JAVA_BIN), "javac.exe")
KEYTOOL_BIN = shutil.which("keytool") or os.path.join(os.path.dirname(JAVA_BIN), "keytool.exe")

KEYSTORE_PATH = os.path.join(INJ_DIR, "release.keystore")
KEY_ALIAS = "ghinjector"
KEY_PASS = "ghinj_2026_sec"
PACKAGE_NAME = "com.pp.gossiphub"
ADMIN_PACKAGE_NAME = "com.pp.gossiphub.admin"
VERSION_FILE = os.path.join(INJ_DIR, "version.json")
R2_WORKER_URL = "https://file-uploader.lizanislamlemon.workers.dev"
R2_PUBLIC_URL = "https://pub-4c6b2dbf3a0c4862a8964b1546de6283.r2.dev"
R2_FOLDER = "pp_lhp_apk"
PORTAL_OTA_API = "https://pp-mod-auto-quest.onrender.com/api/admin/lhp/app/update"

SRC_JAVA_DIR = os.path.join(INJ_DIR, "src")
RES_DIR = os.path.join(INJ_DIR, "res")
MANIFEST_PATH = os.path.join(INJ_DIR, "AndroidManifest.xml")
OUT_BUILD_DIR = os.path.join(INJ_DIR, "out_build")

VAULT_TOOL_JAVA = r'''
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
'''


def run_cmd(cmd, capture=False):
    if capture:
        res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, check=True)
        return res.stdout.strip()
    subprocess.run(cmd, check=True)
    return ""


def decode_java_string_literal(raw_inner):
    chars = []
    i = 0
    n = len(raw_inner)
    while i < n:
        ch = raw_inner[i]
        if ch == '\\' and i + 1 < n:
            nxt = raw_inner[i + 1]
            if nxt == 'n':
                chars.append('\n'); i += 2; continue
            if nxt == 'r':
                chars.append('\r'); i += 2; continue
            if nxt == 't':
                chars.append('\t'); i += 2; continue
            if nxt == '\\':
                chars.append('\\'); i += 2; continue
            if nxt == '"':
                chars.append('"'); i += 2; continue
            if nxt == "'":
                chars.append("'"); i += 2; continue
            if nxt == 'u' and i + 5 < n:
                hex_part = raw_inner[i + 2:i + 6]
                try:
                    chars.append(chr(int(hex_part, 16)))
                    i += 6
                    continue
                except ValueError:
                    pass
        chars.append(ch)
        i += 1
    return ''.join(chars)


def encode_string_call(plaintext):
    b = plaintext.encode('utf-8')
    key = secrets.randbelow(200) + 17
    enc = []
    for idx, x in enumerate(b):
        val = x ^ ((key + idx * 31) & 0xff)
        signed = val - 256 if val >= 128 else val
        enc.append(str(signed))
    return f"com.pp.gossiphub.Guard.d(new byte[]{{{','.join(enc)}}}, {key})"


def encrypt_java_source_strings(src_text):
    out = []
    i = 0
    n = len(src_text)
    in_annotation_parens = 0
    expect_annotation_parens = False
    last_word = ""
    encrypted_count = 0

    while i < n:
        ch = src_text[i]
        if ch == '/' and i + 1 < n and src_text[i + 1] == '/':
            end = src_text.find('\n', i)
            if end == -1:
                out.append(src_text[i:])
                break
            out.append(src_text[i:end + 1])
            i = end + 1
            continue
        if ch == '/' and i + 1 < n and src_text[i + 1] == '*':
            end = src_text.find('*/', i + 2)
            if end == -1:
                out.append(src_text[i:])
                break
            out.append(src_text[i:end + 2])
            i = end + 2
            continue
        if ch == "'":
            j = i + 1
            while j < n:
                if src_text[j] == '\\':
                    j += 2; continue
                if src_text[j] == "'":
                    j += 1; break
                j += 1
            out.append(src_text[i:j])
            i = j
            continue
        if ch == '@':
            j = i + 1
            while j < n and (src_text[j].isalnum() or src_text[j] in '._'):
                j += 1
            out.append(src_text[i:j])
            i = j
            expect_annotation_parens = True
            last_word = ""
            continue
        if expect_annotation_parens:
            if ch in ' \t\r\n':
                out.append(ch); i += 1; continue
            elif ch == '(':
                in_annotation_parens = 1; expect_annotation_parens = False; out.append(ch); i += 1; continue
            else:
                expect_annotation_parens = False
        if in_annotation_parens > 0:
            if ch == '"':
                j = i + 1
                while j < n:
                    if src_text[j] == '\\':
                        j += 2; continue
                    if src_text[j] == '"':
                        j += 1; break
                    j += 1
                out.append(src_text[i:j]); i = j; continue
            if ch == '(':
                in_annotation_parens += 1
            elif ch == ')':
                in_annotation_parens -= 1
            out.append(ch); i += 1; continue
        if ch.isalpha() or ch == '_':
            j = i + 1
            while j < n and (src_text[j].isalnum() or src_text[j] == '_'):
                j += 1
            last_word = src_text[i:j]
            out.append(last_word)
            i = j
            continue
        if ch == '"':
            j = i + 1
            while j < n:
                if src_text[j] == '\\':
                    j += 2; continue
                if src_text[j] == '"':
                    break
                j += 1
            raw_inner = src_text[i + 1:j]
            decoded = decode_java_string_literal(raw_inner)
            if len(decoded) >= 2 and last_word != "case":
                out.append(encode_string_call(decoded))
                encrypted_count += 1
            else:
                out.append(src_text[i:j + 1])
            i = j + 1
            last_word = ""
            continue
        if not ch.isspace():
            last_word = ""
        out.append(ch)
        i += 1
    return ''.join(out), encrypted_count


def xor_mask_bytes(raw_bytes, mask_byte):
    arr = []
    for idx, b in enumerate(raw_bytes):
        val = b ^ ((mask_byte + idx * 7) & 0xff)
        signed = val - 256 if val >= 128 else val
        arr.append(str(signed))
    return "new byte[]{" + ",".join(arr) + "}"


def inject_guard_constants(guard_path, cert_sha_bytes, manifest_sha_bytes, arsc_sha_bytes, pepper_bytes, admin_mode=False, pkg_name=PACKAGE_NAME):
    with open(guard_path, "r", encoding="utf-8") as f:
        src = f.read()
    mask_byte = secrets.randbelow(200) + 17
    signed_mask = mask_byte - 256 if mask_byte >= 128 else mask_byte
    replacements = [
        (r"private static final byte XOR_MASK\s*=\s*[^;]+;",
         f"private static final byte XOR_MASK = (byte) {signed_mask};"),
        (r"private static final byte\[\] ENC_CERT_SHA256\s*=\s*new byte\[\]\s*\{[^}]+\};",
         f"private static final byte[] ENC_CERT_SHA256 = {xor_mask_bytes(cert_sha_bytes, mask_byte)};"),
        (r"private static final byte\[\] ENC_MANIFEST_SHA256\s*=\s*new byte\[\]\s*\{[^}]+\};",
         f"private static final byte[] ENC_MANIFEST_SHA256 = {xor_mask_bytes(manifest_sha_bytes, mask_byte)};"),
        (r"private static final byte\[\] ENC_ARSC_SHA256\s*=\s*new byte\[\]\s*\{[^}]+\};",
         f"private static final byte[] ENC_ARSC_SHA256 = {xor_mask_bytes(arsc_sha_bytes, mask_byte)};"),
        (r"private static final byte\[\] ENC_EXPECTED_PKG\s*=\s*new byte\[\]\s*\{[^}]+\};",
         f"private static final byte[] ENC_EXPECTED_PKG = {xor_mask_bytes(pkg_name.encode('utf-8'), mask_byte)};"),
        (r"private static final byte\[\] ENC_VAULT_PEPPER\s*=\s*new byte\[\]\s*\{[^}]+\};",
         f"private static final byte[] ENC_VAULT_PEPPER = {xor_mask_bytes(pepper_bytes, mask_byte)};"),
        (r"private static final int ADMIN_MODE_FLAG\s*=\s*[^;]+;",
         f"private static final int ADMIN_MODE_FLAG = {1 if admin_mode else 0};"),
    ]
    for pat, repl in replacements:
        src, n = re.subn(pat, repl, src, count=1)
        if n != 1:
            raise RuntimeError(f"Failed to inject Guard constant pattern: {pat}")
    with open(guard_path, "w", encoding="utf-8") as f:
        f.write(src)


def ensure_keystore():
    if os.path.exists(KEYSTORE_PATH):
        return
    print(">>> Generating release keystore for GH Injector...")
    run_cmd([
        KEYTOOL_BIN, "-genkeypair", "-v",
        "-keystore", KEYSTORE_PATH,
        "-storepass", KEY_PASS,
        "-keypass", KEY_PASS,
        "-alias", KEY_ALIAS,
        "-keyalg", "RSA", "-keysize", "2048",
        "-validity", "10000",
        "-dname", "CN=GHHub, OU=Mobile, O=PPLabs, C=US"
    ])


def load_or_update_version(bump=False, set_ver=None):
    info = {"version_code": 1, "version_name": "1.0", "build_id": "", "r2_url": ""}
    if os.path.exists(VERSION_FILE):
        try:
            with open(VERSION_FILE, "r", encoding="utf-8") as f:
                raw = json.load(f)
                if isinstance(raw, dict):
                    info.update(raw)
        except Exception:
            pass
    v_code = max(1, int(info.get("version_code", 1) or 1))
    v_name = str(info.get("version_name") or "1.0").strip().lstrip("vV")
    if set_ver:
        v_name = str(set_ver).strip().lstrip("vV")
        v_code = v_code + 1
    elif bump:
        v_code += 1
        parts = v_name.split(".")
        if len(parts) >= 2 and parts[-1].isdigit():
            parts[-1] = str(int(parts[-1]) + 1)
            v_name = ".".join(parts)
        else:
            v_name = f"{v_name}.1"
    info["version_code"] = v_code
    info["version_name"] = v_name
    return info


def apply_manifest_version(v_code, v_name):
    with open(MANIFEST_PATH, "r", encoding="utf-8") as f:
        xml = f.read()
    xml = re.sub(r'android:versionCode="\d+"', f'android:versionCode="{v_code}"', xml, count=1)
    xml = re.sub(r'android:versionName="[^"]+"', f'android:versionName="{v_name}"', xml, count=1)
    with open(MANIFEST_PATH, "w", encoding="utf-8") as f:
        f.write(xml)


def upload_apk_to_r2(apk_path, v_name, v_code, build_id, prefix="PP_LHP_V1"):
    headers_ua = {"User-Agent": "PPLHP-Builder/1.0"}
    # 1. Ensure R2 folder exists in config
    try:
        cfg_res = requests.get(f"{R2_WORKER_URL}/config", headers=headers_ua, timeout=12)
        if cfg_res.status_code == 200:
            cfg = cfg_res.json()
            folders = cfg.get("folders") if isinstance(cfg.get("folders"), list) else []
            if not any(isinstance(f, dict) and f.get("path") == R2_FOLDER for f in folders):
                folders.append({"path": R2_FOLDER, "pinned": True})
                cfg["folders"] = folders
                requests.post(f"{R2_WORKER_URL}/config", json=cfg, headers=headers_ua, timeout=12)
    except Exception as e:
        print(f"[!] R2 folder registration warning: {e}")

    # 2. Upload APK to dedicated R2 folder
    safe_ver = re.sub(r"[^0-9A-Za-z._-]", "", str(v_name))
    filename = f"{prefix}_v{safe_ver}_b{v_code}_{build_id}.apk"
    up_url = f"{R2_WORKER_URL}/upload?filename={urllib.parse.quote(filename)}"
    raw_bytes = open(apk_path, "rb").read()
    resp = requests.put(
        up_url,
        data=raw_bytes,
        headers={
            "X-Folder": R2_FOLDER,
            "Content-Type": "application/vnd.android.package-archive",
            "User-Agent": "PPLHP-Builder/1.0",
        },
        timeout=60,
    )
    if resp.status_code < 200 or resp.status_code >= 300:
        raise RuntimeError(f"R2 upload failed ({resp.status_code}): {resp.text[:200]}")
    r2_public = f"{R2_PUBLIC_URL}/{R2_FOLDER}/{filename}"
    print(f">>> [R2 UPLOAD OK] Folder: {R2_FOLDER} | URL: {r2_public}")
    return r2_public


def push_ota_to_portal(v_name, v_code, build_id, r2_url, notes=""):
    payload = {
        "latest_version_name": str(v_name),
        "latest_version_code": int(v_code),
        "min_required_version_code": int(v_code),
        "latest_build_id": str(build_id),
        "download_url": str(r2_url),
        "release_notes": notes or f"PP LHP V1 v{v_name} (Build #{build_id}) • Security & Game Update",
        "is_force_update": True,
        "maintenance_mode": False,
    }
    resp = requests.post(
        PORTAL_OTA_API,
        json=payload,
        headers={"User-Agent": "PPLHP-Builder/1.0"},
        timeout=20,
    )
    res = resp.json()
    if not res.get("ok"):
        raise RuntimeError(f"OTA push failed: {res}")
    print(f">>> [PORTAL OTA PUSHED] v{v_name} (b{v_code}, id={build_id})")


def build(bump=False, set_ver=None, upload_r2=False, push_ota=False, notes="", admin_mode=False):
    ver_info = load_or_update_version(bump=bump, set_ver=set_ver)
    v_code = ver_info["version_code"]
    v_name = ver_info["version_name"]
    build_id = secrets.token_hex(6).upper()
    ver_info["build_id"] = build_id
    apply_manifest_version(v_code, v_name)

    target_pkg = ADMIN_PACKAGE_NAME if admin_mode else PACKAGE_NAME

    print("================================================================")
    tag = "ADMIN UNLOCKED" if admin_mode else "PROTECTED BUILD"
    app_label = "PP LHP Admin" if admin_mode else "PP LHP V1"
    print(f">>> {tag}: {app_label} v{v_name} (Build {v_code} | ID {build_id} | Pkg {target_pkg})")
    print("================================================================")
    ensure_keystore()

    if os.path.exists(OUT_BUILD_DIR):
        shutil.rmtree(OUT_BUILD_DIR)
    os.makedirs(OUT_BUILD_DIR, exist_ok=True)

    # Prepare build-scoped manifest and resources (allows separate Admin packageId & app label)
    build_manifest = os.path.join(OUT_BUILD_DIR, "AndroidManifest.xml")
    build_res = os.path.join(OUT_BUILD_DIR, "res")
    shutil.copytree(RES_DIR, build_res)
    with open(MANIFEST_PATH, "r", encoding="utf-8") as mf:
        m_xml = mf.read()
    if admin_mode:
        m_xml = m_xml.replace(f'package="{PACKAGE_NAME}"', f'package="{target_pkg}"', 1)
        m_xml = m_xml.replace(f'android:authorities="{PACKAGE_NAME}.provider"', f'android:authorities="{target_pkg}.provider"', 1)
        strings_xml_path = os.path.join(build_res, "values", "strings.xml")
        if os.path.exists(strings_xml_path):
            with open(strings_xml_path, "r", encoding="utf-8") as sf:
                s_xml = sf.read()
            s_xml = re.sub(r'(<string name="app_name">)[^<]+(</string>)', rf'\1{app_label}\2', s_xml, count=1)
            with open(strings_xml_path, "w", encoding="utf-8") as sf:
                sf.write(s_xml)
    with open(build_manifest, "w", encoding="utf-8") as mf:
        mf.write(m_xml)

    # 1. Compile VaultTool & Extract certificate SHA-256
    tool_dir = os.path.join(OUT_BUILD_DIR, "vault_tool")
    os.makedirs(tool_dir, exist_ok=True)
    with open(os.path.join(tool_dir, "VaultTool.java"), "w", encoding="utf-8") as f:
        f.write(VAULT_TOOL_JAVA)
    run_cmd([JAVAC_BIN, "-d", tool_dir, os.path.join(tool_dir, "VaultTool.java")])
    cert_sha_hex = run_cmd([JAVA_BIN, "-cp", tool_dir, "VaultTool", "cert-sha256", KEYSTORE_PATH, KEY_ALIAS, KEY_PASS], capture=True)
    cert_sha_bytes = bytes.fromhex(cert_sha_hex)
    print(f">>> [Layer 5] Cert SHA-256: {cert_sha_hex[:16]}...{cert_sha_hex[-12:]}")

    # 2. AAPT2 Compile + Link + Resource Confusion
    print(">>> [Layer 4] AAPT2 Resource Confusion...")
    res_zip = os.path.join(OUT_BUILD_DIR, "res.zip")
    gen_r = os.path.join(OUT_BUILD_DIR, "gen_r")
    os.makedirs(gen_r, exist_ok=True)
    linked_apk = os.path.join(OUT_BUILD_DIR, "linked.apk")
    optimized_apk = os.path.join(OUT_BUILD_DIR, "optimized.apk")
    run_cmd([AAPT2, "compile", "--dir", build_res, "-o", res_zip])
    run_cmd([
        AAPT2, "link",
        "--manifest", build_manifest,
        "--custom-package", PACKAGE_NAME,
        "-I", ANDROID_JAR,
        "--java", gen_r,
        "-o", linked_apk,
        res_zip
    ])
    run_cmd([
        AAPT2, "optimize",
        "--shorten-resource-paths",
        "--collapse-resource-names",
        "-o", optimized_apk,
        linked_apk
    ])

    # 2b. Layer 1 & 6: Extract exact Manifest + ARSC hashes & build triple-bound AES-256-CBC + HMAC-SHA256 vault
    with zipfile.ZipFile(optimized_apk, "r") as zf:
        manifest_sha_bytes = hashlib.sha256(zf.read("AndroidManifest.xml")).digest()
        arsc_sha_bytes = hashlib.sha256(zf.read("resources.arsc")).digest()
    manifest_sha_hex = manifest_sha_bytes.hex()
    arsc_sha_hex = arsc_sha_bytes.hex()
    pepper_bytes = secrets.token_bytes(24)
    pepper_hex = pepper_bytes.hex()

    src_vault = os.path.join(OUT_BUILD_DIR, "src_vault")
    os.makedirs(src_vault, exist_ok=True)
    vault_cfg = {
        "fb_auth": "https://identitytoolkit.googleapis.com/v1",
        "fb_tok": "https://securetoken.googleapis.com/v1/token",
        "fb_key": "AIzaSyCq3GEWdNgutOvq7VSUJ9YaP7oknXY35_Q",
        "fb_db": "https://yt-auto-upload5-default-rtdb.firebaseio.com/pp_lhp",
        "build_id": build_id,
        "r2_pub": R2_PUBLIC_URL
    }
    with open(os.path.join(src_vault, "config.json"), "w", encoding="utf-8") as f:
        json.dump(vault_cfg, f, separators=(",", ":"))
    v_dat_path = os.path.join(OUT_BUILD_DIR, "v.dat")
    vault_out = run_cmd([
        JAVA_BIN, "-cp", tool_dir, "VaultTool", "encrypt-dir",
        src_vault, v_dat_path, cert_sha_hex, manifest_sha_hex, arsc_sha_hex, target_pkg, pepper_hex
    ], capture=True)
    print(f">>> [Layer 1 & 6] Triple-Bound Vault -> {vault_out}")

    # 3. Copy & Encrypt Java Sources
    print(">>> [Layer 2] Encrypting ALL Java string literals...")
    obf_src = os.path.join(OUT_BUILD_DIR, "src_obf")
    shutil.copytree(SRC_JAVA_DIR, obf_src)
    inject_guard_constants(
        os.path.join(obf_src, "com", "pp", "gossiphub", "Guard.java"),
        cert_sha_bytes, manifest_sha_bytes, arsc_sha_bytes, pepper_bytes, admin_mode=admin_mode, pkg_name=target_pkg
    )

    total_enc = 0
    java_files = []
    for root, _, files in os.walk(obf_src):
        for fn in files:
            if fn.endswith(".java"):
                fp = os.path.join(root, fn)
                with open(fp, "r", encoding="utf-8") as f:
                    src = f.read()
                enc_src, cnt = encrypt_java_source_strings(src)
                with open(fp, "w", encoding="utf-8") as f:
                    f.write(enc_src)
                total_enc += cnt
                java_files.append(fp)
    for root, _, files in os.walk(gen_r):
        for fn in files:
            if fn.endswith(".java"):
                java_files.append(os.path.join(root, fn))
    print(f">>> Encrypted {total_enc} Java string literals!")

    # 4. Compile Java 8 bytecode (-g:none)
    print(">>> Compiling stripped Java 8 bytecode (-g:none)...")
    cls_dir = os.path.join(OUT_BUILD_DIR, "classes")
    os.makedirs(cls_dir, exist_ok=True)
    run_cmd([JAVAC_BIN, "--release", "8", "-g:none", "-cp", ANDROID_JAR, "-d", cls_dir] + java_files)

    # 5. Package jar & run R8 full obfuscation
    print(">>> [Layer 3] Running R8 aggressive shrinking & obfuscation...")
    in_jar = os.path.join(OUT_BUILD_DIR, "in.jar")
    with zipfile.ZipFile(in_jar, "w", zipfile.ZIP_DEFLATED) as zf:
        for root, _, files in os.walk(cls_dir):
            for fn in files:
                if fn.endswith(".class"):
                    full = os.path.join(root, fn)
                    zf.write(full, os.path.relpath(full, cls_dir).replace("\\", "/"))

    r8_rules = os.path.join(OUT_BUILD_DIR, "r8.pro")
    with open(r8_rules, "w", encoding="utf-8") as rf:
        rf.write(
            "-keep public class com.pp.gossiphub.MainActivity { *; }\n"
            "-keep public class com.pp.gossiphub.OverlayService { *; }\n"
            "-keep public class com.pp.gossiphub.GenericFileProvider { *; }\n"
            "-keep,allowobfuscation class com.pp.gossiphub.RootMemWorker\n"
            "-keepclassmembers class com.pp.gossiphub.RootMemWorker {\n"
            "    public static void main(java.lang.String[]);\n"
            "}\n"
            "-allowaccessmodification\n"
            "-repackageclasses 'p'\n"
            "-dontwarn **\n"
        )

    dex_out = os.path.join(OUT_BUILD_DIR, "dex")
    os.makedirs(dex_out, exist_ok=True)
    run_cmd([
        JAVA_BIN, "-cp", D8_JAR, "com.android.tools.r8.R8",
        "--release",
        "--min-api", "24",
        "--lib", ANDROID_JAR,
        "--pg-conf", r8_rules,
        "--output", dex_out,
        in_jar
    ])
    dex_path = os.path.join(dex_out, "classes.dex")
    print(f">>> R8 Obfuscated classes.dex: {os.path.getsize(dex_path)} bytes")

    # 6. Merge optimized resources + classes.dex -> zipalign -> apksigner
    apk_name = "PP_LHP_ADMIN.apk" if admin_mode else "PP_LHP_V1.apk"
    merged_apk = os.path.join(OUT_BUILD_DIR, "merged.apk")
    aligned_apk = os.path.join(OUT_BUILD_DIR, "aligned.apk")
    final_apk = os.path.join(INJ_DIR, apk_name)

    with zipfile.ZipFile(optimized_apk, "r") as zin, zipfile.ZipFile(merged_apk, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            if item.filename == "classes.dex":
                continue
            data = zin.read(item.filename)
            zi = zipfile.ZipInfo(item.filename)
            if item.filename == "resources.arsc":
                zi.compress_type = zipfile.ZIP_STORED
            else:
                zi.compress_type = zipfile.ZIP_DEFLATED
            zout.writestr(zi, data)
        zout.write(dex_path, "classes.dex", compress_type=zipfile.ZIP_DEFLATED)
        zout.write(v_dat_path, "assets/v.dat", compress_type=zipfile.ZIP_STORED)

    run_cmd([ZIPALIGN, "-f", "4", merged_apk, aligned_apk])
    run_cmd([
        JAVA_BIN, "-jar", APKSIGNER_JAR, "sign",
        "--ks", KEYSTORE_PATH,
        "--ks-key-alias", KEY_ALIAS,
        "--ks-pass", f"pass:{KEY_PASS}",
        "--key-pass", f"pass:{KEY_PASS}",
        "--v1-signing-enabled", "true",
        "--v2-signing-enabled", "true",
        "--v3-signing-enabled", "true",
        "--out", final_apk,
        aligned_apk
    ])
    run_cmd([JAVA_BIN, "-jar", APKSIGNER_JAR, "verify", final_apk])

    # 7. Layer 8 Vault Verification & Penetration Audit on built APK
    ver_out = run_cmd([
        JAVA_BIN, "-cp", tool_dir, "VaultTool", "verify-apk",
        final_apk, src_vault, target_pkg, pepper_hex
    ], capture=True)
    print(f">>> [Layer 8] Self-Test -> {ver_out}")

    dex_bytes = open(dex_path, "rb").read()
    forbidden = [
        b"com.mergegames", b"gossipharbor", b"com.rocket.hit", b"rockethit", b"OFGAMES_",
        b"RayGaming", b"ChaosCruiser", b"chaoscruiser", b"mysterytag", b"cryptominer", b"RootMemWorker",
        b"/proc/", b"app_process", b"frida", b"XposedBridge", b"libil2cpp",
        b"onrender.com", b"workers.dev", b"r2.dev", b"/download/", b"/api/lhp", b"http://", b"https://"
    ]
    leaked = [pat.decode() for pat in forbidden if pat in dex_bytes]
    if leaked:
        raise RuntimeError(f"PENETRATION AUDIT FAILED! Leaked strings in classes.dex: {leaked}")

    with zipfile.ZipFile(final_apk, "r") as zf:
        entries = [n for n in zf.namelist() if not n.startswith("META-INF/")]
        res_entries = [n for n in entries if n.startswith("res/")]
        asset_entries = [n for n in entries if n.startswith("assets/")]
        if asset_entries != ["assets/v.dat"]:
            raise RuntimeError(f"PENETRATION AUDIT FAILED! Unexpected assets: {asset_entries}")
        print(f">>> [8-LAYER PENETRATION AUDIT PASSED]:")
        print(f"    - APK size     : {os.path.getsize(final_apk)} bytes")
        print(f"    - classes.dex  : {len(dex_bytes)} bytes | 0 leaked sensitive strings!")
        print(f"    - assets       : {asset_entries} (AES-256-CBC + HMAC-SHA256 triple-bound)")
        print(f"    - res entries  : {res_entries}")
        print(f"    - Output APK   : {final_apk}")

    root_copy = os.path.join(ROOT_DIR, apk_name)
    shutil.copy2(final_apk, root_copy)
    print(f"    - Root copy    : {root_copy}")

    if upload_r2:
        r2_url = upload_apk_to_r2(final_apk, v_name, v_code, build_id, prefix=("PP_LHP_ADMIN" if admin_mode else "PP_LHP_V1"))
        ver_info["r2_url"] = r2_url
        if push_ota and not admin_mode:
            push_ota_to_portal(v_name, v_code, build_id, r2_url, notes=notes)

    if not admin_mode:
        with open(VERSION_FILE, "w", encoding="utf-8") as vf:
            json.dump(ver_info, vf, indent=2)
    print(f"    - Version Info : v{v_name} (code={v_code}, build_id={build_id}, admin={admin_mode})")


if __name__ == "__main__":
    ap = argparse.ArgumentParser(description="Build protected PP_LHP_V1.apk or PP_LHP_ADMIN.apk")
    ap.add_argument("--bump", action="store_true", help="Bump minor version (v1.0 -> v1.1 -> v1.2)")
    ap.add_argument("--set-version", default=None, help="Set explicit version name (e.g. 1.2)")
    ap.add_argument("--upload-r2", action="store_true", help="Upload built APK directly to Cloudflare R2")
    ap.add_argument("--push-ota", action="store_true", help="Push R2 URL + build_id + version to Server Portal OTA")
    ap.add_argument("--admin", action="store_true", help="Build unlocked Admin APK (no login, no license required)")
    ap.add_argument("--notes", default="", help="Release notes for OTA update")
    args = ap.parse_args()
    build(bump=args.bump, set_ver=args.set_version, upload_r2=args.upload_r2, push_ota=args.push_ota, notes=args.notes, admin_mode=args.admin)
