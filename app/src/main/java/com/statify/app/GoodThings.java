package com.statify.app;

import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/** Main-thread state. One switch gates both editions. Private release suppresses this visit. */
final class GoodThings {
    static final String CHOICE = "good.enabled";
    private static final String SAVED = "good.saved.";
    private static final String SAVED_DAY = "good.saved-day.";
    private static final String WISDOM = "wisdom.saved.";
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

    // The save date belongs to the city at the tap, including the hours before 6 am.
    // Older bookmarks have no such date. Never substitute the edition or publication day.
    private String todayInCity() {
        City city = City.restore(prefs);
        return city == null ? "" : LocalDate.now(ZoneId.of(city.zone)).toString();
    }

    private static LocalDate date(Object value) {
        if (!(value instanceof String) || ((String)value).isEmpty()) return null;
        try { return LocalDate.parse((String)value); }
        catch (DateTimeException invalid) { return null; }
    }

    private LocalDate dateFor(String key) {
        try { return date(prefs.getString(key,null)); }
        catch (ClassCastException invalid) { return null; }
    }

    boolean saved(GoodThing item) {
        return client.active() && !OnlineLibrary.hidden("news",item.id) && prefs.contains(SAVED + item.id);
    }
    boolean saved(DailyCard.Wisdom item) {
        return client.active() && !OnlineLibrary.hidden("wisdom",item.id) && prefs.contains(WISDOM + item.id);
    }
    LocalDate savedDay(GoodThing item) { return saved(item) ? dateFor(SAVED_DAY + item.id) : null; }
    LocalDate savedDay(DailyCard.Wisdom item) { return saved(item) ? dateFor(WISDOM + item.id) : null; }

    void toggle(GoodThing item) {
        if (!client.active() || OnlineLibrary.hidden("news",item.id)) return;
        boolean keep = !saved(item);
        String date = keep ? todayInCity() : "";
        SharedPreferences.Editor edit = prefs.edit();
        if (!keep) edit.remove(SAVED + item.id).remove(SAVED_DAY + item.id);
        else {
            String reference = "bundled:" + item.id;
            String copy = DailyCard.library(client.app).restore(reference) != null ? reference : item.copy();
            edit.putString(SAVED + item.id,copy).putString(SAVED_DAY + item.id,date);
        }
        client.saved.change(edit,SavedBookmark.card("news",item.id,date,keep));
    }

    void toggle(DailyCard.Wisdom item) {
        if (!client.active() || OnlineLibrary.hidden("wisdom",item.id)
                || DailyCard.library(client.app).restoreWisdom(item.id) == null) return;
        boolean keep = !saved(item);
        String date = keep ? todayInCity() : "";
        SharedPreferences.Editor edit = prefs.edit();
        if (keep) edit.putString(WISDOM + item.id,date);
        else edit.remove(WISDOM + item.id);
        client.saved.change(edit,SavedBookmark.card("wisdom",item.id,date,keep));
    }

    // Project only public references and validated NASA records. Never echo a remote restore.
    boolean restore(SharedPreferences.Editor edit, SavedBookmark ref, GoodThing story, boolean keep) {
        if ("wisdom".equals(ref.kind)) {
            if (!keep) edit.remove(WISDOM + ref.id);
            else if (DailyCard.library(client.app).restoreWisdom(ref.id) != null)
                edit.putString(WISDOM + ref.id,ref.date);
            else return false;
        } else if (!keep) edit.remove(SAVED + ref.id).remove(SAVED_DAY + ref.id);
        else {
            String copy = "bundled:" + ref.id;
            if (DailyCard.library(client.app).restore(copy) == null) {
                if (story == null || !ref.id.equals(story.id)) return false;
                copy = story.copy();
            }
            edit.putString(SAVED + ref.id,copy).putString(SAVED_DAY + ref.id,ref.date);
        }
        return true;
    }

    boolean hasSaves() {
        return !savedItems().isEmpty() || !savedWisdom().isEmpty();
    }

    List<GoodThing> savedItems() {
        List<GoodThing> items = new ArrayList<>();
        if (!client.active()) return items;
        DailyCard library = DailyCard.library(client.app);
        Map<String,?> records = prefs.getAll();
        for (Map.Entry<String,?> row : records.entrySet()) {
            if (!row.getKey().startsWith(SAVED) || !(row.getValue() instanceof String)) continue;
            String id = row.getKey().substring(SAVED.length());
            if (OnlineLibrary.hidden("news",id)) continue;
            String copy = (String)row.getValue();
            GoodThing item = library.restore("bundled:" + id);
            if (copy.startsWith("bundled:")) {
                if (!copy.equals("bundled:" + id)) continue;
            } else {
                GoodThing original = GoodThing.read(copy.getBytes(StandardCharsets.UTF_8),null);
                if (original == null || !id.equals(original.id)) continue;
                if (item == null) item = original;
            }
            if (item != null) items.add(item);
        }
        items.sort(Comparator.comparing((GoodThing item) -> date(records.get(SAVED_DAY + item.id)),
                Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(item -> item.id));
        return items;
    }

    List<DailyCard.Wisdom> savedWisdom() {
        List<DailyCard.Wisdom> items = new ArrayList<>();
        if (!client.active()) return items;
        DailyCard library = DailyCard.library(client.app);
        Map<String,?> records = prefs.getAll();
        for (String key : records.keySet()) {
            if (!key.startsWith(WISDOM) || !(records.get(key) instanceof String)) continue;
            String id = key.substring(WISDOM.length());
            DailyCard.Wisdom item = library.restoreWisdom(id);
            if (item != null && !OnlineLibrary.hidden("wisdom",id)) items.add(item);
        }
        items.sort(Comparator.comparing((DailyCard.Wisdom item) -> date(records.get(WISDOM + item.id)),
                Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(item -> item.id));
        return items;
    }

    void clearSaved() {
        if (!client.active()) return;
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : prefs.getAll().keySet())
            if (key.startsWith(SAVED) || key.startsWith(SAVED_DAY) || key.startsWith(WISDOM)) edit.remove(key);
        edit.apply();
    }
}
