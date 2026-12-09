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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{42,-20,-41,-95,-77,-105,121,28,63,21,-18,-42,-69,-103,116,80,115,30,-8,-34,-92,-64}, 99));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{117,63,24,-32,-63,-93,-118,110,64,38,0,-88,-117,-22}, 49));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-100,124,95,53,12,-6,-60,-94,-116,42,93,39,71,-11,-64,-74,-107,103,83,110,113,80}, 212));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-28,-89,-128,103,81,52,114,59,-13,-33,-76,-98,112,86,48}, 165), com.pp.gossiphub.Guard.d(new byte[]{1,-29,-61,-85,-112,106,86,56}, 104));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-109,-106,97,81,111,32,-25,-6,-48,-87}, 198), com.pp.gossiphub.Guard.d(new byte[]{72,103,26,61,-60,-98,-121,-127,116,78,58,8,-2,-124,-5,-57,56}, 24));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{-20,-48,-67,-100,104,82,53,23}, 160));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-50,-15,-112,-77,34}, 134) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-11,-108,-68,78,105,16,0,43,-19,-40,-70,-114,124,22,54,6,-2}, 165));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-46,-44,-81,-103,123,95,49,84,-46,-30,-102,-48,105,71,33,9,-85,-40,-84,-117,98,79,51,1,-25,-116}, 155));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{-73,-3,-105}, 151);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{100,80,41,19,-16,-44,-69,-99,113,89,49,91,-70,-99,-14}, 32) + pct + com.pp.gossiphub.Guard.d(new byte[]{-10,-46,57}, 211) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{-44,-64,-71,-125,96,68,43,13,-31,-55,-95,-53,42,13,98}, 144) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{5,5,-23,-58,-91,-105,106,64,48,6,-94,-59,-81,-88,-112,113,83,58,30,-71,-112}, 76) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-128,-35,-89,-119,121,72,115,87}, 160));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{36,-44,-24,-30,-128,114,124,86,52,10,-2,-102,-80,-106,97,87,57,29,-9,-100,-15,-91,124,75,109,47,-28,-38,-80,-56,82,116,9,68,-91,-126,-88,-114,-116,106,92,48,23,-70,-49,-79,-106,54,87,38,28,-27,-62,-75,-99,32}, 101));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{77,88,46,13,-1,-53,-8,-74,70,126,116,26,-31,-111,-65,-125,106,72,62,75,-94,-53}, 30) + archVer + com.pp.gossiphub.Guard.d(new byte[]{-112,-13,-50,100,66,56,30,-24,-60,-85,-125,97,4,33}, 176) + curVer + com.pp.gossiphub.Guard.d(new byte[]{76,-86,-125,-106,-128,112,63,125,50,12,-30,-102,-116,-86,91,22,58,6,-77,-57,-95,-108,110,90,40,76,-39,-104,-23,-124,110,72,46,74}, 101));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{126,39,95,-39,92,88,33,27,-8,-36,-77,-107,48,76,33,0,-4,-57,-81,-99,109,6,102,42,-12,-58,-84,-120,110,120,30,52,18,-24,-50,-72,-108,123,83,39,90,-67,-100}, 156));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-53,-59,-22,42,-105,-97,-101,103,71,51,29,-4,-113,-101,-99,104,74,62,12,-88,-23,-87,-110}, 59));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-9,-67,-122,126,67,33,12,-24,-117,-84,-120,97,75,35,1}, 179) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-87,-16,41,71,127,105,37}, 75) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{121,55,83,98,37,118,38,22,-13,-39,-97,-102,-110,107,85,54,22,-7,-45}, 137));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-2,-78,-111,115,76,122,94,-47,-39,-91,-127,117,95,62,81,-27,-63,-91,-125,99,92,36,73,-23,-41,-74,-106,35,15,98,21,-24,-6,-48,-3,-120,122,74,121,49,-7,-59,-95,-107,127,94,113,17,-24,-49,-92,-126,37}, 191));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{79,63,30,-9,-38,-67,-100,34}, 63) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{24,-11,-41,-84,-110,120,65,110,92,-67}, 123) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{110,47,12,-14,-54,-78,-98,124,74,120}, 64) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{117,67,34,29,-7,-52,-81,-103,101,68,36,70,-2,-55,-94,-53,101,77,38,19,-17,-10,-38,-13,-116,122,89,50,25,-16,-45,-8,-107,97,81,57,25,-7,-53}, 20));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-64,-37,-64,-112,38,50,-4,-78,116,74,44,22,-6,-39,-12,-106,96,67,63,29,-76,-115}, 34) + e.getMessage());
        }
    }
}
