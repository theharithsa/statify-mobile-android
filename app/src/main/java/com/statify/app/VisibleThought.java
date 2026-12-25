package com.statify.app;

import android.content.SharedPreferences;

/** Exactly one current-window marker. An ID is enough to pin the reviewed offline text. */
final class VisibleThought {
    private static final String KEY = "edition.visible";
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

    // Finish the write before either the Activity or a notification reveals the line.
    // A local association must never be silently promoted into a cloud history target.
    static synchronized boolean claim(SharedPreferences prefs, long window, String id, Source source) {
        if (!EditionThought.validId(id) || !ThoughtLibrary.allowed(id,new EditionBook(prefs).categories()))
            return false;
        String[] existing = read(prefs,window);
        if (existing != null) {
            if (source == Source.ALERT || !id.equals(existing[2])) return false;
            if (existing[1].equals(Source.LOCAL.name()) && source == Source.ISSUED) return false;
            if (existing[1].equals(source.name())) return true;
        }
        return prefs.edit().putString(KEY,window + ":" + source.name() + ":" + id + ":" +
                prefs.getString("id","")).commit();
    }

    static void clear(SharedPreferences.Editor edit) { edit.remove(KEY); }
}
