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
        LiveClient client = LiveClient.get(this);
        if (Agreement.current(client.prefs)) client.refreshToken();
    }

    // For background notification+data payloads FCM uses the manifest defaults and launcher.
    // Use bundled reviewed text only. Never display free-form data or private writing.
    static String preview(Context context, String id) {
        String line = EditionThought.validId(id)
                ? ThoughtLibrary.text(context, id) : null;
        return line == null ? "Your edition is ready." : line;
    }
    static String firstAlert(LiveClient client, String edition, String thought) {
        City city = City.restore(client.prefs);
        if (city == null) return null;
        long window = EditionThought.now(java.time.ZoneId.of(city.zone));
        if (!Edition.id(window).equals(edition) || VisibleThought.id(client.prefs,window) != null)
            return null;
        if (!ThoughtLibrary.matches(client.app,thought,window)) return "Your edition is ready.";
        if (!VisibleThought.claim(client.prefs,window,thought,VisibleThought.Source.ALERT)) return null;
        ThoughtLibrary.record(client.app,client.prefs,window,thought);
        return preview(client.app,thought);
    }

    @Override public void onMessageReceived(RemoteMessage message) {
        if (!Agreement.current(LiveClient.get(this).prefs)) return;
        String editionId = message.getData().get("editionId");
        if (editionId == null || !PauseBook.validEdition(editionId) ||
                !LiveClient.get(this).notifications() || !permitted(this)) return;
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        LiveClient client = LiveClient.get(this);
        String reader = client.uid();
        OnlineLibrary.fetch(getApplicationContext());
        // Background automatic notifications are generic too. A stale line must not leak on the lock screen.
        synchronized (client) {
            if (!client.notifications() || !reader.equals(client.uid())) return;
            String line = firstAlert(client,editionId,message.getData().get("thoughtId"));
            if (line == null) return;
            show(editionId,"Your edition is ready.");
        }
    }

    private void show(String editionId, String line) {
        createChannel(this);
        Intent open = new Intent(this, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("editionId", editionId);
        PendingIntent tap = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.butterfly)
                .setContentTitle("Statify")
                .setContentText(line)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .setTimeoutAfter(3_600_000L)
                .build();
        getSystemService(NotificationManager.class).notify(TAG, 0, notification);
    }
}
