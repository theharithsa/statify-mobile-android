package com.statify.app;

import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** Main-thread state. One switch gates both editions. Private release suppresses this visit. */
final class GoodThings {
    private static final String CHOICE = "good.enabled";
    private static final String SAVED = "good.saved.";
    private final LiveClient client;
    private final SharedPreferences prefs;
    private boolean suppressed;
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
        suppressed = false;
    }

    void reset() {
        generation++;
        requestKey = null;
        today = null;
    }

    void paused(String edition, boolean letGo) {
        if (!letGo || !client.active()) return;
        suppressed = true;
        reset();
        if(refresh!=null)refresh.run();
    }

    boolean enabled() { return client.active() && prefs.getBoolean(CHOICE,true); }
    boolean visible() { return refresh!=null && enabled() && !suppressed; }

    void choose(boolean yes) {
        if (!client.active()) return;
        reset();
        prefs.edit().remove("good.first").remove("good.ready").putBoolean(CHOICE,yes).apply();
    }

    GoodThing forDay(LocalDate day, String zone) {
        if (!visible()) return null;
        DailyCard bundle=DailyCard.library(client.app);
        if(bundle.testWeek(day)||bundle.morning(day)!=null)return bundle.morning(day);
        String key = client.uid() + "/" + zone + "/" + day;
        if (!key.equals(requestKey)) {
            reset();
            requestKey = key;
            int request = generation;
            String reader = client.uid();
            client.goodThing(day).addOnCompleteListener(task -> {
                if (generation != request || !enabled() || !reader.equals(client.uid())) return;
                today = task.isSuccessful() ? task.getResult() : null;
                if(today!=null&&OnlineLibrary.hidden("news",today.id))today=null;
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
        else prefs.edit().putString(key,DailyCard.library(client.app).restore("bundled:"+item.id)!=null?"bundled:"+item.id:item.copy()).apply();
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
            String saved=(String)row.getValue();
            GoodThing item = saved.startsWith("bundled:")?DailyCard.library(client.app).restore(saved):
                    GoodThing.read(saved.getBytes(StandardCharsets.UTF_8),null);
            if (item != null && !OnlineLibrary.hidden("news",item.id) && row.getKey().equals(SAVED + item.id)) items.add(item);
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
