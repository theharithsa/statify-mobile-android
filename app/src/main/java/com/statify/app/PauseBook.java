package com.statify.app;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.*;
import org.json.JSONException;
import org.json.JSONObject;

/** Account-scoped, device-only bookmarks and writing. Never pass this object to a transport. */
final class PauseBook {
    static final int MAX_LENGTH = 12000;
    static final String PREFIX = "pause.local.";
    private final SharedPreferences data;

    PauseBook(SharedPreferences data) { this.data = data; }

    static final class Item {
        final String edition, thoughtId, text;
        final boolean saved;
        final String line, localId;

        Item(String edition, String thoughtId, String text, boolean saved, String line) {
            this(edition,thoughtId,text,saved,line,"");
        }
        private Item(String edition, String thoughtId, String text, boolean saved, String line, String localId) {
            this.localId=localId;
            this.edition = edition;
            this.thoughtId = thoughtId;
            this.text = text;
            this.saved = saved;
            this.line = line;
        }

        String key() {
            // Never overwrite a note if a different offline thought appears for the same date.
            return PREFIX + edition + "." + (issued() ? thoughtId :
                    UUID.nameUUIDFromBytes(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());
        }
        // Offline or legacy text has no verifiable server association.
        boolean issued() { return !thoughtId.isEmpty(); }
        String publicId(android.content.Context app){
            if(issued())return thoughtId;
            if(!localId.isEmpty())return localId;
            return ThoughtLibrary.originalId(app,text);
        }
        String title(android.content.Context app){return OnlineLibrary.resolve(publicId(app),text);}
        boolean empty() { return !saved && line.isEmpty(); }
        Item bookmark(boolean keep) { return new Item(edition, thoughtId, text, keep, line, localId); }
        Item write(String value) { return new Item(edition, thoughtId, text, saved, clean(value), localId); }
        String encode() throws JSONException {
            return new JSONObject().put("edition", edition).put("thought", thoughtId)
                    .put("text", text).put("localId", localId).put("saved", saved).put("line", line).toString();
        }

        static Item restore(String raw) {
            try {
                JSONObject data = new JSONObject(raw);
                String edition = EditionThought.text(data, "edition", 12);
                if (!validEdition(edition)) return null;
                String id = data.getString("thought");
                if (!id.isEmpty() && !EditionThought.validId(id)) return null;
                String local=data.optString("localId","");
                if(!local.isEmpty()&&(!id.isEmpty()||!EditionThought.validId(local)))return null;
                return new Item(edition, id, EditionThought.text(data, "text", 320),
                        data.getBoolean("saved"), clean(data.getString("line")),local);
            } catch (JSONException | RuntimeException bad) { return null; }
        }
    }

    static boolean validEdition(String id) {
        if (id == null || !id.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}-[13]")) return false;
        try { LocalDate.parse(id.substring(0, 10)); return true; }
        catch (java.time.DateTimeException bad) { return false; }
    }

    static String clean(String text) {
        String line = text.replace("\r\n", "\n").replace('\r','\n')
                .replace('\u2028','\n').replace('\u2029','\n')
                .replaceAll("[\\p{Cc}&&[^\\n\\t]]", "");
        if (line.trim().isEmpty()) return "";
        if (line.length() <= MAX_LENGTH) return line;
        return line.substring(0, Character.isHighSurrogate(line.charAt(MAX_LENGTH-1)) ? MAX_LENGTH-1 : MAX_LENGTH);
    }

    Item item(String edition, String id, String text) {
        Item fresh = new Item(edition, id, text, false, "");
        Item saved = Item.restore(data.getString(fresh.key(), ""));
        if (saved == null || !fresh.key().equals(saved.key())) return fresh;
        // The device-only line visible during launch is independent of a future server result.
        if (!fresh.issued() && !text.equals(saved.text)) return fresh;
        return new Item(edition, id, text, saved.saved, saved.line);
    }

    // Keep the original key and server provenance when the public wording changes.
    Item offline(String edition,String id,String text,android.content.Context app){
        if(id==null||!EditionThought.validId(id))return item(edition,"",text);
        for(Item prior:items()){
            if(!prior.issued()&&edition.equals(prior.edition)&&id.equals(prior.publicId(app)))
                return new Item(edition,"",prior.text,prior.saved,prior.line,id);
        }
        Item local=item(edition,"",text);
        return new Item(edition,"",text,local.saved,local.line,id);
    }

    void store(Item item) { edit(item).apply(); }

    // Do not dismiss private writing or queue a "wrote" mark until the local
    // write is acknowledged. Android changes its in-memory map even on failure.
    boolean storeWriting(Item item) {
        String old = data.getString(item.key(), null);
        try {
            if (edit(item).commit()) return true;
        } catch (RuntimeException unavailable) {
            // Never log the exception or the note.
        }
        data.edit().putString(item.key(), old).apply();
        return false;
    }

    private SharedPreferences.Editor edit(Item item) {
        SharedPreferences.Editor edit = data.edit();
        if (item.empty()) edit.remove(item.key());
        else {
            try { edit.putString(item.key(), item.encode()); }
            catch (JSONException bad) { throw new IllegalArgumentException(bad); }
        }
        return edit;
    }

    List<Item> items() {
        List<Item> result = new ArrayList<>();
        for (Map.Entry<String, ?> row : data.getAll().entrySet()) {
            if (row.getKey().startsWith(PREFIX) && row.getValue() instanceof String) {
                Item item = Item.restore((String)row.getValue());
                if (item != null && row.getKey().equals(item.key()) && !item.empty()) result.add(item);
            }
        }
        return result;
    }

    void clear() {
        SharedPreferences.Editor edit = data.edit();
        for (String key : data.getAll().keySet()) if (key.startsWith(PREFIX)) edit.remove(key);
        edit.apply();
    }
}
