package com.statify.app;

import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.json.JSONObject;

/** A three-way merge. The encrypted local baseline contains fingerprints, never old note text. */
final class WritingMerge {
    static final String BASE="writing.baseline";
    private final Map<String,PauseBook.Item> changes=new HashMap<>();
    private final List<PauseBook.Item> erased=new ArrayList<>();
    private final String baseline;
    boolean upload,conflict;

    private static String hash(PauseBook.Item item) throws Exception {
        if(item==null)return "";
        return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256")
                .digest(item.line.getBytes(StandardCharsets.UTF_8)));
    }
    static String snapshot(SharedPreferences prefs,List<PauseBook.Item> rows)throws Exception {
        JSONObject hashes=new JSONObject();
        for(PauseBook.Item row:rows)if(!row.line.isEmpty())hashes.put(row.key(),hash(row));
        return WritingKeys.seal(WritingKeys.device(prefs),WritingKeys.bind(prefs,BASE),hashes.toString());
    }
    private static Map<String,PauseBook.Item> index(List<PauseBook.Item> rows){
        Map<String,PauseBook.Item> notes=new HashMap<>();
        for(PauseBook.Item row:rows)if(!row.line.isEmpty())notes.put(row.key(),row);
        return notes;
    }
    WritingMerge(SharedPreferences prefs,List<PauseBook.Item> local,List<PauseBook.Item> remote)throws Exception{
        String previous=prefs.getString(BASE,null);
        JSONObject prior=previous==null?new JSONObject():new JSONObject(WritingKeys.open(WritingKeys.device(prefs),
                WritingKeys.bind(prefs,BASE),previous));
        Map<String,PauseBook.Item> mine=index(local),theirs=index(remote);
        Set<String> keys=new HashSet<>(mine.keySet());keys.addAll(theirs.keySet());
        for(String key:keys){
            PauseBook.Item here=mine.get(key),there=theirs.get(key);
            String left=hash(here),right=hash(there),before=prior.optString(key,"");
            if(left.equals(right))continue;
            // A local deletion includes a release made while the other phone was editing.
            if(here==null&&(!before.isEmpty()||prefs.contains(WritingBackup.ERASE+key))){upload=true;continue;}
            if(before.equals(left)){
                if(there==null)erased.add(here);
                else changes.put(key,there);
            }else if(before.equals(right))upload=true;
            else conflict=true;
        }
        baseline=snapshot(prefs,remote);
    }
    void apply(PauseBook book,SharedPreferences.Editor edit){
        if(conflict)throw new IllegalStateException();
        for(PauseBook.Item note:changes.values()){
            PauseBook.Item existing=book.item(note.edition,note.thoughtId,note.text);
            book.put(edit,note.bookmark(existing.saved));
        }
        for(PauseBook.Item note:erased){
            PauseBook.Item existing=book.item(note.edition,note.thoughtId,note.text);
            book.put(edit,existing.write(""));
        }
        edit.putString(BASE,baseline);
    }
}
