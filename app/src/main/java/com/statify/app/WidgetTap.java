package com.statify.app;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;

import com.statify.app.StatifyWidgets.Kind;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** The private activity alias is the authority. A session fingerprint rejects a launch
 * already in flight across an account change. Never embed the account or words in an intent. */
final class WidgetTap {
    final Kind destination;
    final long window;
    final String id;

    private WidgetTap(Kind destination, long window, String id) {
        this.destination = destination;
        this.window = window;
        this.id = id;
    }

    static ComponentName entry(Context app) {
        return new ComponentName(app.getPackageName(), app.getPackageName() + ".WidgetTap");
    }

    private static String fingerprint(String value) {
        try {
            return Base64.encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)),
                    Base64.NO_WRAP | Base64.URL_SAFE | Base64.NO_PADDING);
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }

    static String session(LiveClient client) {
        return fingerprint(client.uid() + "/" + client.prefs.getLong(Agreement.DATE_KEY, 0));
    }

    private static Uri key(String account, int widget, String action, long window, String id) {
        return Uri.fromParts("statify-widget",
                fingerprint(account + "/" + widget + "/" + action + "/" + window + "/" + id), null);
    }

    static Intent intent(Context app, int widget, Kind destination, WidgetState data) {
        if (destination == Kind.ALL) throw new IllegalArgumentException("Choose a single widget action");
        Kind route = data.ready ? destination : Kind.DAYS;
        String id = route == Kind.DAYS ? "" : data.thoughtId;
        String action = app.getPackageName() + ".widget." + route.action;
        return new Intent(action).setComponent(entry(app))
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                // Extras do not participate in PendingIntent identity. Bind the same values into data.
                .setData(key(data.account, widget, action, data.window, id))
                .putExtra("instance", widget).putExtra("window", data.window).putExtra("lineId", id);
    }

    static PendingIntent open(Context app, int widget, Kind destination, WidgetState data) {
        return PendingIntent.getActivity(app, widget, intent(app, widget, destination, data), PendingIntent.FLAG_IMMUTABLE);
    }

    static boolean isSpace(String id){
        return id!=null&&id.matches("space-[a-z0-9-]{2,64}");
    }

    static WidgetTap read(Context app, Intent intent) {
        if (!entry(app).equals(intent.getComponent())
                || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null;
        String action = intent.getAction();
        Kind destination = null;
        for (Kind kind : Kind.values())
            if (kind != Kind.ALL && (app.getPackageName() + ".widget." + kind.action).equals(action))
                destination = kind;
        if (destination == null) return null;
        int widget = intent.getIntExtra("instance", -1);
        long window = intent.getLongExtra("window", 0);
        String id = intent.getStringExtra("lineId");
        if (widget <= 0 || id == null || !id.isEmpty() && !EditionThought.validId(id) && !isSpace(id)) return null;
        LiveClient client = LiveClient.get(app);
        if (!client.active() || !key(session(client), widget, action, window, id).equals(intent.getData())) return null;
        return new WidgetTap(destination, window, id);
    }
}
