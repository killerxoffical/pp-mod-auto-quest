package com.pp.gossiphub;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public final class ApkUpdateTask {
    private static volatile boolean downloading = false;

    public static void startDownloadAndInstall(final Activity act, final String urlStr,
            final ProgressBar bar, final TextView statusTv, final Button actionBtn) {
        if (act == null || downloading) return;
        if (urlStr == null || urlStr.trim().isEmpty()) {
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{109,45,20,-32,-52,-42,-70,-35,120,84,45,23,-12,-40,-73,-111,52,95,59,31,-5,-127}, 36));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{18,26,-29,-35,-66,-98,113,75,39,3,-21,-123,-28,-57}, 86));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-22,-89,-119,104,64,39,23,-21,-49,-89,-1,-118,114,28,40,31,-21,-50,-78,-124,59,26,125}, 169));

        new Thread(() -> {
            InputStream in = null;
            FileOutputStream out = null;
            HttpURLConnection conn = null;
            try {
                URL url = new URL(urlStr.trim());
                int status = 0;
                for (int hop = 0; hop < 6; hop++) {
                    conn = (HttpURLConnection) url.openConnection(java.net.Proxy.NO_PROXY);
                    conn.setInstanceFollowRedirects(true);
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(30000);
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{20,23,-16,-41,-95,-124,34,107,35,15,-28,-50,-96,-122,96}, 85), com.pp.gossiphub.Guard.d(new byte[]{57,11,-21,-61,-72,-126,126,80}, 80));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{73,72,63,11,-75,-10,-79,-112,122,71}, 28), com.pp.gossiphub.Guard.d(new byte[]{-52,-21,-106,-79,72,26,3,5,-16,-46,-90,-108,98,0,127,67,-68}, 156));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{-12,-72,-107,116,64,58,29,-1}, 184));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{100,31,62,-39,-120}, 44) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{58,-39,-9,-117,-82,85,123,22,18,-27,-63,-53,-69,-45,125,75,49}, 106));
                if (outApk.exists()) outApk.delete();

                in = conn.getInputStream();
                out = new FileOutputStream(outApk);
                byte[] buf = new byte[16384];
                long got = 0;
                int n;
                boolean checkedSig = false;
                while ((n = in.read(buf)) != -1) {
                    if (!checkedSig && n >= 2) {
                        checkedSig = true;
                        if (buf[0] != 0x50 || buf[1] != 0x4B) {
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-14,-76,-113,121,91,63,17,-76,-14,-126,-70,48,73,39,1,-23,-117,-72,-116,107,66,47,19,-31,-57,-20}, 187));
                        }
                    }
                    out.write(buf, 0, n);
                    got += n;
                    final long fGot = got;
                    final int pct = total > 0 ? (int) Math.min(99, (got * 100L) / total) : -1;
                    act.runOnUiThread(() -> {
                        if (bar != null) {
                            if (pct >= 0) {
                                bar.setIndeterminate(false);
                                bar.setProgress(pct);
                            }
                        }
                        if (statusTv != null) {
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{61,119,25}, 29);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{-23,-93,-100,100,69,39,6,-30,-52,-86,-124,44,15,110,127}, 173) + pct + com.pp.gossiphub.Guard.d(new byte[]{-97,-7,-48}, 186) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{57,-13,-52,-76,-107,119,86,50,28,-6,-44,-4,-33,62,15}, 125) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{85,85,57,22,-11,-57,-70,-112,96,86,114,21,-1,-40,-96,-127,99,74,46,73,-96}, 28) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-82,-49,-75,-97,111,90,97,73}, 142));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-27,-109,-87,33,65,77,61,21,-11,-51,-65,-39,113,89,32,20,-8,-38,-74,-33,48,122,61,8,-84,-24,-91,-103,113,7,19,55,-56,-125,-28,-63,105,113,77,41,29,-9,-42,-7,-114,126,87,117,22,-31,-35,-90,-125,106,92,99}, 164));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{28,11,-1,-38,-82,-104,41,105,23,45,-91,-51,-80,-62,110,76,91,59,15,-68,-109,-72}, 79) + archVer + com.pp.gossiphub.Guard.d(new byte[]{-113,-14,-51,101,69,57,29,-23,-53,-86,-128,96,3,32}, 175) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-115,-19,-62,85,65,79,126,62,-13,-53,-93,-39,77,101,26,85,-5,-63,-14,-124,96,75,47,25,-23,-117,-104,-37,40,75,47,11,-17,-115}, 164));
                    }
                } catch (Exception verEx) {
                    throw verEx;
                } catch (Throwable ignored) {}
                downloading = false;
                final File finalApk = outApk;
                act.runOnUiThread(() -> {
                    if (bar != null) {
                        bar.setIndeterminate(false);
                        bar.setProgress(100);
                    }
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{53,106,-112,20,23,29,-26,-34,-93,-127,108,72,107,9,-26,-59,-73,-118,96,80,38,67,-95,-17,-49,-69,-109,117,85,61,89,-15,-39,-91,-127,117,95,62,20,-30,-127,-32,-61}, 215));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-42,-5,53,-122,-116,-118,112,86,32,12,19,-66,-24,-84,-97,123,77,61,87,-40,-38,-93}, 42));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{90,82,43,21,-10,-42,-71,-109,54,83,53,26,-2,-44,-76}, 30) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-101,2,23,57,77,-101,19}, 121) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{37,107,-121,-74,113,34,-22,-38,-65,-107,43,110,38,31,-23,-54,-86,-123,103}, 213));
                    }
                });
            } finally {
                if (in != null) try { in.close(); } catch (Throwable ignored) {}
                if (out != null) try { out.close(); } catch (Throwable ignored) {}
                if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }).start();
    }

    public static void installApk(Activity act, File apk, TextView statusTv) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !act.getPackageManager().canRequestPackageInstalls()) {
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{94,82,49,19,-20,-102,-2,-79,121,69,33,21,-1,-34,-15,-123,97,69,35,3,-4,-60,-23,-119,119,86,54,67,-81,-126,-75,-120,-102,112,29,40,26,-22,-103,-111,-103,101,65,53,31,-2,-111,-79,-120,111,68,34,69}, 31));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{95,47,14,-25,-54,-83,-116,50}, 47) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{83,32,0,-7,-55,-91,-98,51,7,104}, 48) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{-91,-38,-69,-121,113,79,33,1,-15,-115}, 139) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-5,-55,-88,-101,127,86,53,7,-5,-34,-66,-64,120,67,40,69,-21,-57,-84,-107,105,76,32,77,-14,-64,-93,-76,-97,122,89,118,27,-21,-37,-65,-97,99,81}, 154));
            intent.putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            try {
                act.startActivity(intent);
            } catch (Throwable primaryEx) {
                Intent alt = new Intent(Intent.ACTION_INSTALL_PACKAGE);
                alt.setData(uri);
                alt.putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true);
                alt.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                act.startActivity(alt);
            }
        } catch (Throwable e) {
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-38,-51,-42,122,12,92,-46,88,94,60,26,-20,-64,-89,-54,108,90,53,9,-9,-98,-29}, 56) + e.getMessage());
        }
    }
}
