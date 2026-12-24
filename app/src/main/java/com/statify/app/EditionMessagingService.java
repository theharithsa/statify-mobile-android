package com.statify.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public final class EditionMessagingService extends FirebaseMessagingService {
    static final String CHANNEL = "statify_editions";
    static final String TAG = "edition";

    static boolean permitted(Context context) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (!manager.areNotificationsEnabled()) return false;
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    static void createChannel(Context context) {
        context.getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, "Statify editions", NotificationManager.IMPORTANCE_DEFAULT));
    }

    @Override public void onNewToken(String token) {
        // Fetch the SDK's current token when our serialized update runs, not an older event's value.
        LiveClient.get(this).refreshToken();
    }

    // For background notification+data payloads FCM uses the manifest defaults and launcher.
    // Never put a headline, city, thought or an externally supplied intent on the lock screen.
    @Override public void onMessageReceived(RemoteMessage message) {
        String editionId = message.getData().get("editionId");
        if (editionId == null || !editionId.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}-[0-3]") ||
                !LiveClient.get(this).notifications() || !permitted(this)) return;
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        createChannel(this);
        Intent open = new Intent(this, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("editionId", editionId);
        PendingIntent tap = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.butterfly)
                .setContentTitle("Statify")
                .setContentText("Your edition is ready.")
                .setContentIntent(tap)
                .setAutoCancel(true)
                .setTimeoutAfter(3_600_000L)
                .build();
        getSystemService(NotificationManager.class).notify(TAG, 0, notification);
    }
}
