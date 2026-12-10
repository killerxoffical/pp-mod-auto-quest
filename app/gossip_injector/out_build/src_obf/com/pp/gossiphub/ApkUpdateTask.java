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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{3,7,-2,-58,-86,-116,96,3,38,14,-9,-15,-46,-78,-99,127,26,53,17,-7,-35,-5}, 74));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-16,-68,-123,127,92,32,15,-23,-59,-91,-115,39,6,105}, 180));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{24,21,-9,-42,-78,-107,97,93,61,21,-79,-60,-96,-50,126,73,57,28,-20,-38,-23,-56,43}, 91));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{114,49,18,-11,-33,-70,-64,73,69,41,6,-20,-50,-88,-126}, 51), com.pp.gossiphub.Guard.d(new byte[]{82,62,28,-10,-61,-65,-127,109}, 59));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-122,-127,116,66,98,47,-22,-55,-91,-98}, 211), com.pp.gossiphub.Guard.d(new byte[]{58,-39,-28,-113,-74,40,113,51,6,-32,-44,-38,-84,-46,45,21,106}, 106));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{99,33,14,-19,-33,-93,-122,102}, 47));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{123,6,37,-64,-113}, 51) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{34,-63,-17,-125,-90,93,115,30,26,-19,-55,-77,-125,43,69,51,9}, 114));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{122,60,7,-15,-61,-89,-119,44,106,26,34,-88,-63,-81,-119,97,3,48,4,-29,-6,-41,-85,-103,127,20}, 51));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{28,16,56}, 60);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{37,-17,-24,-48,-79,-109,122,94,48,22,-16,-104,-5,-38,51}, 97) + pct + com.pp.gossiphub.Guard.d(new byte[]{-92,-128,-105}, 129) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{90,82,43,21,-10,-42,-71,-109,127,91,51,93,-68,-97,-16}, 30) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-34,-40,-74,-101,126,66,61,21,-5,-53,-19,-120,100,93,39,4,-24,-57,-95,-60,43}, 151) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{9,42,30,-14,-64,-73,-54,44}, 41));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-119,-73,77,5,37,17,-31,-55,-87,-87,-101,61,85,53,12,-8,-44,-66,-110,59,20,6,1,-12,-112,-116,-127,125,85,107,63,-37,-28,-25,-64,37,77,45,17,-11,-63,-45,-78,-35,106,82,59,89,-6,-59,-71,-126,103,86,32,95}, 200));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{78,89,41,12,-4,-54,-9,-73,69,127,115,27,-30,-112,-96,-126,105,73,57,74,-95,-54}, 29) + archVer + com.pp.gossiphub.Guard.d(new byte[]{90,-91,-104,-66,-104,102,64,50,30,-3,-43,-85,-50,111}, 122) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-72,-98,-17,-70,108,92,107,41,-26,-40,-66,-58,80,118,15,66,-18,-46,-97,-85,-115,120,90,46,28,-72,-27,-28,-43,120,90,60,26,-66}, 145));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-54,-37,-29,-91,-32,-84,-107,111,76,80,63,25,-68,-40,-75,-108,104,91,51,1,-15,-110,-14,-66,96,74,32,4,-30,-52,-22,-128,102,84,50,4,-24,-49,-89,-109,46,49,16}, 40));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-100,20,57,123,-56,78,72,54,16,-30,-50,-83,-64,-86,110,89,61,15,-1,-103,-106,-104,97}, 108));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{63,-11,-50,-74,-101,121,84,48,83,-12,-48,-71,-125,107,73}, 123) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-77,-22,47,65,117,99,43}, 81) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-88,-24,2,49,-12,-95,119,69,34,22,-82,-23,-93,-100,100,69,39,6,-30}, 88));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{22,26,-7,-37,-92,-46,54,121,33,29,-7,-51,-89,-122,41,93,41,13,-21,-53,-76,-116,33,65,79,46,14,-69,-105,-6,-115,112,82,56,85,-32,-46,-94,-47,89,65,61,25,-19,-57,-90,-55,105,64,39,12,-22,-115}, 87));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-41,-89,-122,111,66,37,4,-70}, 167) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-39,-74,-106,99,83,59,0,-87,-99,-2}, 186) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{76,-15,-46,-48,-88,-108,120,94,40,86}, 98) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{75,57,24,-21,-49,-90,-123,119,75,46,14,80,-24,-45,-72,-43,123,87,60,5,-7,-36,-80,-35,98,80,51,4,-17,-54,-87,-58,107,91,43,15,-17,-45,-95}, 42));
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
