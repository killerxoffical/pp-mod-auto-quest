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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-11,-75,-116,120,84,62,18,-75,-48,-68,-123,127,92,32,15,-23,-116,-89,-125,103,67,105}, 188));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-41,-35,-90,-98,99,65,44,8,-30,-60,-82,-58,41,8}, 147));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{50,-1,-63,-96,-120,111,95,35,7,-17,-121,-78,-118,36,80,39,19,-10,-6,-52,-13,-46,53}, 113));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{6,5,-26,-63,-77,-106,44,101,81,61,18,-8,-46,-76,-98}, 71), com.pp.gossiphub.Guard.d(new byte[]{79,33,1,-19,-42,-88,-108,-122}, 38));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{44,-21,-46,-92,-40,85,84,55,31,-28}, 121), com.pp.gossiphub.Guard.d(new byte[]{-122,-91,88,123,2,92,-59,-33,-86,-116,120,78,56,70,-71,-119,-10}, 214));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{34,-30,-49,-86,-98,96,71,41}, 110));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{81,108,3,38,-75}, 25) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-120,-89,73,121,28,35,-51,-28,-96,-117,111,89,41,69,-21,-39,-93}, 216));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{45,-19,-44,-96,-116,-106,122,29,29,43,-47,-103,-66,-98,122,80,116,1,-9,-46,-75,-122,120,72,40,69}, 100));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{-78,-6,-110}, 146);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{51,-7,-62,-70,-97,125,80,52,6,-32,-54,-30,-59,36,9}, 119) + pct + com.pp.gossiphub.Guard.d(new byte[]{-24,-52,35}, 205) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{6,14,-9,-15,-46,-78,-99,127,83,55,31,-71,-104,-5,-44}, 66) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{121,33,13,-30,-63,-69,-122,108,92,34,70,-31,-53,-76,-116,109,79,94,58,93,-76}, 48) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{110,15,-11,-33,-81,-102,33,9}, 78));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-11,-125,-71,49,81,61,13,-27,-59,-67,-113,41,65,41,16,-28,-56,-86,-122,47,0,106,45,24,-68,-8,-75,-119,97,23,3,39,-40,-109,-12,-47,121,65,61,25,-19,-57,-90,-55,126,78,39,69,-26,-47,-83,-106,115,122,76,115}, 180));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-64,-41,-93,-122,106,92,109,45,-37,-31,-23,-127,116,6,42,8,-25,-57,-77,-64,-41,124}, 147) + archVer + com.pp.gossiphub.Guard.d(new byte[]{92,-89,-102,-80,-106,100,66,52,24,-1,-41,-75,-48,109}, 124) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-104,-2,-49,90,76,60,75,-55,-58,-72,-98,38,112,22,47,-94,-50,-78,-1,-117,109,88,58,14,-4,-104,-123,-60,53,88,58,28,-6,-98}, 177));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-118,27,35,-27,-96,108,85,47,12,16,-1,-39,-4,-104,117,84,40,27,-13,-63,-79,-46,50,126,32,10,-32,-60,-94,-116,42,64,38,20,-14,-60,-88,-113,103,83,110,113,80}, 104));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-43,-37,-16,48,-127,-119,-79,-115,105,93,55,22,-71,-19,-89,-110,116,64,54,82,-33,-33,-72}, 37));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-41,-35,-90,-98,99,65,44,8,-85,-52,-88,-127,107,67,33}, 147) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-83,-12,45,67,115,101,41}, 79) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-127,15,59,74,-51,94,78,62,27,-15,-121,-126,-118,115,77,46,14,-31,-5}, 113));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,-103,120,92,37,81,-73,-26,-96,-98,120,74,38,5,-88,-46,-88,-114,106,76,53,15,-96,-2,-50,-83,-113,60,22,121,12,-1,-45,-69,-44,103,83,33,80,-58,-64,-66,-104,106,70,37,72,-26,-63,-92,-115,109,12}, 214));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{99,83,50,27,-18,-55,-88,-42}, 19) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{6,-21,-51,-74,-124,110,107,4,114,83}, 101) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{72,-11,-42,-84,-108,104,68,90,44,82}, 102) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-38,-86,-119,116,94,53,20,-32,-38,-67,-97,63,89,32,9,-94,-54,-92,-115,122,72,47,1,-86,-45,-93,-126,107,126,89,56,81,-6,-56,-70,-112,126,64,48}, 187));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{107,50,103,9,-67,-85,99,43,-17,-45,-53,-65,-111,112,27,63,11,-22,-40,-92,-49,52}, 137) + e.getMessage());
        }
    }
}
