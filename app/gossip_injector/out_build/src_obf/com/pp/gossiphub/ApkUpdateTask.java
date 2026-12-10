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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{7,3,-6,-54,-90,-128,108,7,34,10,-13,-51,-82,-114,97,123,30,49,21,-11,-47,-9}, 78));
            return;
        }
        downloading = true;
        if (actionBtn != null) {
            actionBtn.setEnabled(false);
            actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{98,42,19,-19,-50,-82,-127,-101,119,83,59,85,-76,-105}, 38));
        }
        if (bar != null) {
            bar.setIndeterminate(true);
            bar.setProgress(0);
        }
        if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{85,90,58,29,-9,-46,-92,-122,96,74,108,31,-27,-119,-69,-126,116,83,33,17,-84,-113,-18}, 22));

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
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{60,-1,-40,-65,-119,108,26,19,27,-9,-36,-74,-104,126,72}, 125), com.pp.gossiphub.Guard.d(new byte[]{-40,-76,-118,96,89,37,31,-13}, 177));
                    conn.setRequestProperty(com.pp.gossiphub.Guard.d(new byte[]{-109,-106,97,81,111,32,-25,-6,-48,-87}, 198), com.pp.gossiphub.Guard.d(new byte[]{-107,-76,79,106,17,77,42,-18,-39,-67,-113,127,75,119,70,-72,-123}, 197));
                    conn.connect();
                    status = conn.getResponseCode();
                    if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                            || status == 307 || status == 308) {
                        String loc = conn.getHeaderField(com.pp.gossiphub.Guard.d(new byte[]{-43,-41,-76,-105,97,93,60,28}, 153));
                        if (loc != null && !loc.isEmpty()) {
                            url = new URL(url, loc);
                            conn.disconnect();
                            continue;
                        }
                    }
                    break;
                }
                if (status < 200 || status >= 400) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-33,-30,-127,-92,51}, 151) + status);
                }
                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                File dir = act.getCacheDir();
                if (dir == null) dir = act.getExternalFilesDir(null);
                File outApk = new File(dir, com.pp.gossiphub.Guard.d(new byte[]{67,98,14,60,-57,-2,-110,-71,123,78,40,28,-30,-120,-92,-108,104}, 19));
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
                            throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{-3,-67,-124,112,92,38,10,-83,-19,-101,-95,41,78,46,10,-32,-124,-79,-121,98,69,86,40,24,-8,-107}, 180));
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
                            String kb = String.valueOf(fGot / 1024) + com.pp.gossiphub.Guard.d(new byte[]{-103,-109,-75}, 185);
                            statusTv.setText(pct >= 0 ? (com.pp.gossiphub.Guard.d(new byte[]{-22,-94,-101,101,70,38,9,-29,-49,-85,-125,45,12,111,64}, 174) + pct + com.pp.gossiphub.Guard.d(new byte[]{10,110,69}, 47) + kb + ")") : (com.pp.gossiphub.Guard.d(new byte[]{-4,-72,-127,123,88,60,19,-11,-39,-95,-119,35,2,101,74}, 184) + kb));
                        }
                    });
                }
                out.flush();
                out.close();
                out = null;
                in.close();
                in = null;
                if (got < 50000 || (total > 0 && got < total)) {
                    throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{125,61,17,-2,-35,-65,-126,104,88,46,74,-19,-57,-80,-120,105,75,34,6,-95,-120}, 52) + got + (total > 0 ? "/" + total : "") + com.pp.gossiphub.Guard.d(new byte[]{-86,-53,-79,-109,99,86,109,77}, 138));
                }
                try {
                    android.content.pm.PackageInfo archInfo = act.getPackageManager().getPackageArchiveInfo(outApk.getAbsolutePath(), 0);
                    if (archInfo == null) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{99,17,43,95,-1,-49,-65,-109,115,79,61,87,-1,-37,-94,-110,126,88,52,65,-82,-8,-65,-114,42,106,39,23,-1,-123,-111,-79,78,1,102,127,23,-13,-49,-81,-101,117,84,119,0,-4,-43,-13,-112,99,95,56,29,-24,-34,-27}, 34));
                    }
                    int archVer = Build.VERSION.SDK_INT >= 28 ? (int) archInfo.getLongVersionCode() : archInfo.versionCode;
                    android.content.pm.PackageInfo curInfo = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                    int curVer = curInfo != null ? (Build.VERSION.SDK_INT >= 28 ? (int) curInfo.getLongVersionCode() : curInfo.versionCode) : 1;
                    if (archVer < curVer) {
                        throw new Exception(com.pp.gossiphub.Guard.d(new byte[]{100,51,7,-30,-42,-96,-47,81,127,5,77,-27,-40,-22,-122,100,67,35,23,-92,-117,-96}, 55) + archVer + com.pp.gossiphub.Guard.d(new byte[]{110,81,-84,-62,-92,-102,124,70,42,9,-31,-57,-30,-125}, 78) + curVer + com.pp.gossiphub.Guard.d(new byte[]{-89,-125,-20,-65,107,89,104,36,-23,-43,-67,-61,87,115,12,127,17,-17,-100,-82,-118,125,89,35,19,-75,-26,-31,-46,125,89,33,5,-93}, 142));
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
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-126,-29,27,-99,-104,-108,109,87,52,24,-9,-47,-12,-112,125,92,32,3,-21,-39,-87,-54,42,102,56,2,-24,-52,-86,-124,34,72,46,44,10,-4,-48,-73,-97,107,22,121,88}, 96));
                    if (actionBtn != null) {
                        actionBtn.setEnabled(true);
                        actionBtn.setText(com.pp.gossiphub.Guard.d(new byte[]{-64,-48,-3,63,-116,-126,-124,122,92,38,10,-23,-124,-106,-110,101,65,75,59,93,-46,-44,-83}, 48));
                        actionBtn.setOnClickListener(v -> installApk(act, finalApk, statusTv));
                    }
                    installApk(act, finalApk, statusTv);
                });
            } catch (Throwable e) {
                downloading = false;
                final String msg = e.getMessage() == null ? com.pp.gossiphub.Guard.d(new byte[]{-105,-99,102,94,35,1,-20,-56,-21,-116,104,65,43,3,-31}, 211) : e.getMessage();
                act.runOnUiThread(() -> {
                    if (bar != null) bar.setIndeterminate(false);
                    if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-125,26,63,81,101,115,59}, 97) + msg);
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
                if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{16,28,-29,-63,-70,-52,44,99,39,27,-13,-57,-87,-120,35,87,47,11,17,-15,-54,-78,-37,123,73,40,4,-79,-103,-12,-121,122,84,62,79,-6,-52,-68,-53,67,71,59,19,-25,-55,-88,-61,99,70,33,54,16,-77}, 81));
                Intent p = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{94,44,15,-32,-53,-82,-115,61}, 46) + act.getPackageName()));
                act.startActivity(p);
                return;
            }
            try { apk.setReadable(true, false); } catch (Throwable ignored) {}
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= 24) {
                uri = Uri.parse(com.pp.gossiphub.Guard.d(new byte[]{59,24,-8,-63,-79,-99,102,11,127,64}, 88) + act.getPackageName() + com.pp.gossiphub.Guard.d(new byte[]{108,17,-14,-16,-56,-76,-104,126,72,118}, 66) + apk.getName());
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, com.pp.gossiphub.Guard.d(new byte[]{31,-19,-52,-73,-109,122,89,35,31,-6,-38,-4,-124,127,84,97,15,-29,-56,-71,-123,96,76,105,22,-28,-57,-88,-125,102,69,18,63,15,-1,-45,-77,-113,125}, 126));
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
            if (statusTv != null) statusTv.setText(com.pp.gossiphub.Guard.d(new byte[]{-117,18,7,41,93,-117,3,11,15,-13,-21,-33,-79,-112,59,95,43,10,-8,-60,-17,-44}, 105) + e.getMessage());
        }
    }
}
