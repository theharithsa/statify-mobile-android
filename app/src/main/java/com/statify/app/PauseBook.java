package com.statify.app;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.json.JSONException;
import org.json.JSONObject;

/** Account-scoped local items. Only the encrypted backup frame may carry private writing. */
final class PauseBook {
    static final int MAX_LENGTH = 12000;
    static final String PREFIX = "pause.local.";
    private final SharedPreferences data;

    PauseBook(SharedPreferences data) { this.data = data; }

    static final class Item {
        final String edition, thoughtId, text;
        final boolean saved;
        // Public bookmark sync carries display restrictions. The private backup does not.
        final boolean quoteOnly;
        final String line, localId;
        // Local wall clock at the first successful Keep. No location or UTC offset is stored.
        final LocalDateTime keptAt;

        Item(String edition, String thoughtId, String text, boolean saved, String line) {
            this(edition,thoughtId,text,saved,line,"",null,false);
        }
        private Item(String edition, String thoughtId, String text, boolean saved, String line,
                     String localId, LocalDateTime keptAt, boolean quoteOnly) {
            this.quoteOnly=quoteOnly;
            this.localId=localId;
            this.edition = edition;
            this.thoughtId = thoughtId;
            this.text = text;
            this.saved = saved;
            this.line = line;
            this.keptAt = line.isEmpty() ? null : keptAt;
        }

        // A restored public reference is never proof of a server-issued edition.
        static Item restoredBookmark(String edition,String id,String text) {
            return new Item(edition,"",text,true,"",id,null,false);
        }

        String key() {
            // Never overwrite a note if a different offline thought appears for the same date.
            return PREFIX + edition + "." + (issued() ? thoughtId :
                    UUID.nameUUIDFromBytes(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());
        }
        // Offline or legacy text has no verifiable server association.
        boolean tracksEdition() { return issued()&&!ReaderCatalog.id(thoughtId); }
        boolean issued() { return !thoughtId.isEmpty(); }
        String publicId(android.content.Context app){
            if(issued())return thoughtId;
            if(!localId.isEmpty())return localId;
            return ThoughtLibrary.originalId(app,text);
        }
        String title(android.content.Context app){
            String id=publicId(app);
            return ReaderCatalog.id(id)?ReaderCatalog.title(app,id):OnlineLibrary.resolve(id,text);
        }
        boolean empty() { return !saved && line.isEmpty(); }
        LocalDate editionDate(){return LocalDate.parse(edition.substring(0,10));}
        LocalDate writingDate(){return keptAt==null?editionDate():keptAt.toLocalDate();}
        Item restrict() { return quoteOnly?this:new Item(edition, thoughtId, text, saved, line, localId, keptAt, true); }
        Item bookmark(boolean keep) { return new Item(edition, thoughtId, text, keep, line, localId, keptAt, quoteOnly); }
        Item write(String value) { return write(value,null); }
        Item write(String value, LocalDateTime now) {
            LocalDateTime when=line.isEmpty()&&now!=null?now.withSecond(0).withNano(0):keptAt;
            return new Item(edition, thoughtId, text, saved, clean(value), localId, when, quoteOnly);
        }
        String encode() throws JSONException { return encode(false); }
        private String encode(boolean local) throws JSONException {
            JSONObject data=new JSONObject().put("edition", edition).put("thought", thoughtId)
                    .put("text", text).put("localId", localId).put("saved", saved).put("line", line);
            if(local&&quoteOnly)data.put("quoteOnly",true);
            if(keptAt!=null)data.put("keptAt",keptAt.toString());
            return data.toString();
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
                LocalDateTime keptAt=null;
                if(data.has("keptAt")){
                    try { keptAt=LocalDateTime.parse(data.optString("keptAt","")); }
                    catch(java.time.DateTimeException invalid){ /* Keep undated writing readable. */ }
                }
                return new Item(edition, id, EditionThought.text(data, "text", 320),
                        data.getBoolean("saved"), clean(data.getString("line")),local,keptAt,
                        data.has("quoteOnly")&&!Boolean.FALSE.equals(data.opt("quoteOnly")));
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

    private static final String SEALED="sealed1.";
    private Item decode(String key,String raw){
        if(raw.startsWith(SEALED)){
            try{
                raw=WritingKeys.open(WritingKeys.device(data),WritingKeys.bind(data,key),raw.substring(SEALED.length()));
            }catch(Exception locked){return null;}
        }
        return Item.restore(raw);
    }
    boolean hasWriting(){
        for(Map.Entry<String,?> row:data.getAll().entrySet()){
            if(row.getKey().startsWith(PREFIX)&&row.getValue() instanceof String
                    &&((String)row.getValue()).startsWith(SEALED))return true;
        }
        return false;
    }
    void migrate(){
        for(Map.Entry<String,?> entry:data.getAll().entrySet()){
            if(!entry.getKey().startsWith(PREFIX)||!(entry.getValue() instanceof String))continue;
            String raw=(String)entry.getValue();
            if(raw.startsWith(SEALED))continue;
            Item old=Item.restore(raw);
            if(old!=null&&entry.getKey().equals(old.key())&&!old.line.isEmpty()){
                try{edit(old).commit();}catch(RuntimeException locked){return;}
            }
        }
    }
    Item item(String edition, String id, String text) {
        Item fresh = new Item(edition, id, text, false, "");
        Item saved = decode(fresh.key(),data.getString(fresh.key(), ""));
        if (saved == null || !fresh.key().equals(saved.key())) return fresh;
        // The device-only line visible during launch is independent of a future server result.
        if (!fresh.issued() && !text.equals(saved.text)) return fresh;
        return new Item(edition, id, text, saved.saved, saved.line, saved.localId, saved.keptAt, saved.quoteOnly);
    }

    // Keep the original key and server provenance when the public wording changes.
    Item offline(String edition,String id,String text,android.content.Context app){
        if(id==null||!EditionThought.validId(id))return item(edition,"",text);
        for(Item prior:items()){
            if(!prior.issued()&&edition.equals(prior.edition)&&id.equals(prior.publicId(app)))
                return new Item(edition,"",prior.text,prior.saved,prior.line,id,prior.keptAt,prior.quoteOnly);
        }
        Item local=item(edition,"",text);
        return new Item(edition,"",text,local.saved,local.line,id,local.keptAt,local.quoteOnly);
    }

    // A bookmark action can outlive its row. Never restore old words or clear newer ones.
    Item setBookmark(Item shown,boolean keep){
        SharedPreferences.Editor edit=data.edit();
        Item updated=setBookmark(edit,shown,keep);
        edit.apply();
        return updated;
    }

    Item setBookmark(SharedPreferences.Editor edit,Item shown,boolean keep){
        Item current=item(shown.edition,shown.thoughtId,shown.text);
        Item updated=new Item(shown.edition,shown.thoughtId,shown.text,keep,current.line,
                shown.localId,current.keptAt,shown.quoteOnly||current.quoteOnly);
        put(edit,updated);
        return updated;
    }

    void store(Item item) {
        try{edit(item).apply();}catch(IllegalStateException locked){ /* Never overwrite unreadable writing. */ }
    }

    // Do not dismiss private writing or queue a "wrote" mark until the local
    // write is acknowledged. Android changes its in-memory map even on failure.
    boolean storeWriting(Item item) {
        return write(item,null,null);
    }
    boolean release(Item prior,String draft,long now){
        Item released=prior.write(draft,LocalDateTime.now());
        if(released.line.isEmpty())return false;
        String key=ReleasedWriting.name(now);
        try{
            String encoded=WritingKeys.seal(WritingKeys.generate(key,now+ReleasedWriting.DAY),
                    WritingKeys.bind(data,key),released.encode(true));
            if(write(prior.write(""),key,encoded))return true;
        }catch(Exception unavailable){ /* Leave the editor open. */ }
        WritingKeys.forget(key);
        return false;
    }
    boolean restoreReleased(String key,long now){
        Item recovered=ReleasedWriting.recover(data,key,now);
        if(recovered==null)return false;
        Item current=item(recovered.edition,recovered.thoughtId,recovered.text);
        if(!current.line.isEmpty())return false;
        if(!write(recovered.bookmark(current.saved),key,null))return false;
        WritingKeys.forget(key);
        return true;
    }
    private boolean write(Item item,String undo,String value){
        String old = data.getString(item.key(), null);
        String recovery=undo==null?null:data.getString(undo,null);
        String dirty=data.getString(WritingBackup.DIRTY,null);
        String generation=data.getString("writing.generation",null);
        String erase=WritingBackup.ERASE+item.key(), erased=data.getString(erase,null);
        try {
            SharedPreferences.Editor edit=edit(item);
            if(undo!=null)edit.putString(undo,value);
            if(undo==null||value==null||old!=null&&!item(item.edition,item.thoughtId,item.text).line.isEmpty()){
                String changed=UUID.randomUUID().toString();
                edit.putString("writing.generation",changed);
                if(WritingBackup.enabled(data)||data.getBoolean(DeviceSync.WRITING,false)){
                    if(item.line.isEmpty())edit.putString(erase,changed);
                    else edit.remove(erase);
                    if(WritingBackup.enabled(data))edit.putString(WritingBackup.DIRTY,changed);
                }
            }
            if(edit.commit())return true;
        } catch (RuntimeException unavailable) {
            // Never log the exception or the note.
        }
        SharedPreferences.Editor rollback=data.edit().putString(item.key(),old).putString(erase,erased).putString(WritingBackup.DIRTY,dirty).putString("writing.generation",generation);
        if(undo!=null)rollback.putString(undo,recovery);
        rollback.apply();
        return false;
    }

    private SharedPreferences.Editor edit(Item item) {
        return put(data.edit(),item);
    }

    SharedPreferences.Editor put(SharedPreferences.Editor edit,Item item){
        String old=data.getString(item.key(),"");
        if(!old.isEmpty()){
            Item prior=decode(item.key(),old);
            if(prior==null)throw new IllegalStateException();
            if(prior.quoteOnly)item=item.restrict();
        }
        if(item.empty())return edit.remove(item.key());
        try{
            String id=item.issued()?item.thoughtId:item.localId;
            if(!id.isEmpty()&&SavedThought.knownSensitive(data,item,id))item=item.restrict();
            String encoded=item.encode(true);
            if(!item.line.isEmpty())encoded=SEALED+WritingKeys.seal(WritingKeys.device(data),
                    WritingKeys.bind(data,item.key()),encoded);
            return edit.putString(item.key(),encoded);
        }catch(Exception locked){throw new IllegalStateException();}
    }

    List<Item> items(){return items(false);}
    List<Item> items(boolean strict) {

        List<Item> result = new ArrayList<>();
        for (Map.Entry<String, ?> row : data.getAll().entrySet()) {
            if (row.getKey().startsWith(PREFIX) && row.getValue() instanceof String) {
                Item item = decode(row.getKey(),(String)row.getValue());
                if(strict&&(item==null||!row.getKey().equals(item.key())))throw new IllegalStateException();
                if (item != null && row.getKey().equals(item.key()) && !item.empty()) result.add(item);
            }
        }
        return result;
    }

    void clear() {
        SharedPreferences.Editor edit = data.edit();
        WritingKeys.forgetLocal(data);
        for (String key : data.getAll().keySet())
            if(key.startsWith(PREFIX)||key.startsWith("writing."))edit.remove(key);
        edit.apply();
    }
}
