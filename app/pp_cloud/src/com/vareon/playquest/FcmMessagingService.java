package com.vareon.playquest;

import android.text.TextUtils;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class FcmMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        if (!TextUtils.isEmpty(token)) {
            FcmRegistrar.syncTokenAndTopicsAsync(getApplicationContext(), token);
        }
    }

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        if (remoteMessage == null) return;

        Map<String, String> data = remoteMessage.getData();
        String title = "";
        String message = "";
        String imageUrl = "";
        String notifId = "";

        if (data != null) {
            title = safeStr(data.get("title"));
            message = safeStr(data.get("message"));
            if (TextUtils.isEmpty(message)) {
                message = safeStr(data.get("body"));
            }
            imageUrl = safeStr(data.get("imageUrl"));
            if (TextUtils.isEmpty(imageUrl)) {
                imageUrl = safeStr(data.get("image"));
            }
            notifId = safeStr(data.get("id"));
        }

        RemoteMessage.Notification n = remoteMessage.getNotification();
        if (n != null) {
            if (TextUtils.isEmpty(title)) title = safeStr(n.getTitle());
            if (TextUtils.isEmpty(message)) message = safeStr(n.getBody());
            if (TextUtils.isEmpty(imageUrl) && n.getImageUrl() != null) {
                imageUrl = n.getImageUrl().toString();
            }
        }

        if (TextUtils.isEmpty(notifId)) {
            notifId = safeStr(remoteMessage.getMessageId());
        }
        if (TextUtils.isEmpty(title)) {
            boolean isCloud = getPackageName().contains("cloud");
            title = isCloud ? "PP CLOUD" : "PP QUEST";
        }
        if (TextUtils.isEmpty(message)) return;

        PushHelper.showRichNotification(getApplicationContext(), title, message, imageUrl, notifId);
    }

    private static String safeStr(String s) {
        return s == null ? "" : s.trim();
    }
}
