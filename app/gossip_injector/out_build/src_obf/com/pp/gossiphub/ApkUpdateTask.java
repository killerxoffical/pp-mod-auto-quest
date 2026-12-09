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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{28,26,-27,-45,-67,-103,107,14,41,3,-4,-60,-91,-121,102,66,101,8,-22,-52,-86,-50}, 85));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{114,58,3,-3,-34,-66,-111,107,71,35,11,-91,-124,-25}, 54));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{88,85,55,22,-14,-43,-95,-99,125,85,113,4,-32,-114,-66,-119,121,92,44,26,-87,-120,-21}, 27));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-50,-51,-82,-119,123,94,100,45,-23,-59,-86,-128,106,76,38}, 143), com.pp.gossiphub.Guard.d(new byte[]{-87,-69,-101,115,72,50,14,-32}, 192));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-26,-95,-108,98,2,15,10,-23,-59,-66}, 179), com.pp.gossiphub.Guard.d(new byte[]{63,-34,-31,-124,-69,39,124,56,3,-25,-47,-95,-111,45,16,110,111}, 111));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{106,42,7,-30,-42,-88,-113,-111}, 38));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{56,-37,-6,-99,-52}, 112) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-16,-17,-127,-79,84,107,5,44,-24,-45,-73,-127,113,29,51,1,-5}, 160));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{110,40,19,-27,-49,-85,-123,32,94,110,22,92,-3,-45,-75,-99,55,68,48,23,-10,-37,-89,-107,107,0}, 39));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{117,63,-47}, 85);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{11,1,-6,-62,-89,-123,104,76,46,8,-30,-118,-19,-52,33}, 79) + pct + com.pp.gossiphub.Guard.d(new byte[]{-9,-47,56}, 210) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{55,-3,-58,-66,-125,97,76,40,2,-28,-50,-26,-55,40,5}, 115) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{38,-32,-50,-93,-122,122,69,45,19,-29,-123,-96,-116,117,79,44,48,31,-7,-100,-13}, 111) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{59,88,32,12,-14,-59,-4,-38}, 27));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{33,47,-43,-99,-67,-119,121,81,49,1,-13,-107,-67,-99,100,80,60,6,-22,-125,-20,-66,121,76,104,36,-23,-43,-67,-61,87,115,12,127,88,-67,-43,-75,-119,109,89,59,26,-75,-62,-70,-109,49,82,61,1,-6,-33,-82,-104,39}, 96));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{99,42,28,-5,-55,-71,-54,72,120,12,70,-20,-41,-29,-115,109,68,90,44,93,-76,-39}, 48) + archVer + com.pp.gossiphub.Guard.d(new byte[]{-18,-47,44,66,36,26,-4,-58,-86,-119,97,71,98,3}, 206) + curVer + com.pp.gossiphub.Guard.d(new byte[]{74,-84,-127,-108,-66,-114,61,127,52,10,-32,-104,-126,-92,89,20,60,0,-79,-59,-65,-118,108,88,46,74,-37,-102,-25,-118,108,74,40,76}, 99));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{36,121,-127,3,6,14,-9,-15,-46,-78,-99,127,26,58,23,-6,-58,-71,-111,103,87,112,80,-64,-34,-88,-126,98,68,46,72,-18,-56,-74,-112,98,78,45,5,13,-80,-109,-14}, 198));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-78,-2,19,45,-98,-108,-110,104,78,56,20,-5,-106,-128,-124,119,83,37,21,-81,-32,-94,-101}, 66));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{48,-4,-59,-65,-100,96,79,41,76,-19,-53,-96,-124,98,66}, 116) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{122,45,118,26,-84,-68,114}, 152) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-85,-27,13,60,-9,-92,112,64,33,11,-79,-12,-96,-103,99,64,36,11,-19}, 91));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{60,-16,-41,-75,-114,56,16,31,27,-25,-57,-77,-99,124,15,59,3,-25,-59,-91,-98,102,7,39,21,-12,-48,-27,-51,32,107,86,56,18,-69,-50,-72,-120,55,127,59,7,-25,-45,-67,-100,47,79,42,13,-30,-60,-25}, 125));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-80,-66,-99,118,93,60,31,-93}, 192) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{69,42,10,-9,-57,-81,-108,-59,49,18}, 38) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{-68,-63,-94,-128,120,68,40,14,-8,-122}, 146) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-15,-33,-66,-127,101,72,43,29,-31,-56,-88,-54,114,77,38,79,-31,-15,-38,-81,-109,114,94,119,8,-10,-43,-66,-107,116,87,124,17,-3,-51,-91,-123,125,79}, 144));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{110,49,106,6,-80,-88,102,44,-22,-48,-74,-128,108,115,30,56,14,-23,-43,-85,-62,55}, 140) + e.getMessage());
        }
    }
}
