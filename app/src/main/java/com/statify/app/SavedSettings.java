package com.statify.app;

import android.app.AlertDialog;

/** An independent choice for saved public reading IDs, including wisdom selections. */
final class SavedSettings {
    private static final String TITLE = "Sync saved readings";
    static final String LOCAL_WARNING = "Some bookmarks are only on this phone. Signing out will remove them.";

    static void show(MainActivity a) {
        SavedSync sync = a.live.client.saved;
        if (sync.removing()) {
            a.label("Sync is off on this phone. Reconnect to finish deleting synced readings.",15,a.MUTED,14);
            a.button("Retry deleting synced readings",false,12,sync::refresh);
            return;
        }
        a.switchOption(TITLE,sync::enabled,() -> {
            if (sync.enrolling || !a.live.client.active()) return;
            if (sync.enabled()) {
                a.confirmRemoval("Turn off and delete synced readings?",
                        "This deletes the synced reading list for your account. Device saves, Cloud history and encrypted writing backup stay unchanged.",
                        sync::disable);
            } else confirm(a);
        });
        if (sync.enrolling) a.label("Connecting…",14,a.MUTED,8);
        a.label("Sync up to 4,096 saved thoughts, One good thing stories and wisdom. Available on up to four phones. Private writing has its own encryption key.",14,a.MUTED,12);
        if (sync.failed && !sync.enabled())
            a.label("Couldn’t turn on sync. Check your connection and try again.",14,a.MUTED,12);
        if (sync.enabled()) details(a,sync);
    }

    static AlertDialog confirm(MainActivity a) {
        String user = a.live.client.uid();
        return new AlertDialog.Builder(a,a.dark ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("Sync saved readings?")
                .setMessage("Sync existing and future saved thoughts, One good thing stories and wisdom across signed-in devices? Statify stores their public IDs, dates, editions and any quote-only setting with your account. This may reveal personal interests, including beliefs. Your writing stays separate. You can turn sync off and delete these cloud bookmarks here.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Turn on",(dialog,index) -> {
                    if (user.equals(a.live.client.uid())) a.live.client.saved.enable();
                }).show();
    }

    static void status(MainActivity a) {
        SavedSync sync = a.live.client.saved;
        a.option(TITLE,sync.removing() ? "Deleting…" : sync.enrolling ? "Connecting…" :
                "",() -> a.open(DeviceSync.PAGE));
        if (sync.enabled()) details(a,sync);
        if (sync.removing()) a.label("Your cloud deletion is pending. Reconnect to finish.",14,a.MUTED,12);
    }

    private static void details(MainActivity a,SavedSync sync) {
        if (sync.failed) {
            a.label("Couldn’t sync saved readings. Changes on this phone will retry when you reopen Statify.",14,a.MUTED,12);
            a.button("Retry syncing readings",false,12,sync::refresh);
        } else if (sync.pending()) a.label("Syncing changes from this phone…",14,a.MUTED,12);
        if (sync.hasLocalOnly()) a.label(LOCAL_WARNING,14,a.MUTED,12);
        if (sync.missingCloudItems())
            a.label("Some synced readings aren’t available on this phone.",14,a.MUTED,12);
    }
}
