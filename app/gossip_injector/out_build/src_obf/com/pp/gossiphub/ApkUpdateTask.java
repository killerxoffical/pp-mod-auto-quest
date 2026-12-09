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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{105,81,40,28,-16,-46,-66,-39,124,88,33,27,-8,-36,-77,-107,48,67,39,3,-25,-123}, 32));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{121,51,12,-12,-43,-73,-106,114,92,58,20,-68,-97,-2}, 61));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,-120,104,75,33,0,-10,-56,-82,-72,-34,105,83,123,9,-4,-54,-95,-109,103,26,125,92}, 200));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-32,-93,-68,-101,109,72,118,63,-9,-37,-72,-110,124,90,52}, 161), com.pp.gossiphub.Guard.d(new byte[]{-39,-85,-117,99,88,34,30,-16}, 176));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{108,43,18,-28,-104,-107,-108,119,95,36}, 57), com.pp.gossiphub.Guard.d(new byte[]{-53,-22,-107,-80,71,27,0,4,-9,-45,-91,-107,125,1,124,66,-69}, 155));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{11,9,-26,-59,-73,-117,110,78}, 71));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{13,48,-41,-14,-31}, 69) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-102,-71,87,107,14,53,-37,-10,-78,-123,97,107,91,115,29,-21,-47}, 202));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{93,93,36,16,-4,-58,-86,-51,77,123,1,73,-18,-50,-86,-128,36,81,39,2,-27,-10,-56,-72,-104,53}, 20));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{58,114,26}, 26);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{110,38,31,-23,-54,-86,-123,103,75,47,7,81,-80,-109,-4}, 42) + pct + com.pp.gossiphub.Guard.d(new byte[]{11,109,68}, 46) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{60,-8,-63,-69,-104,124,83,53,25,-31,-55,-29,-62,37,10}, 120) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-35,-35,-79,-98,125,95,34,8,-8,-50,-22,-115,103,80,40,9,-21,-62,-90,-63,40}, 148) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{97,2,6,-22,-40,-81,-46,52}, 65));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{32,-48,-44,-98,-68,-114,120,82,48,14,-14,-106,-68,-102,101,83,61,25,-21,-128,-19,-71,120,79,105,43,-24,-42,-68,-60,86,112,13,64,89,-66,-44,-78,-120,110,88,52,27,-74,-61,-67,-110,50,83,34,0,-7,-34,-87,-103,36}, 97));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{8,31,-21,-50,-78,-124,53,117,3,57,-79,-39,-68,-50,98,64,47,15,-5,-120,-17,-124}, 91) + archVer + com.pp.gossiphub.Guard.d(new byte[]{0,3,126,20,-14,-56,-82,-104,116,91,51,17,-76,-47}, 32) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-30,-60,41,124,38,22,-91,-25,-84,-110,120,0,106,12,49,-68,-44,-88,-39,109,71,50,20,-32,-42,-14,-93,34,15,34,4,-30,-64,-28}, 203));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{45,114,-120,12,15,5,-2,-58,-85,-119,100,64,99,1,-18,-51,-49,-78,-104,104,94,123,89,-41,-57,-77,-101,125,93,53,81,-7,-63,-67,-103,109,71,38,12,-6,-119,-24,-53}, 207));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-50,-62,-17,41,-102,-112,-106,100,66,52,24,-1,-110,-124,-128,107,79,57,9,-85,-28,-90,-97}, 62));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-62,-54,-77,-115,110,78,33,59,94,-5,-35,-78,-106,124,92}, 134) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{35,122,95,-15,-123,-45,91}, 193) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-74,-6,16,39,-30,-77,101,107,76,36,92,-33,-43,-82,-106,123,89,52,16}, 70));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-21,-91,-124,104,81,101,67,-54,-52,-78,-108,-98,114,81,124,14,-12,-46,-74,-104,97,91,116,18,-30,-63,-93,-56,34,13,56,3,-17,-57,-24,-109,103,85,100,42,-20,-46,-76,-66,-110,113,28,58,29,-8,-47,-71,-40}, 170));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-24,-42,-75,-98,117,84,55,75}, 152) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-27,-54,-86,-105,103,79,52,101,81,-78}, 134) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{29,34,3,-1,-39,-89,-119,105,89,101}, 51) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-54,-70,-103,100,78,37,4,-16,-54,-83,-113,47,105,80,57,82,-6,-44,-67,-118,120,95,49,90,-29,-45,-78,-101,110,73,40,65,-22,-40,-86,-128,110,80,32}, 171));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{93,68,93,-13,-125,-43,89,-47,-39,-91,-127,117,95,62,81,-11,-35,-68,-126,126,17,106}, 191) + e.getMessage());
        }
    }
}
