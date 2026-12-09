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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{56,-2,-39,-81,-127,101,79,106,13,-25,-48,-88,-119,107,66,38,65,-20,-10,-48,-74,-46}, 113));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{34,-22,-45,-83,-114,110,65,91,55,19,-5,-107,-12,-41}, 102));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{63,-12,-44,-73,-99,116,66,60,26,-12,-110,-91,-97,47,93,40,30,-3,-49,-69,-58,41,8}, 124));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{8,11,-28,-61,-75,-112,46,103,47,3,16,-6,-44,-78,-100}, 73), com.pp.gossiphub.Guard.d(new byte[]{-23,-5,-37,-77,-120,114,78,32}, 128));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{119,50,5,13,-77,-4,-69,-98,116,77}, 34), com.pp.gossiphub.Guard.d(new byte[]{-28,-125,-66,89,96,98,59,-3,-56,-86,-98,108,90,104,87,-85,-108}, 180));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{-34,-34,-77,-114,122,68,35,5}, 146));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{59,-58,-27,-128,-49}, 115) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{49,-48,-64,-14,-107,-84,68,111,41,28,-10,-62,-80,-38,114,66,58}, 97));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-45,-41,-82,-106,122,92,48,83,-45,-31,-101,-49,104,68,32,14,-86,-37,-83,-124,99,76,50,6,-26,-113}, 154));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{17,27,45}, 49);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{-112,-100,101,95,60,0,-17,-55,-91,-123,109,7,102,73,-90}, 212) + pct + com.pp.gossiphub.Guard.d(new byte[]{65,-93,-118}, 100) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{119,61,6,-2,-61,-95,-116,104,66,36,14,-90,-119,-24,-59}, 51) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{100,34,8,-27,-60,-72,-117,99,81,33,67,-26,-50,-73,-79,-110,114,93,63,90,-79}, 45) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-101,-72,-128,108,82,37,92,-70}, 187));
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
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-59,-48,-90,-123,119,67,112,46,-34,-26,-20,-126,121,9,39,11,-30,-64,-74,-61,42,67}, 150) + archVer + com.pp.gossiphub.Guard.d(new byte[]{-81,-110,-19,-123,101,89,61,9,-21,-54,-96,-128,35,64}, 143) + curVer + com.pp.gossiphub.Guard.d(new byte[]{0,102,71,-46,-60,-76,-61,65,78,48,38,94,-56,-18,-105,-38,118,74,119,3,-27,-48,-78,-122,116,16,29,92,-83,-64,-94,-124,98,6}, 41));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-115,18,40,-20,-81,101,94,38,11,-23,-60,-96,-61,97,78,45,47,18,-8,-56,-66,-37,57,119,39,19,-5,-35,-67,-107,49,89,33,29,-7,-51,-89,-122,108,90,105,72,-85}, 111));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,13,34,98,-49,71,67,63,31,-21,-59,-92,-57,83,85,32,2,-10,-60,-32,-111,-111,106}, 115));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{1,11,-12,-52,-83,-113,-98,122,29,58,26,-13,-43,-67,-109}, 69) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{37,124,-91,-53,-5,-19,-95}, 199) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-23,-89,-61,-14,-75,-26,-74,-122,99,73,111,42,-30,-37,-91,-122,102,73,35}, 25));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{9,11,-22,-54,-77,-61,37,104,46,44,10,-4,-48,-73,-38,108,86,60,24,-6,-61,-67,-46,112,64,63,29,-86,-128,-21,-98,97,77,41,70,-15,-59,-77,-62,72,78,76,42,28,-16,-41,-6,-104,127,86,63,27,-70}, 72));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{90,40,11,-20,-57,-94,-127,57}, 42) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-24,-59,-89,-100,98,72,49,94,-84,-115}, 139) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{22,39,4,-6,-62,-70,-106,116,66,96}, 56) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{33,47,14,-15,-43,-72,-101,109,81,56,24,-70,-62,-67,-106,63,81,33,10,-1,-61,-94,-114,39,88,38,5,-18,-59,-92,-121,44,65,77,61,21,-11,-51,-65}, 64));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{121,32,121,23,-81,-71,117,61,-3,-63,-91,-111,99,66,109,9,-7,-40,-90,-102,61,6}, 155) + e.getMessage());
        }
    }
}
