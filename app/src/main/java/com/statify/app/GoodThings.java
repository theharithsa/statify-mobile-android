package com.statify.app;

import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** Main-thread state. Only a deliberate Yes permits the public file request. */
final class GoodThings {
    private static final String FIRST = "good.first", READY = "good.ready", CHOICE = "good.enabled";
    private static final String SAVED = "good.saved.";
    private final LiveClient client;
    private final SharedPreferences prefs;
    private boolean offering, suppressed;
    private String requestKey;
    private int generation;
    private GoodThing today;
    private Runnable refresh;

    GoodThings(LiveClient client) {
        this.client = client;
        prefs = client.prefs;
    }

    void foreground(Runnable listener) { refresh = listener; }
    void background(boolean rotating) {
        refresh = null;
        if (!rotating) clearSession();
    }

    void clearSession() {
        reset();
        offering = false;
        suppressed = false;
    }

    void reset() {
        generation++;
        requestKey = null;
        today = null;
    }

    // Count explicit pauses on two different edition dates, never a redraw or a failed join.
    void paused(String edition, boolean letGo) {
        if (!client.active()) return;
        if (letGo) {
            suppressed = true;
            offering = false;
            reset();
        }
        if (prefs.contains(CHOICE) || prefs.getBoolean(READY,false)) return;
        if (!PauseBook.validEdition(edition)) return;
        String day = edition.substring(0,10);
        String first = prefs.getString(FIRST,null);
        if (first == null) prefs.edit().putString(FIRST,day).apply();
        else if (!day.equals(first)) {
            prefs.edit().remove(FIRST).putBoolean(READY,true).apply();
            if (refresh != null) refresh.run();
        }
    }

    boolean offer() {
        if (refresh == null || suppressed || !client.active()) return false;
        if (!prefs.contains(CHOICE) && prefs.getBoolean(READY,false)) {
            // Ignoring the question must never become consent or another prompt.
            prefs.edit().remove(READY).putBoolean(CHOICE,false).apply();
            offering = true;
        }
        return offering;
    }

    boolean enabled() { return client.active() && prefs.getBoolean(CHOICE,false); }

    void choose(boolean yes) {
        if (!client.active()) return;
        reset();
        offering = false;
        prefs.edit().remove(FIRST).remove(READY).putBoolean(CHOICE,yes).apply();
    }

    GoodThing forDay(LocalDate day, String zone) {
        if (suppressed || refresh == null || !enabled()) return null;
        String key = client.uid() + "/" + zone + "/" + day;
        if (!key.equals(requestKey)) {
            reset();
            requestKey = key;
            int request = generation;
            String reader = client.uid();
            client.goodThing(day).addOnCompleteListener(task -> {
                if (generation != request || !enabled() || !reader.equals(client.uid())) return;
                today = task.isSuccessful() ? task.getResult() : null;
                if (refresh != null) refresh.run();
            });
        }
        return today;
    }

    boolean saved(GoodThing item) { return prefs.contains(SAVED + item.id); }
    void toggle(GoodThing item) {
        if (!client.active()) return;
        String key = SAVED + item.id;
        if (saved(item)) prefs.edit().remove(key).apply();
        else prefs.edit().putString(key,item.copy()).apply();
    }
    boolean hasSaves() {
        if (!client.active()) return false;
        for (String key : prefs.getAll().keySet()) if (key.startsWith(SAVED)) return true;
        return false;
    }

    List<GoodThing> savedItems() {
        List<GoodThing> items = new ArrayList<>();
        if (!client.active()) return items;
        for (Map.Entry<String,?> row : prefs.getAll().entrySet()) {
            if (!row.getKey().startsWith(SAVED) || !(row.getValue() instanceof String)) continue;
            GoodThing item = GoodThing.read(((String)row.getValue()).getBytes(StandardCharsets.UTF_8),null);
            if (item != null && row.getKey().equals(SAVED + item.id)) items.add(item);
        }
        items.sort((a,b) -> b.day.compareTo(a.day));
        return items;
    }
    void clearSaved() {
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : prefs.getAll().keySet()) if (key.startsWith(SAVED)) edit.remove(key);
        edit.apply();
    }
}
