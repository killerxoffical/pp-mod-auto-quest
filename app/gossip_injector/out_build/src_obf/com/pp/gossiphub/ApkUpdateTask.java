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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{46,-24,-45,-91,-113,107,69,96,59,17,-22,-46,-73,-107,120,92,119,26,-4,-38,-72,-36}, 103));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{41,-29,-36,-92,-123,103,70,34,12,-22,-60,-20,-49,46}, 109));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{120,53,23,-10,-46,-75,-127,125,93,53,81,-28,-64,-18,-98,105,89,60,12,-6,-119,-24,-53}, 59));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{85,80,49,20,-32,-37,-29,-88,98,72,37,13,-31,-55,-95}, 20), com.pp.gossiphub.Guard.d(new byte[]{42,6,-28,-50,-53,-73,-119,101}, 67));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{16,23,-26,-48,-20,-95,-104,123,83,40}, 69), com.pp.gossiphub.Guard.d(new byte[]{-100,-69,70,97,24,74,-45,-43,-96,-126,118,68,50,112,79,-77,-116}, 204));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{90,90,55,18,-26,-40,-65,-127}, 22));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{43,-42,-11,-112,-1}, 99) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-26,-123,-85,95,122,1,47,-38,-34,-87,-115,127,79,103,9,-9,-51}, 182));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{95,91,34,18,-2,-40,-76,-49,79,125,7,75,-20,-64,-92,-126,38,87,33,0,-25,-56,-74,-70,-102,51}, 22));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{94,-42,-2}, 126);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{27,17,-22,-46,-73,-107,120,92,62,24,-14,-102,-3,-36,49}, 95) + pct + com.pp.gossiphub.Guard.d(new byte[]{28,120,95}, 57) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{126,54,15,-7,-38,-70,-107,119,91,63,23,-95,-128,-29,-52}, 58) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{47,-21,-57,-84,-113,113,76,90,42,24,-68,-33,-75,-114,118,91,57,20,-16,-109,-6}, 102) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-80,-51,-73,-103,105,88,99,71}, 144));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-64,-16,-12,-2,-100,110,88,50,16,-18,-46,-10,-100,122,69,51,29,-7,-53,-32,-51,89,88,47,73,-53,-56,-74,-100,36,118,16,45,-96,-71,-98,-76,-110,104,78,56,20,-5,-106,-93,-99,114,18,51,2,-32,-39,-66,-119,121,4}, 129));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-104,-113,123,94,34,20,-91,-27,-109,-87,33,73,76,126,18,-16,-33,-65,-117,56,31,52}, 203) + archVer + com.pp.gossiphub.Guard.d(new byte[]{53,8,115,27,-1,-61,-69,-113,97,64,46,14,-87,-54}, 21) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-89,-125,-20,-65,107,89,104,36,-23,-43,-67,-61,87,115,12,127,17,-17,-100,-82,-118,125,89,35,19,-75,-26,-31,-46,125,89,33,5,-93}, 142));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{74,91,99,37,96,44,21,-17,-52,-48,-65,-103,60,88,53,20,-24,-37,-77,-127,113,18,114,62,-32,-54,-96,-124,98,76,106,0,-26,-44,-78,-124,104,79,39,19,-82,-79,-112}, 168));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-66,-14,31,25,-22,-96,102,84,50,4,-24,-49,-30,-76,112,123,95,41,25,-69,-12,-74,-113}, 78));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{25,19,-20,-44,-75,-105,118,82,117,18,-14,-37,-67,-107,107}, 93) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-76,-17,52,92,106,126,48}, 86) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{114,62,84,91,-34,79,89,47,8,-32,-104,-109,-103,98,90,63,29,-16,-44}, 130));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,-77,-110,114,75,123,93,-48,-42,-92,-126,116,88,63,82,-28,-34,-92,-128,98,91,37,74,-24,-40,-73,-107,34,8,99,22,-23,-59,-47,-2,-119,125,75,122,48,-10,-60,-94,-108,120,95,114,16,-9,-50,-89,-125,34}, 192));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{62,12,-17,-64,-85,-114,109,29}, 78) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-64,-83,-113,116,122,80,41,70,-76,-107}, 163) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{-109,-84,-119,117,79,49,19,-13,-57,-5}, 189) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{86,38,5,-8,-38,-79,-112,100,70,33,3,-93,-35,-92,-115,38,70,40,1,-10,-52,-85,-123,46,111,95,62,23,-6,-35,-68,-43,118,68,54,28,-6,-60,-76}, 55));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-6,-83,-10,-102,44,60,-14,-72,126,92,58,12,-32,-57,-22,-116,122,85,41,23,-66,-125}, 24) + e.getMessage());
        }
    }
}
