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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{44,-22,-43,-93,-115,105,123,30,57,19,-20,-44,-75,-105,118,82,117,24,-6,-36,-70,-34}, 101));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-54,-62,-69,-123,102,70,41,3,-17,-53,-93,-51,44,15}, 142));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-44,-39,-69,-102,118,81,37,25,-31,-55,-19,-104,100,10,58,13,-11,-48,-96,-106,45,12,111}, 151));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-111,-116,109,72,60,31,-89,-20,-90,-124,105,65,45,13,-27}, 208), com.pp.gossiphub.Guard.d(new byte[]{-34,-78,-112,122,71,59,5,-23}, 183));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-24,-81,-98,104,20,25,16,-13,-37,-96}, 189), com.pp.gossiphub.Guard.d(new byte[]{-44,-13,-114,-87,80,50,107,45,24,-6,-50,-68,-118,56,7,123,68}, 132));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{123,57,22,-11,-57,-69,-98,126}, 55));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-37,-26,-123,-96,47}, 147) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-56,-25,-119,-71,92,99,13,36,-32,-53,-81,-103,105,5,43,25,-29}, 152));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-124,-126,125,75,37,1,-29,-122,-124,-76,72,2,39,9,19,-5,-99,-82,-98,121,92,49,1,-13,-47,-6}, 205));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{-117,-127,-85}, 171);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{93,87,32,24,-7,-37,-78,-106,120,94,40,64,-93,-126,-21}, 25) + pct + com.pp.gossiphub.Guard.d(new byte[]{-19,-57,46}, 200) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{-12,-96,-103,99,64,36,11,-19,-63,-87,-127,43,10,109,66}, 176) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-5,-65,-109,96,67,61,0,-18,-34,-84,-56,99,73,50,10,-17,-51,-96,-124,-33,54}, 178) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-9,-108,108,64,54,1,-72,-98}, 215));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{127,13,55,-69,-37,-85,-101,127,95,35,17,-77,-37,-65,-122,110,66,36,8,-91,-118,-100,-101,98,6,6,11,-13,-37,-31,-75,-83,82,29,122,91,-13,-41,-85,-125,119,89,56,83,-28,-40,-79,-49,108,95,35,28,-7,-52,-70,-55}, 62));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-58,-47,-95,-124,116,66,111,47,-35,-25,-21,-125,122,8,40,10,-31,-63,-79,-62,41,66}, 149) + archVer + com.pp.gossiphub.Guard.d(new byte[]{-121,-6,-59,109,77,49,21,-31,-13,-46,-72,-104,59,88}, 167) + curVer + com.pp.gossiphub.Guard.d(new byte[]{51,23,120,35,-9,-59,-12,-80,125,65,41,79,-37,-1,-128,-53,101,91,104,18,-10,-63,-91,-105,103,1,18,109,94,-15,-43,-75,-111,55}, 26));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{65,94,100,32,91,81,42,18,-9,-43,-72,-100,55,85,58,25,-29,-34,-76,-124,106,15,109,35,-5,-49,-89,-127,105,65,101,13,-19,-47,-75,-127,-109,114,88,46,85,-76,-105}, 163));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-105,25,54,118,-61,75,79,51,43,31,-15,-48,-5,-81,105,92,54,2,-16,-108,-99,-99,102}, 103));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-22,-94,-101,101,70,38,9,-29,-122,-93,-123,106,78,36,4}, 174) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-47,-56,-47,127,23,65,-51}, 51) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{38,106,-128,-73,114,35,-11,-37,-68,-108,44,111,37,30,-26,-53,-87,-124,96}, 214));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-41,-39,-72,-100,101,17,119,38,-32,-34,-72,-118,102,69,104,18,-24,-50,-86,-116,117,79,96,62,14,-19,-49,-4,-42,57,76,63,19,-5,-108,-89,-109,97,16,6,0,-2,-40,-86,-122,101,8,38,1,-28,-51,-83,-52}, 150));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{25,-23,-60,-83,-124,99,70,120}, 105) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{12,-31,-61,-72,-114,100,93,114,72,-87}, 111) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{23,40,5,-7,-61,-67,-105,119,67,127}, 57) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-55,-73,-106,105,77,32,3,-11,-55,-48,-80,-46,106,85,62,87,-7,-39,-78,-121,123,90,54,95,-32,-50,-83,-122,109,76,47,68,-23,-43,-91,-115,109,85,39}, 168));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-115,20,13,35,83,-123,9,1,9,-11,-47,-91,-113,110,1,37,45,12,-14,-50,-31,-38}, 111) + e.getMessage());
        }
    }
}
