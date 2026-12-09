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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{81,89,32,20,-8,-38,-74,-47,116,64,57,3,-32,-60,-85,-115,40,75,47,11,-17,-115}, 24));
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
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{45,-30,-62,-91,-113,106,92,46,8,-30,-124,-73,-115,33,83,90,44,11,-7,-55,-12,-41,54}, 110));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{56,-5,-44,-77,-123,96,30,23,31,-13,-64,-86,-124,98,76}, 121), com.pp.gossiphub.Guard.d(new byte[]{32,12,-30,-56,-79,-115,119,91}, 73));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-4,-69,-126,116,8,5,4,-25,-49,-76}, 169), com.pp.gossiphub.Guard.d(new byte[]{16,15,50,-43,-20,-10,-81,105,92,54,2,-16,-58,-4,-61,63,0}, 64));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{-17,-83,-126,97,107,87,50,18}, 163));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{27,38,-59,-32,-17}, 83) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{31,62,-46,-32,-125,-70,86,125,55,2,-28,-48,-90,-52,96,80,84}, 79));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{112,54,1,-9,-39,-67,-105,50,112,0,36,-82,-53,-91,-121,111,9,58,2,-27,-64,-83,-107,103,69,110}, 57));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{63,117,31}, 31);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{-113,-123,126,70,43,9,-28,-64,-86,-116,102,14,17,112,93}, 203) + pct + com.pp.gossiphub.Guard.d(new byte[]{-109,-11,-36}, 182) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{45,-25,-48,-88,-119,107,66,38,8,-18,-8,-112,-13,-46,59}, 105) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-123,-123,105,70,37,23,-22,-64,-80,-122,34,69,47,40,16,-15,-45,-70,-98,57,16}, 204) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{93,-2,-62,-82,-100,107,30,120}, 125));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{29,43,-47,-103,-71,-123,117,93,61,5,-9,-111,-71,-127,120,76,32,2,-18,-121,-24,-78,117,64,100,32,-19,-47,-71,-1,-85,79,112,123,92,-71,-47,-71,-123,97,85,63,30,-79,-58,-90,-113,45,78,57,5,-2,-37,-94,-108,43}, 92));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{29,8,-2,-35,-81,-101,40,102,22,46,-92,-54,-79,-63,111,115,90,56,14,-69,-110,-69}, 78) + archVer + com.pp.gossiphub.Guard.d(new byte[]{99,94,-95,-55,-47,-83,-119,125,87,54,28,-4,-105,-76}, 67) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-80,-106,-9,-94,116,68,115,49,-2,-64,-74,-50,88,126,7,74,-26,-38,-25,-109,117,64,34,22,-28,-128,-19,-20,-35,112,82,52,18,-74}, 153));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-120,21,45,-25,-94,106,83,45,14,-18,-63,-37,-2,-98,115,86,42,21,-3,-61,-77,-44,52,124,34,20,-2,-58,-96,-118,44,66,36,26,-4,-58,-86,-119,97,81,108,79,-82}, 106));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-83,-29,8,8,-7,-79,121,69,33,21,-1,-34,-15,-91,127,74,44,24,-18,-118,-121,-121,112}, 93));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-42,-34,-89,-127,98,66,45,15,-86,-49,-87,-114,106,64,32}, 146) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-7,-96,-7,-105,47,57,-11}, 27) + msg);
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{11,5,-28,-56,-79,-59,35,106,44,18,-12,-2,-46,-79,-36,110,84,50,22,-8,-63,-69,-44,114,66,33,3,-88,-126,-19,-104,99,79,39,72,-13,-57,-75,-60,74,76,50,20,30,-14,-47,-4,-102,125,88,49,25,-72}, 74));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-32,-50,-83,-122,109,76,47,83}, 144) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-56,-91,-121,124,66,40,17,-66,-116,-19}, 171) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{91,-28,-63,-67,-121,121,75,43,31,-93}, 117) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-4,-52,-85,-106,112,91,54,2,-4,-37,-67,-35,103,94,43,64,-20,-62,-81,-104,102,65,35,72,-11,-59,-96,-119,96,71,90,115,28,-18,-40,-78,-112,110,82}, 157));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-3,-92,-3,-109,35,53,-7,-79,121,69,33,21,-1,-34,-15,-107,125,92,34,30,-79,-118}, 31) + e.getMessage());
        }
    }
}
