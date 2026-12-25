package com.statify.app;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.*;

/** Local projection of the saved library. Only SavedBookmark values cross the network boundary. */
final class SavedShelf {
    private final LiveClient client;
    private final PauseBook book;
    private final GoodThings cards;
    private Map<String,List<PauseBook.Item>> thoughts;

    SavedShelf(LiveClient client) {
        this.client = client;
        book = new PauseBook(client.prefs);
        cards = new GoodThings(client);
    }

    static SavedBookmark reference(LiveClient client, PauseBook.Item item) {
        String id = item.publicId(client.app);
        if (id.isEmpty()) return null;
        return SavedBookmark.thought(id,item.edition,item.saved,
                item.quoteOnly || SavedThought.knownSensitive(client.prefs,item,id));
    }

    PauseBook.Item bookmark(PauseBook.Item shown, boolean saved) {
        SharedPreferences.Editor edit = client.prefs.edit();
        PauseBook.Item item = book.setBookmark(edit,shown,saved);
        SavedBookmark ref = client.saved.enabled() ? reference(client,item) : null;
        if (ref != null && !saved) project(edit,ref,null,false);
        client.saved.change(edit,ref);
        return item;
    }

    private Map<String,List<PauseBook.Item>> thoughts() {
        if (thoughts == null) {
            thoughts = new HashMap<>();
            for (PauseBook.Item item : book.items(true)) {
                SavedBookmark ref = reference(client,item);
                if (ref != null) thoughts.computeIfAbsent(ref.key(),key -> new ArrayList<>()).add(item);
            }
        }
        return thoughts;
    }

    private static String date(LocalDate day) { return day == null ? "" : day.toString(); }

    // Import existing bookmarks once, only after this device has explicitly opted in.
    // Re-uploading the entire local collection on each visit would undo other devices' removals.
    Map<String,SavedBookmark> existing() {
        Map<String,SavedBookmark> rows = new HashMap<>();
        for (List<PauseBook.Item> group : thoughts().values()) {
            for (PauseBook.Item item : group) {
                if (!item.saved) continue;
                SavedBookmark ref = reference(client,item);
                if (ref != null && !OnlineLibrary.hidden("thought",ref.id)
                        && (ref.quoteOnly || !rows.containsKey(ref.key()))) rows.put(ref.key(),ref);
            }
        }
        for (GoodThing item : cards.savedItems()) {
            SavedBookmark ref = SavedBookmark.card("news",item.id,date(cards.savedDay(item)),true);
            if (ref != null) rows.put(ref.key(),ref);
        }
        for (DailyCard.Wisdom item : cards.savedWisdom()) {
            SavedBookmark ref = SavedBookmark.card("wisdom",item.id,date(cards.savedDay(item)),true);
            if (ref != null) rows.put(ref.key(),ref);
        }
        return rows;
    }

    boolean project(SharedPreferences.Editor edit, SavedBookmark ref, GoodThing story, boolean keep) {
        if (OnlineLibrary.hidden(ref.kind,ref.id)) return !keep;
        if (!ref.thought()) return cards.restore(edit,ref,story,keep);
        List<PauseBook.Item> matches = thoughts().get(ref.key());
        if (matches == null) {
            if (!keep) return true;
            String text = ThoughtLibrary.savedText(client.app,ref.id);
            if (text == null) return false;
            PauseBook.Item item = PauseBook.Item.restoredBookmark(ref.edition(),ref.id,text);
            // A wording collision must never replace a different offline line.
            if (client.prefs.contains(item.key())) return false;
            book.put(edit,ref.quoteOnly ? item.restrict() : item);
            return true;
        }
        // If both an issued and local copy exist, preserve both sets of words and
        // their timestamps. Give the bookmark to just one row, preferring its current home.
        PauseBook.Item target = matches.get(0);
        for (PauseBook.Item item : matches) if (item.saved) target = item;
        for (PauseBook.Item item : matches) {
            boolean mark = keep && item == target;
            if (mark == item.saved && (!mark || !ref.quoteOnly || item.quoteOnly)) continue;
            PauseBook.Item next = item.bookmark(mark);
            book.put(edit,mark && ref.quoteOnly ? next.restrict() : next);
        }
        return true;
    }
}
