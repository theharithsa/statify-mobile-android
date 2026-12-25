package com.statify.app;

import android.content.SharedPreferences;
import java.util.*;

/** Whitelist the entire wire format. No method takes private writing as an argument. */
final class PauseHistory {
    private static final String GRANT = "history.grant", PENDING = "history.actions";
    static final String REMOVAL = "history.removal";
    private final SharedPreferences prefs;

    PauseHistory(SharedPreferences prefs) { this.prefs = prefs; }
    boolean enabled() { return !grant().isEmpty(); }
    String grant() { return prefs.getString(GRANT, ""); }
    String removal() { return prefs.getString(REMOVAL, ""); }

    static String parseGrant(Object value) {
        if (!(value instanceof String)) return "";
        String id = (String)value;
        return id.matches("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}") ? id : "";
    }

    void restore(Object next) {
        String id = parseGrant(next);
        SharedPreferences.Editor edit = prefs.edit().remove(REMOVAL);
        if (!grant().equals(id)) edit.remove(PENDING);
        if (id.isEmpty()) edit.remove(GRANT);
        else edit.putString(GRANT, id);
        edit.apply();
    }

    void stop(String operation) {
        prefs.edit().remove(GRANT).remove(PENDING).putString(REMOVAL, operation).apply();
    }

    static Map<String,Object> record(String grant, String edition, String action) {
        if (parseGrant(grant).isEmpty() || !PauseBook.validEdition(edition) ||
                !Arrays.asList("heart","minus","save","unsave","wrote","eraseLine","pause").contains(action))
            throw new IllegalArgumentException("Invalid history action");
        Map<String,Object> body = new HashMap<>();
        body.put("op", "record");
        body.put("grant", grant);
        body.put("editionId", edition);
        body.put("action", action);
        return body;
    }

    private Set<String> pending() {
        return new TreeSet<>(prefs.getStringSet(PENDING, Collections.emptySet()));
    }

    void queue(String edition, String action) {
        if (!enabled()) return;
        record(grant(), edition, action);
        Set<String> actions = pending();
        // Keep only the most recent intent per field, even across process death.
        String[] pair = action.equals("pause") ? new String[]{"pause"}
                : action.equals("save") || action.equals("unsave") ? new String[]{"save","unsave"}
                : action.equals("wrote") || action.equals("eraseLine") ? new String[]{"wrote","eraseLine"}
                : new String[]{"heart","minus"};
        for (String old : pair) actions.remove(edition + ":" + old);
        actions.add(edition + ":" + action);
        prefs.edit().putStringSet(PENDING, actions).apply();
    }

    Map<String,Object> next() {
        if (!enabled()) return null;
        for (String entry : pending()) {
            String[] parts = entry.split(":", -1);
            if (parts.length == 2) {
                try { return record(grant(), parts[0], parts[1]); }
                catch (IllegalArgumentException bad) { /* Ignore invalid local queue entries. */ }
            }
        }
        return null;
    }

    void acknowledge(Map<String,Object> body) {
        if (!grant().equals(body.get("grant"))) return;
        Set<String> remaining = pending();
        remaining.remove(body.get("editionId") + ":" + body.get("action"));
        prefs.edit().putStringSet(PENDING, remaining).apply();
    }

    Map<String,String> deviceBookmarks(Object days) {
        if (!enabled()) return Collections.emptyMap();
        Map<String,String> bookmarks = saved(days);
        // A list can precede an unsave in LiveClient's serialized queue. Reconcile
        // when the list arrives, including removals still waiting after a retry.
        Set<String> actions = pending();
        bookmarks.keySet().removeIf(edition -> actions.contains(edition + ":unsave"));
        return bookmarks;
    }

    // Only load public library keys for bookmarks. A "wrote" marker can never reconstruct a line.
    static Map<String,String> saved(Object days) {
        Map<String,String> ids = new TreeMap<>(Comparator.reverseOrder());
        if (!(days instanceof List) || ((List<?>)days).size() > 31) return ids;
        for (Object row : (List<?>)days) {
            if (!(row instanceof Map)) continue;
            Map<?,?> day = (Map<?,?>)row;
            if (!(day.get("slots") instanceof Map)) continue;
            for (String slot : new String[]{"1", "3"}) {
                Object entry = ((Map<?,?>)day.get("slots")).get(slot);
                if (!(entry instanceof Map)) continue;
                Map<?,?> item = (Map<?,?>)entry;
                String id = day.get("date") + "-" + slot;
                if (!PauseBook.validEdition(id) || !id.equals(item.get("editionId")) ||
                        !Boolean.TRUE.equals(item.get("saved")) || !(item.get("thoughtId") instanceof String)) continue;
                String thought = (String)item.get("thoughtId");
                if (EditionThought.validId(thought)) ids.put(id, thought);
            }
        }
        return ids;
    }
}
