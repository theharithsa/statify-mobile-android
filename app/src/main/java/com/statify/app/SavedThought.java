package com.statify.app;

import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;

/** Bookmarks reference public editorial content, never a private copy of a reading. */
final class SavedThought {
    private SavedThought() {}

    static String[] reflection(MainActivity host, PauseBook.Item item, String title) {
        if (item.quoteOnly || title == null || !PauseBook.validEdition(item.edition)) return null;
        String id = item.publicId(host);
        // Legacy local rows recover the ID from the original wording. Corrections can
        // change the displayed title, but never change the bookmark or writing key.
        if (id.isEmpty() || OnlineLibrary.hidden("reflection", id)
                || !title.equals(item.title(host)) || !title.equals(ThoughtLibrary.text(host, id))) return null;
        EditionThought current = host.live.current;
        if (current != null && current.sensitive && current.id.equals(item.edition)
                && current.thoughtId.equals(id)) return null;
        if (concealed(host.prefs, item, id, false)) return null;
        String[] pair = Reflection.find(host, title);
        return pair != null && id.equals(pair[0]) ? pair : null;
    }

    // Inspect restrictions before EditionThought.cached can discard an expired copy.
    // Expiry alone does not retire a reviewed public explanation.
    static boolean knownSensitive(SharedPreferences prefs, PauseBook.Item item, String id) {
        return concealed(prefs, item, id, true);
    }

    private static boolean concealed(SharedPreferences prefs, PauseBook.Item item, String id, boolean confirmedOnly) {
        long window = EditionBook.window(item.editionDate(), Integer.parseInt(item.edition.substring(11)));
        String raw = prefs.getString(EditionThought.CACHE + window, null);
        if (raw != null) {
            try {
                JSONObject data = new JSONObject(raw);
                if (id.equals(data.optString("thoughtId"))) {
                    if (Boolean.TRUE.equals(data.opt("sensitive"))) return true;
                    if (!Boolean.FALSE.equals(data.opt("sensitive"))) return !confirmedOnly;
                }
            } catch (JSONException malformed) {
                return !confirmedOnly;
            }
        }
        // A concealed pin may simply lack proof for the launcher. Never make
        // that ambiguity a permanent restriction on this bookmark.
        return !confirmedOnly && id.equals(VisibleThought.id(prefs, window))
                && prefs.getLong(VisibleThought.WIDGET_UNTIL, Long.MAX_VALUE) == 0;
    }
}
