package com.statify.app;

import android.content.SharedPreferences;

/** Exactly one current-window marker. An ID is enough to pin the reviewed offline text. */
final class VisibleThought {
    static final String KEY = "edition.visible";
    // A single expiry on the current pin. Zero is concealed; never save words or another ID.
    static final String WIDGET_UNTIL = "edition.visibleUntil";
    enum Source { ALERT, ISSUED, LOCAL }

    private static String[] read(SharedPreferences prefs, long window) {
        String[] fields = prefs.getString(KEY, "").split(":", 4);
        if (fields.length == 4 && fields[0].equals(Long.toString(window))
                && fields[3].equals(prefs.getString("id","")) && EditionThought.validId(fields[2])
                && ThoughtLibrary.allowed(fields[2],new EditionBook(prefs).categories())) return fields;
        return null;
    }

    static synchronized String id(SharedPreferences prefs, long window) {
        String[] fields = read(prefs,window);
        return fields == null ? null : fields[2];
    }

    static synchronized boolean local(SharedPreferences prefs, long window) {
        String[] fields = read(prefs,window);
        return fields != null && fields[1].equals(Source.LOCAL.name());
    }

    static synchronized long widgetUntil(SharedPreferences prefs, long window, String id, boolean verifiedCache) {
        String[] pin = read(prefs, window);
        if (pin == null) return Long.MAX_VALUE; // A local preview or a verified cache before opening.
        if (!id.equals(pin[2])) return 0;
        // Older installs and alert-only pins have no proof of sensitivity without the cache.
        long fallback = verifiedCache || Source.LOCAL.name().equals(pin[1]) ? Long.MAX_VALUE : 0;
        return prefs.getLong(WIDGET_UNTIL, fallback);
    }

    static boolean claimIssued(LiveClient client, EditionThought issued) {
        boolean verified = !issued.sensitive && issued.matches(City.restore(client.prefs))
                && issued.thought.equals(ThoughtLibrary.text(client.app, issued.thoughtId))
                && ThoughtLibrary.matches(client.app, issued.thoughtId, issued.window);
        return claim(client.prefs, issued.window, issued.thoughtId, Source.ISSUED, verified ? issued.expiresMs : 0L);
    }

    static boolean claim(SharedPreferences prefs, long window, String id, Source source) {
        return claim(prefs, window, id, source, null);
    }

    // Finish the write before either the Activity or a notification reveals the line.
    // A local association must never be silently promoted into a cloud history target.
    private static synchronized boolean claim(SharedPreferences prefs, long window, String id, Source source,
                                               Long widgetUntil) {
        if (!EditionThought.validId(id) || !ThoughtLibrary.allowed(id,new EditionBook(prefs).categories()))
            return false;
        String[] existing = read(prefs,window);
        if (existing != null) {
            if (source == Source.ALERT || !id.equals(existing[2])) return false;
            if (existing[1].equals(Source.LOCAL.name()) && source == Source.ISSUED) return false;
            if (existing[1].equals(source.name()) &&
                    (widgetUntil == null || widgetUntil == prefs.getLong(WIDGET_UNTIL, -1))) return true;
            // An offline restart can change ISSUED or ALERT to LOCAL. Keep its guard, even
            // when history was cleared, and conceal an older pin with no eligibility proof.
            if (source == Source.LOCAL) widgetUntil = prefs.getLong(WIDGET_UNTIL, 0);
        }
        SharedPreferences.Editor edit = prefs.edit().putString(KEY,window + ":" + source.name() + ":" + id + ":" +
                prefs.getString("id",""));
        if (widgetUntil == null) edit.remove(WIDGET_UNTIL);
        else edit.putLong(WIDGET_UNTIL, widgetUntil);
        return edit.commit();
    }

    static void clear(SharedPreferences.Editor edit) { edit.remove(KEY).remove(WIDGET_UNTIL); }
}
