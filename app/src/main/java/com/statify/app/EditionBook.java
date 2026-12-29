package com.statify.app;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.*;

final class EditionBook {
    private final SharedPreferences data;
    static final int LIMIT = 28;
    EditionBook(SharedPreferences prefs) { data = prefs; }

    static long window(LocalDate day, int slot) { return day.toEpochDay() * 4 + slot; }
    Set<String> categories() {
        Set<String> selected = new LinkedHashSet<>(data.getStringSet("categories", Collections.emptySet()));
        selected.retainAll(Arrays.asList(Edition.categories));
        if (SpaceFacts.open(data) && data.getStringSet("categories", Collections.emptySet()).contains("space"))
            selected.add("space");
        for(String key:ReaderCatalog.IDS)if(data.getStringSet("categories",Collections.emptySet()).contains(key))selected.add(key);
        return selected;
    }

    private void clearCopies(SharedPreferences.Editor edit) {
        for (String key : data.getAll().keySet()) {
            if (key.startsWith(EditionThought.CACHE) || key.startsWith("edition.vote.")) edit.remove(key);
        }
    }

    void changeCity(SharedPreferences.Editor edit) {
        // Seen IDs belong to the reader. A change of clock only ends the current display.
        clearCopies(edit);
        VisibleThought.clear(edit);
        edit.remove("rotation.window");
    }

    void clearHistory() {
        SharedPreferences.Editor edit = data.edit();
        clearCopies(edit);
        for (String key : data.getAll().keySet()) if (key.startsWith("rotation.")) edit.remove(key);
        edit.apply();
    }

    static String voteKey(EditionThought entry) { return "edition.vote." + entry.window; }
    boolean voted(EditionThought entry) { return data.contains(voteKey(entry)); }
    void vote(EditionThought entry, boolean yes) {
        if (!voted(entry) && !entry.sensitive) data.edit().putBoolean(voteKey(entry), yes).apply();
    }
}
