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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{9,49,8,-4,-48,-78,-98,57,92,56,1,-5,-40,-68,-109,117,16,35,7,-29,-57,-27}, 64));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{4,48,9,-13,-48,-76,-101,125,81,57,17,-69,-102,-3}, 64));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-106,-101,125,92,52,19,-5,-57,-93,-117,43,94,38,72,-12,-61,-73,-110,102,80,111,78,81}, 213));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-64,-61,-36,-69,-115,104,22,31,23,-5,-40,-78,-100,122,84}, 129), com.pp.gossiphub.Guard.d(new byte[]{31,-15,-47,-67,-122,120,68,54}, 118));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-57,-62,-75,-99,35,108,43,14,-28,-35}, 146), com.pp.gossiphub.Guard.d(new byte[]{40,-57,-6,-99,-92,62,103,33,20,-18,-38,-88,-98,36,27,103,88}, 120));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{36,-24,-59,-92,-112,106,77,47}, 104));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-116,-73,86,113,96}, 196) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-61,-30,-114,-68,71,126,18,57,-5,-50,-88,-100,98,8,36,20,-24}, 147));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{109,45,20,-32,-52,-42,-70,-35,93,107,17,89,-2,-34,-70,-112,52,65,55,18,-11,-58,-72,-120,104,5}, 36));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{67,-55,-29}, 99);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{117,63,24,-32,-63,-93,-118,110,64,38,0,-88,-117,-22,-61}, 49) + pct + com.pp.gossiphub.Guard.d(new byte[]{0,100,75}, 37) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{97,43,20,-20,-51,-81,-66,-102,116,82,60,84,-73,-106,-9}, 37) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-64,-58,-92,-119,104,84,47,7,-11,-59,-97,-70,-110,107,85,54,22,-7,-45,-10,-35}, 137) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-28,-127,123,85,37,44,87,-77}, 196));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{93,107,17,89,-7,-59,-75,-99,125,69,55,81,-7,-63,-72,-116,96,66,46,71,-88,-14,-75,-128,36,96,45,17,-7,-65,-21,-113,-80,59,28,121,17,-7,-59,-95,-107,127,94,113,6,-26,-49,-19,-114,121,69,62,27,-30,-44,-21}, 28));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-54,-35,-91,-128,112,70,115,51,-63,-5,-17,-121,126,12,36,6,-19,-51,-75,-58,45,70}, 153) + archVer + com.pp.gossiphub.Guard.d(new byte[]{54,9,116,26,-4,-62,-92,-114,98,65,41,15,-86,-53}, 22) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-17,-53,36,119,35,17,-96,-36,-47,-83,-123,59,111,11,52,-73,-39,-89,-44,102,66,53,17,-5,-53,-19,-66,57,10,37,1,-23,-51,-21}, 198));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{44,113,-119,11,14,6,-1,-55,-86,-118,101,71,98,2,-17,-14,-50,-79,-103,111,95,120,88,-40,-58,-80,-102,122,92,54,80,-26,-64,-66,-104,106,70,37,13,-11,-120,-21,-54}, 206));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-66,-14,31,25,-22,-96,102,84,50,4,-24,-49,-30,-76,112,123,95,41,25,-69,-12,-74,-113}, 78));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-128,-116,117,79,44,48,31,-7,-100,-67,-101,112,84,50,18}, 196) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-63,-40,-63,111,39,49,-3}, 35) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-119,7,35,82,-43,70,86,38,3,-23,-113,-118,-126,123,69,38,6,-23,-61}, 121));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{50,-2,-35,-65,-104,46,10,5,5,-7,-35,-87,-117,106,5,49,13,-23,-49,-81,-88,-112,61,93,43,10,-22,-97,-5,-42,97,92,54,28,-79,-60,-82,-98,45,101,37,25,-3,-55,-85,-118,37,69,36,3,-24,-50,-111}, 115));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-25,-41,-74,-97,114,85,52,74}, 151) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{6,-21,-51,-74,-124,110,107,4,114,83}, 101) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{-119,-74,-105,107,85,43,5,-27,-19,-111}, 167) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{74,58,25,-28,-50,-91,-124,112,74,45,15,-81,-23,-48,-71,-46,122,84,61,10,-8,-33,-79,-38,99,83,50,27,-18,-55,-88,-63,106,88,42,0,-18,-48,-96}, 43));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{119,46,115,29,-87,-65,111,39,-29,-33,-65,-117,101,68,103,3,-9,-42,-84,-112,59,0}, 149) + e.getMessage());
        }
    }
}
