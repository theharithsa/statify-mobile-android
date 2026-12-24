package com.statify.app;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.*;

final class EditionBook {
    private final SharedPreferences data;
    static final int LIMIT = 28;
    EditionBook(SharedPreferences prefs) { data = prefs; }

    static final class Entry {
        final long window;
        final int slot;
        final LocalDate date;
        final Edition.Story story;
        final LiveEdition live;
        Entry(LiveEdition item) {
            live = item;
            window = item.window;
            slot = Math.floorMod(window, 4);
            date = LocalDate.ofEpochDay(Math.floorDiv(window, 4));
            story = item.story;
        }
        boolean sensitive() { return live.sensitive; }
        String voteKey() { return EditionBook.voteKey(live); }
    }

    static long window(LocalDate day, int slot) { return day.toEpochDay() * 4 + slot; }
    Set<String> interests() {
        Set<String> selected = new LinkedHashSet<>(data.getStringSet("interests", Collections.emptySet()));
        selected.retainAll(Arrays.asList(Edition.topics));
        return selected;
    }

    void clearHistory() {
        SharedPreferences.Editor edit = data.edit();
        for (String key : data.getAll().keySet()) {
            if (key.startsWith(LiveEdition.CACHE) || key.startsWith("edition.vote.")) edit.remove(key);
        }
        edit.apply();
    }

    static String voteKey(EditionThought entry) { return "edition.vote." + entry.window; }
    boolean voted(EditionThought entry) { return data.contains(voteKey(entry)); }
    void vote(EditionThought entry, boolean yes) {
        if (!voted(entry) && !entry.sensitive) data.edit().putBoolean(voteKey(entry), yes).apply();
    }
}
