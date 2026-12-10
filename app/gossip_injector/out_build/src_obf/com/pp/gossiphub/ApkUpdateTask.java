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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-41,-45,-86,-102,118,80,60,87,-14,-38,-93,-99,126,94,49,11,-82,-63,-91,-123,97,7}, 158));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-61,-55,-78,-118,111,77,32,4,22,-16,-38,-14,-43,52}, 135));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{96,45,15,-18,-6,-35,-87,-107,117,93,121,12,-8,-106,-90,-111,97,68,52,2,-95,-128,-29}, 35));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-5,-70,-101,114,70,33,89,-42,-36,-78,-97,107,71,35,11}, 186), com.pp.gossiphub.Guard.d(new byte[]{112,92,50,24,-31,-35,-89,-117}, 25));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-62,-59,-80,-122,62,115,54,21,-31,-38}, 151), com.pp.gossiphub.Guard.d(new byte[]{34,-63,-4,-121,-66,32,121,59,14,-24,-36,-94,-108,42,21,109,82}, 114));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{119,53,26,-7,-61,-65,-102,122}, 59));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-44,-17,-114,-87,56}, 156) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{112,111,1,49,-44,-21,-123,-84,104,83,55,1,-15,-99,-77,-127,123}, 32));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{97,41,16,-28,-56,-86,-122,33,97,111,21,93,-6,-46,-74,-100,56,69,51,22,-15,-38,-92,-108,116,1}, 40));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{111,37,-49}, 79);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{127,53,14,-10,-37,-71,-108,112,90,60,22,-66,-127,-32,-51}, 59) + pct + com.pp.gossiphub.Guard.d(new byte[]{-80,-108,-5}, 149) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{55,-3,-58,-66,-125,97,76,40,2,-28,-50,-26,-55,40,5}, 115) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{44,-22,-64,-83,-116,112,115,91,41,25,-69,-34,-74,-113,121,90,58,21,-9,-110,-7}, 101) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-12,-111,107,69,53,28,-89,-125}, 212));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{34,-46,-22,-32,-66,-116,126,84,50,12,-4,-104,-66,-104,99,85,63,27,-11,-98,-17,-69,126,73,107,41,-26,-40,-66,-58,80,118,15,66,-89,-128,-42,-80,-114,104,90,54,21,-72,-63,-65,-108,52,81,32,30,-25,-36,-85,-97,34}, 99));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-58,-47,-95,-124,116,66,111,47,-35,-25,-21,-125,122,8,40,10,-31,-63,-79,-62,41,66}, 149) + archVer + com.pp.gossiphub.Guard.d(new byte[]{50,13,112,6,-32,-34,-72,-118,102,69,45,3,-90,-57}, 18) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-118,-20,-63,84,126,78,125,63,-12,-54,-96,-40,66,100,25,84,-4,-64,-15,-123,127,74,44,24,-18,-118,-101,-38,39,74,44,10,-24,-116}, 163));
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
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{35,109,-126,-126,111,39,-29,-33,-65,-117,101,68,103,51,-11,-64,-94,-106,100,0,113,49,10}, 211));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-48,-36,-91,-97,124,64,47,9,-84,-51,-85,-128,100,66,34}, 148) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{89,64,89,-9,-113,-39,85}, 187) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-39,-41,-13,2,-123,-106,-122,118,83,57,127,58,-14,-53,-75,-106,118,89,51}, 41));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{53,-1,-34,-66,-121,47,9,4,2,-8,-34,-88,-124,107,6,48,10,-24,-52,-82,-105,-111,62,92,44,11,-23,-98,-12,-41,98,93,49,29,-78,-59,-79,-97,46,100,34,24,-2,-56,-92,-117,38,68,35,2,-21,-49,-18}, 116));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{98,80,51,4,-17,-54,-87,-47}, 18) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-28,-55,-85,-112,102,76,53,90,80,-79}, 135) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{-118,-77,-112,110,86,86,58,24,-18,-108}, 164) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-36,-84,-117,118,80,59,22,-30,-36,-69,-99,61,71,62,11,-96,-52,-94,-113,120,70,33,3,-88,-43,-91,-128,105,64,39,58,83,-4,-50,-72,-110,112,78,50}, 189));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{49,104,-79,-33,-9,-31,-83,-27,-91,-103,125,73,43,10,-91,-63,-79,-112,110,82,5,126}, 211) + e.getMessage());
        }
    }
}
