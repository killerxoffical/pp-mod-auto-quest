package com.vareon.gateway;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity implements View.OnClickListener {
    private static final int PERMISSION_REQ_CODE = 101;
    private static final int RINGTONE_PICKER_REQ_CODE = 202;

    private TextView txtStatusHeader;
    private TextView txtHeroTitle;
    private Button btnToggleService;
    private TextView txtStatForwarded;
    private TextView txtStatApproved;
    private TextView txtStatAmount;
    private ImageButton btnRefresh;
    private Button btnTestSms;
    private Button btnScanInbox;
    private EditText editServerUrl;
    private EditText editSecretKey;
    private Button btnSaveConfig;
    private LinearLayout layoutEmptyState;
    private LinearLayout smsFeedContainer;

    private LinearLayout cardLastApproved;
    private TextView txtLastApprTitle;
    private TextView txtLastApprTime;
    private TextView txtLastApprUser;
    private TextView txtLastApprBalances;

    private Button btnToggleAlertSound;
    private TextView txtAlertSoundCurrent;
    private Button btnSoundCash;
    private Button btnSoundBell;
    private Button btnSoundSystem;
    private Button btnSoundPick;
    private Button btnTestAlertSound;

    private GatewayStorage storage;
    private BroadcastReceiver smsProcessedReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        storage = new GatewayStorage(this);

        txtStatusHeader = (TextView) findViewById(R.id.txtStatusHeader);
        txtHeroTitle = (TextView) findViewById(R.id.txtHeroTitle);
        btnToggleService = (Button) findViewById(R.id.btnToggleService);
        txtStatForwarded = (TextView) findViewById(R.id.txtStatForwarded);
        txtStatApproved = (TextView) findViewById(R.id.txtStatApproved);
        txtStatAmount = (TextView) findViewById(R.id.txtStatAmount);
        btnRefresh = (ImageButton) findViewById(R.id.btnRefresh);
        btnTestSms = (Button) findViewById(R.id.btnTestSms);
        btnScanInbox = (Button) findViewById(R.id.btnScanInbox);
        editServerUrl = (EditText) findViewById(R.id.editServerUrl);
        editSecretKey = (EditText) findViewById(R.id.editSecretKey);
        btnSaveConfig = (Button) findViewById(R.id.btnSaveConfig);
        layoutEmptyState = (LinearLayout) findViewById(R.id.layoutEmptyState);
        smsFeedContainer = (LinearLayout) findViewById(R.id.smsFeedContainer);

        cardLastApproved = (LinearLayout) findViewById(R.id.cardLastApproved);
        txtLastApprTitle = (TextView) findViewById(R.id.txtLastApprTitle);
        txtLastApprTime = (TextView) findViewById(R.id.txtLastApprTime);
        txtLastApprUser = (TextView) findViewById(R.id.txtLastApprUser);
        txtLastApprBalances = (TextView) findViewById(R.id.txtLastApprBalances);

        btnToggleAlertSound = (Button) findViewById(R.id.btnToggleAlertSound);
        txtAlertSoundCurrent = (TextView) findViewById(R.id.txtAlertSoundCurrent);
        btnSoundCash = (Button) findViewById(R.id.btnSoundCash);
        btnSoundBell = (Button) findViewById(R.id.btnSoundBell);
        btnSoundSystem = (Button) findViewById(R.id.btnSoundSystem);
        btnSoundPick = (Button) findViewById(R.id.btnSoundPick);
        btnTestAlertSound = (Button) findViewById(R.id.btnTestAlertSound);

        btnToggleService.setOnClickListener(this);
        btnRefresh.setOnClickListener(this);
        btnTestSms.setOnClickListener(this);
        btnScanInbox.setOnClickListener(this);
        btnSaveConfig.setOnClickListener(this);
        btnToggleAlertSound.setOnClickListener(this);
        btnSoundCash.setOnClickListener(this);
        btnSoundBell.setOnClickListener(this);
        btnSoundSystem.setOnClickListener(this);
        btnSoundPick.setOnClickListener(this);
        btnTestAlertSound.setOnClickListener(this);

        // Always show direct Cloudflare D1 endpoint
        editServerUrl.setText(storage.getCloudflareUrl());
        editSecretKey.setText(storage.getSecretKey());

        checkPermissions();

        if (storage.isEnabled()) {
            startGatewayService();
        }

        updateUi();

        smsProcessedReceiver = new LocalSmsReceiver(this);
        IntentFilter filter = new IntentFilter(SmsReceiver.ACTION_SMS_PROCESSED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(smsProcessedReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(smsProcessedReceiver, filter);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (storage != null) {
            storage.ensureDailyReset();
            updateUi();
            triggerApprovedAlertsRefresh();
        }
    }

    private void triggerApprovedAlertsRefresh() {
        if (storage == null) return;
        new Thread(new ApprovedAlertPollWorker(storage)).start();
    }

    private static class ApprovedAlertPollWorker implements Runnable {
        private final GatewayStorage st;
        ApprovedAlertPollWorker(GatewayStorage st) { this.st = st; }
        @Override public void run() { GatewayHttp.pollApprovedAlertsSync(st); }
    }

    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            String[] perms;
            if (Build.VERSION.SDK_INT >= 33) {
                perms = new String[] {
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.READ_SMS,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.POST_NOTIFICATIONS
                };
            } else {
                perms = new String[] {
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.READ_SMS,
                    Manifest.permission.READ_PHONE_STATE
                };
            }

            boolean needsRequest = false;
            for (String p : perms) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                    needsRequest = true;
                    break;
                }
            }

            if (needsRequest) {
                requestPermissions(perms, PERMISSION_REQ_CODE);
            } else {
                requestBatteryExemptionIfNeeded();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQ_CODE) {
            boolean smsOk = Build.VERSION.SDK_INT < 23
                || (checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED);
            if (smsOk) {
                if (storage != null && storage.isEnabled()) {
                    startGatewayService();
                }
                Toast.makeText(this, "All SMS Permissions Granted • Gateway Ready!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Please Allow SMS Permission for Auto Payment Gateway!", Toast.LENGTH_LONG).show();
            }
            requestBatteryExemptionIfNeeded();
            updateUi();
        }
    }

    private void requestBatteryExemptionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                }
            } catch (Throwable ignored) {}
        }
    }

    public void updateUi() {
        storage.ensureDailyReset();
        boolean running = storage.isEnabled();
        if (running) {
            txtHeroTitle.setText("GATEWAY v3.0 ACTIVE");
            txtHeroTitle.setTextColor(0xFF059669);
            txtStatusHeader.setText("Light Pro Bridge • Auto-Resets Daily");
            txtStatusHeader.setTextColor(0xFF059669);
            btnToggleService.setText("Running");
            btnToggleService.setBackgroundResource(R.drawable.badge_pill_green);
        } else {
            txtHeroTitle.setText("GATEWAY PAUSED");
            txtHeroTitle.setTextColor(0xFFDC2626);
            txtStatusHeader.setText("Service Stopped");
            txtStatusHeader.setTextColor(0xFFDC2626);
            btnToggleService.setText("Paused");
            btnToggleService.setBackgroundResource(R.drawable.badge_pill_red);
        }

        txtStatForwarded.setText(String.valueOf(storage.getStatForwarded()));
        txtStatApproved.setText(String.valueOf(storage.getStatApproved()));
        txtStatAmount.setText("৳ " + Math.round(storage.getStatAmount()));

        renderAlertSoundCard();
        renderLastApprovedCard();
        renderSmsFeed();
    }

    private void renderAlertSoundCard() {
        if (btnToggleAlertSound == null || txtAlertSoundCurrent == null) return;
        boolean soundOn = storage.isAlertSoundEnabled();
        btnToggleAlertSound.setText(soundOn ? "Sound ON" : "Muted");
        btnToggleAlertSound.setBackgroundResource(soundOn ? R.drawable.badge_pill_green : R.drawable.badge_pill_red);

        String mode = storage.getAlertSoundMode();
        txtAlertSoundCurrent.setText("Active Tone: " + storage.getAlertSoundLabel() + (soundOn ? "" : " (Muted)"));

        applySoundChipStyle(btnSoundCash, GatewayStorage.SOUND_MODE_CASH.equals(mode));
        applySoundChipStyle(btnSoundBell, GatewayStorage.SOUND_MODE_BELL.equals(mode));
        applySoundChipStyle(btnSoundSystem, GatewayStorage.SOUND_MODE_SYSTEM.equals(mode));
        applySoundChipStyle(btnSoundPick, GatewayStorage.SOUND_MODE_CUSTOM.equals(mode));
    }

    private void applySoundChipStyle(Button btn, boolean active) {
        if (btn == null) return;
        btn.setBackgroundResource(active ? R.drawable.btn_chip_active : R.drawable.btn_chip_light);
        btn.setTextColor(active ? 0xFF4F46E5 : 0xFF334155);
    }

    private void renderLastApprovedCard() {
        if (cardLastApproved == null) return;
        String raw = storage.getLastApprovedAlertJson();
        if (TextUtils.isEmpty(raw)) {
            cardLastApproved.setVisibility(View.GONE);
            return;
        }
        try {
            JSONObject obj = new JSONObject(raw);
            int amt = obj.optInt("amount", 0);
            String method = obj.optString("method", "bKash");
            String trxId = obj.optString("trxId", "");
            String userName = obj.optString("userName", "User");
            String userEmail = obj.optString("userEmail", "");
            double coinsAdded = obj.optDouble("coinsAdded", 0.0);
            double balBefore = obj.optDouble("balanceBefore", 0.0);
            double balAfter = obj.optDouble("balanceAfter", 0.0);
            long createdAt = obj.optLong("createdAt", System.currentTimeMillis());

            String userDisplay = userName;
            if (!TextUtils.isEmpty(userEmail)) {
                userDisplay = (!TextUtils.isEmpty(userName) && !"User".equalsIgnoreCase(userName))
                        ? (userName + " (" + userEmail + ")")
                        : userEmail;
            }
            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.US);
            txtLastApprTitle.setText("✅ ৳" + amt + " Approved • +" + AlertSoundHelper.formatCoin(coinsAdded) + " Coins");
            txtLastApprTime.setText(sdf.format(new Date(createdAt)));
            txtLastApprUser.setText("👤 " + userDisplay + " • " + method + " (" + trxId + ")");
            txtLastApprBalances.setText("💰 Before: " + AlertSoundHelper.formatCoin(balBefore) + " Coins ➔ After: " + AlertSoundHelper.formatCoin(balAfter) + " Coins");
            cardLastApproved.setVisibility(View.VISIBLE);
        } catch (Throwable ignored) {
            cardLastApproved.setVisibility(View.GONE);
        }
    }

    private void renderSmsFeed() {
        if (smsFeedContainer == null) return;
        smsFeedContainer.removeAllViews();

        List<SmsRecord> records = storage.getRecords();
        if (records.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            return;
        }

        layoutEmptyState.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.US);

        for (int i = 0; i < records.size(); i++) {
            SmsRecord rec = records.get(i);
            View card = inflater.inflate(R.layout.item_sms_card, smsFeedContainer, false);

            TextView txtMethod = (TextView) card.findViewById(R.id.txtItemMethod);
            TextView txtTrxId = (TextView) card.findViewById(R.id.txtItemTrxId);
            TextView txtStatus = (TextView) card.findViewById(R.id.txtItemStatus);
            TextView txtAmount = (TextView) card.findViewById(R.id.txtItemAmount);
            TextView txtBalance = (TextView) card.findViewById(R.id.txtItemBalance);
            TextView txtTime = (TextView) card.findViewById(R.id.txtItemTime);

            txtMethod.setText(rec.getMethod());
            if ("Nagad".equalsIgnoreCase(rec.getMethod())) {
                txtMethod.setBackgroundResource(R.drawable.badge_pill_nagad);
            } else if ("Rocket".equalsIgnoreCase(rec.getMethod())) {
                txtMethod.setBackgroundResource(R.drawable.badge_pill_rocket);
            } else {
                txtMethod.setBackgroundResource(R.drawable.badge_pill_bkash);
            }

            txtTrxId.setText(rec.getTrxId());
            txtAmount.setText("৳ " + Math.round(rec.getAmount()));
            txtBalance.setText(rec.getBalance() > 0 ? "Bal: ৳" + Math.round(rec.getBalance()) : "");
            txtTime.setText(sdf.format(new Date(rec.getTimestamp())));

            String st = rec.getStatus();
            txtStatus.setText(st);
            if ("AUTO_APPROVED".equalsIgnoreCase(st)) {
                txtStatus.setBackgroundResource(R.drawable.badge_pill_green);
            } else if ("DUPLICATE".equalsIgnoreCase(st) || "FAILED".equalsIgnoreCase(st) || "RETRY".equalsIgnoreCase(st) || "LOCKED".equalsIgnoreCase(st)) {
                txtStatus.setBackgroundResource(R.drawable.badge_pill_red);
            } else {
                txtStatus.setBackgroundResource(R.drawable.badge_pill_cyan);
            }

            smsFeedContainer.addView(card);
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btnToggleService) {
            boolean newState = !storage.isEnabled();
            storage.setEnabled(newState);
            if (newState) {
                startGatewayService();
                Toast.makeText(this, "Gateway Service Started", Toast.LENGTH_SHORT).show();
            } else {
                stopGatewayService();
                Toast.makeText(this, "Gateway Service Paused", Toast.LENGTH_SHORT).show();
            }
            updateUi();
        } else if (id == R.id.btnRefresh) {
            triggerApprovedAlertsRefresh();
            updateUi();
            Toast.makeText(this, "Feed & Approved Alerts Refreshed", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.btnSaveConfig) {
            String url = editServerUrl.getText().toString().trim();
            String sec = editSecretKey.getText().toString().trim();
            if (!url.isEmpty()) storage.setCloudflareUrl(url);
            if (!sec.isEmpty()) storage.setSecretKey(sec);
            Toast.makeText(this, "Cloudflare D1 Config Saved!", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.btnTestSms) {
            sendTestBkashSms();
        } else if (id == R.id.btnScanInbox) {
            scanAndSyncInboxSms();
        } else if (id == R.id.btnToggleAlertSound) {
            boolean next = !storage.isAlertSoundEnabled();
            storage.setAlertSoundEnabled(next);
            updateUi();
            if (next) AlertSoundHelper.playAlertSound(this, storage, true);
            Toast.makeText(this, next ? "Deposit Alert Sound Enabled" : "Deposit Alert Sound Muted", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.btnSoundCash) {
            storage.setAlertSoundEnabled(true);
            storage.setAlertSoundConfig(GatewayStorage.SOUND_MODE_CASH, "", "Cash Register Chime (Default)");
            updateUi();
            AlertSoundHelper.playAlertSound(this, storage, true);
        } else if (id == R.id.btnSoundBell) {
            storage.setAlertSoundEnabled(true);
            storage.setAlertSoundConfig(GatewayStorage.SOUND_MODE_BELL, "", "Double Alert Bell (Built-in)");
            updateUi();
            AlertSoundHelper.playAlertSound(this, storage, true);
        } else if (id == R.id.btnSoundSystem) {
            storage.setAlertSoundEnabled(true);
            storage.setAlertSoundConfig(GatewayStorage.SOUND_MODE_SYSTEM, "", "Phone Default Notification Tone");
            updateUi();
            AlertSoundHelper.playAlertSound(this, storage, true);
        } else if (id == R.id.btnSoundPick) {
            openRingtonePicker();
        } else if (id == R.id.btnTestAlertSound) {
            previewAlertSoundAndNotif();
        }
    }

    private void openRingtonePicker() {
        try {
            Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Deposit Approved Alert Sound");
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
            String curUri = storage.getAlertSoundUri();
            if (!TextUtils.isEmpty(curUri)) {
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(curUri));
            }
            startActivityForResult(intent, RINGTONE_PICKER_REQ_CODE);
        } catch (Throwable e) {
            Toast.makeText(this, "Sound picker unavailable on this device", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RINGTONE_PICKER_REQ_CODE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (uri != null) {
                String title = "Custom Phone Sound";
                try {
                    Ringtone r = RingtoneManager.getRingtone(this, uri);
                    if (r != null) {
                        String t = r.getTitle(this);
                        if (!TextUtils.isEmpty(t)) title = t;
                    }
                } catch (Throwable ignored) {}
                storage.setAlertSoundEnabled(true);
                storage.setAlertSoundConfig(GatewayStorage.SOUND_MODE_CUSTOM, uri.toString(), title);
                updateUi();
                AlertSoundHelper.playAlertSound(this, storage, true);
                Toast.makeText(this, "Alert Sound Set: " + title, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void previewAlertSoundAndNotif() {
        AlertSoundHelper.playAlertSound(this, storage, true);
        try {
            JSONObject sample = new JSONObject();
            sample.put("trxId", "TEST" + (100000 + new Random().nextInt(900000)));
            sample.put("userName", "Demo User");
            sample.put("userEmail", "demo@gmail.com");
            sample.put("method", "bKash");
            sample.put("amount", 350);
            sample.put("coinsAdded", 50);
            sample.put("balanceBefore", 120);
            sample.put("balanceAfter", 170);
            sample.put("createdAt", System.currentTimeMillis());
            AlertSoundHelper.showDepositApprovedNotification(this, sample);
            Toast.makeText(this, "Playing Alert Sound + Preview Notification!", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }

    private void sendTestBkashSms() {
        String randomTrx = "BKT" + (1000000 + new Random().nextInt(9000000));
        String testMsg = "You have received Tk 21.00 from 01712345678. Fee Tk 0.00. Balance Tk 2,521.00. TrxID " + randomTrx + " at 27/11/2026 19:15";
        SmsRecord rec = SmsParser.parse("bKash", testMsg, System.currentTimeMillis());

        if (rec != null) {
            storage.addRecord(rec);
            updateUi();
            Toast.makeText(this, "Sending Test SMS to Cloudflare D1: " + randomTrx, Toast.LENGTH_SHORT).show();
            GatewayHttp.forwardSms(storage, rec, new TestForwardCallback(this));
        }
    }

    /**
     * Scans recent incoming payment SMS (last 30 mins) AND actually uploads any unsynced ones to Cloudflare D1!
     */
    private void scanAndSyncInboxSms() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS }, PERMISSION_REQ_CODE);
            return;
        }

        Toast.makeText(this, "Scanning & syncing last 30m payment SMS...", Toast.LENGTH_SHORT).show();
        new Thread(new InboxScanWorker(this, storage)).start();
    }

    public void onInboxScanFinished(String toastMsg) {
        runOnUiThread(new ToastAndRefreshMessageTask(this, toastMsg));
    }

    private void startGatewayService() {
        try {
            Intent serviceIntent = new Intent(this, GatewayService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
        } catch (Throwable ignored) {}
    }

    private void stopGatewayService() {
        try {
            Intent serviceIntent = new Intent(this, GatewayService.class);
            stopService(serviceIntent);
        } catch (Throwable ignored) {}
    }

    @Override
    protected void onDestroy() {
        if (smsProcessedReceiver != null) {
            try { unregisterReceiver(smsProcessedReceiver); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    private static class LocalSmsReceiver extends BroadcastReceiver {
        private final MainActivity activity;
        LocalSmsReceiver(MainActivity activity) { this.activity = activity; }
        @Override
        public void onReceive(Context context, Intent intent) {
            activity.runOnUiThread(new UiUpdateTask(activity));
        }
    }

    private static class UiUpdateTask implements Runnable {
        private final MainActivity activity;
        UiUpdateTask(MainActivity activity) { this.activity = activity; }
        @Override public void run() { activity.updateUi(); }
    }

    private static class TestForwardCallback implements GatewayHttp.GatewayCallback {
        private final MainActivity activity;
        TestForwardCallback(MainActivity activity) { this.activity = activity; }
        @Override
        public void onComplete(String trxId, String status, String message) {
            activity.runOnUiThread(new ToastAndRefreshTask(activity, status, message));
        }
    }

    private static class ToastAndRefreshTask implements Runnable {
        private final MainActivity activity;
        private final String status;
        private final String message;
        ToastAndRefreshTask(MainActivity activity, String status, String message) {
            this.activity = activity;
            this.status = status;
            this.message = message;
        }
        @Override
        public void run() {
            activity.updateUi();
            Toast.makeText(activity, "D1 Result: " + status + " (" + message + ")", Toast.LENGTH_LONG).show();
        }
    }

    private static class ToastAndRefreshMessageTask implements Runnable {
        private final MainActivity activity;
        private final String msg;
        ToastAndRefreshMessageTask(MainActivity activity, String msg) {
            this.activity = activity;
            this.msg = msg;
        }
        @Override
        public void run() {
            activity.updateUi();
            Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
        }
    }

    private static class InboxScanWorker implements Runnable {
        private final MainActivity activity;
        private final GatewayStorage storage;

        InboxScanWorker(MainActivity activity, GatewayStorage storage) {
            this.activity = activity;
            this.storage = storage;
        }

        @Override
        public void run() {
            int found = 0;
            int uploaded = 0;
            Cursor cursor = null;
            try {
                long cutoff = System.currentTimeMillis() - (30L * 60L * 1000L);
                Uri inboxUri = Uri.parse("content://sms/inbox");
                cursor = activity.getContentResolver().query(
                    inboxUri,
                    new String[] { "address", "body", "date" },
                    "date >= ?",
                    new String[] { String.valueOf(cutoff) },
                    "date DESC LIMIT 40"
                );
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        String address = cursor.getString(0);
                        String body = cursor.getString(1);
                        long date = cursor.getLong(2);

                        SmsRecord rec = SmsParser.parse(address, body, date);
                        if (rec != null) {
                            found++;
                            if (!storage.isTrxSynced(rec.getTrxId())) {
                                storage.addRecord(rec);
                                GatewayHttp.forwardSmsSync(storage, rec, null);
                                uploaded++;
                            }
                        }
                    }
                    cursor.close();
                    cursor = null;
                }
                cursor = activity.getContentResolver().query(
                    Uri.parse("content://sms"),
                    new String[] { "address", "body", "date" },
                    "type = 1 AND date >= ?",
                    new String[] { String.valueOf(cutoff) },
                    "date DESC LIMIT 40"
                );
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        String address = cursor.getString(0);
                        String body = cursor.getString(1);
                        long date = cursor.getLong(2);

                        SmsRecord rec = SmsParser.parse(address, body, date);
                        if (rec != null && !storage.isTrxSynced(rec.getTrxId())) {
                            found++;
                            storage.addRecord(rec);
                            GatewayHttp.forwardSmsSync(storage, rec, null);
                            uploaded++;
                        }
                    }
                }
                activity.onInboxScanFinished("Found " + found + " SMS • Synced " + uploaded + " new to Cloudflare D1!");
            } catch (Exception e) {
                activity.onInboxScanFinished("Inbox sync error: " + e.getMessage());
            } finally {
                if (cursor != null) {
                    try { cursor.close(); } catch (Throwable ignored) {}
                }
            }
        }
    }
}
