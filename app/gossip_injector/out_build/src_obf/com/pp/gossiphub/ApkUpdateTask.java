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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{114,52,15,-7,-37,-65,-111,52,87,61,6,-2,-61,-95,-116,104,11,38,0,-26,-52,-24}, 59));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{35,-23,-46,-86,-113,109,64,36,54,16,-6,-110,-11,-44}, 103));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-6,-73,-103,120,80,55,7,-5,-33,-73,-49,122,66,108,24,-17,-37,-66,-126,116,11,106,77}, 185));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{15,14,-17,-50,-70,-99,37,98,40,6,-21,-57,-85,-113,103}, 78), com.pp.gossiphub.Guard.d(new byte[]{-15,-45,-77,-101,96,90,38,8}, 152));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-56,-49,-66,-120,52,121,48,19,-5,-64}, 157), com.pp.gossiphub.Guard.d(new byte[]{110,13,48,-45,-22,-12,-83,103,82,52,0,-10,-64,-2,-63,33,30}, 62));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{-98,-98,115,78,58,4,-29,-59}, 210));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-16,-125,-94,69,20}, 184) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{-21,-118,-90,84,127,6,42,-63,-61,-74,-112,100,74,96,12,-4,-64}, 187));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-118,-116,119,65,83,55,25,-68,-6,-118,-78,56,81,63,25,-15,-109,-96,-108,115,74,39,27,-23,-49,-28}, 195));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{112,36,-52}, 80);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{126,54,15,-7,-38,-70,-107,119,91,63,23,-95,-128,-29,-52}, 58) + pct + com.pp.gossiphub.Guard.d(new byte[]{91,-67,-108}, 126) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{29,23,-32,-40,-71,-101,114,86,56,30,-24,-128,-29,-62,43}, 89) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{100,34,8,-27,-60,-72,-117,99,81,33,67,-26,-50,-73,-79,-110,114,93,63,90,-79}, 45) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{115,16,-24,-60,-86,-99,36,2}, 83));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{86,102,30,84,-14,-64,-78,-104,102,88,40,76,-30,-60,-65,-119,107,79,33,74,-93,-9,-78,-123,-33,93,82,44,2,-70,-20,-118,-69,54,19,116,26,-4,-62,-92,-114,98,65,108,29,-29,-56,-24,-123,116,74,51,16,-25,-45,-18}, 23));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-52,-37,-81,-118,126,72,121,57,-57,-3,-11,-99,96,18,62,28,-21,-53,-65,-52,35,72}, 159) + archVer + com.pp.gossiphub.Guard.d(new byte[]{4,127,66,-24,-50,-52,-86,-100,112,87,63,29,-72,-43}, 36) + curVer + com.pp.gossiphub.Guard.d(new byte[]{115,87,-72,-29,-73,-123,52,112,61,1,-23,-113,-101,-65,64,11,37,27,-88,-46,-74,-127,101,87,39,65,-46,-83,-98,-79,-107,117,81,119}, 90));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{43,116,-126,6,1,11,-12,-52,-83,-113,-98,122,29,63,20,-9,-55,-76,-110,98,80,117,83,-35,-63,-75,-127,103,67,43,75,-29,-57,-69,-109,103,73,40,6,-16,-113,-18,-15}, 201));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-77,-3,18,18,-97,-105,-109,111,79,59,21,-12,-105,-125,-123,112,82,38,20,-80,-31,-95,-102}, 67));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{63,-11,-50,-74,-101,121,84,48,83,-12,-48,-71,-125,107,73}, 123) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-124,31,4,44,90,-114,0}, 102) + msg);
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{64,80,122,-119,12,25,15,-3,-38,-66,-58,65,75,52,12,-19,-49,-34,-70}, 176));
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-103,-101,122,90,35,83,-75,-8,-66,-100,122,76,32,7,-86,-36,-90,-116,104,74,51,13,-94,-64,-80,-81,-115,58,16,123,14,-15,-35,-71,-42,97,85,35,82,-40,-34,-68,-102,108,64,39,74,-24,-49,-90,-113,107,10}, 216));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-53,-69,-102,115,86,49,16,-82}, 187) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{-50,-93,-123,126,76,38,19,-68,-118,-21}, 173) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{-70,-61,-96,-98,102,70,42,8,-2,-124}, 148) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{-77,-127,96,67,39,14,-19,-33,-93,-122,102,8,48,11,-32,-115,-93,-113,100,109,81,52,24,-75,-54,-72,-101,124,87,50,17,-66,-45,-93,-109,103,71,59,9}, 210));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{118,41,114,30,-88,-96,110,36,-30,-40,-66,-120,100,75,102,0,-10,-47,-83,-109,58,63}, 148) + e.getMessage());
        }
    }
}
