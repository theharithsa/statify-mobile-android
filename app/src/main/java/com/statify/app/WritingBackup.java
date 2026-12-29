package com.statify.app;

import android.content.SharedPreferences;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import com.google.android.gms.tasks.*;
import org.json.*;

/** Account-encrypted writing sync. Only an authenticated phone with the local key can merge notes. */
final class WritingBackup {
    static final String PAGE="Writing & backup";
    static final String DIRTY="writing.changed",WRAP="writing.wrap",REV="writing.revision",
            OUTBOX="writing.outbox",PENDING="writing.pending";
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private final LiveClient client;
    private final SharedPreferences prefs;
    private final PauseBook book;
    static final String ERASE="writing.erase.";
    private static final String NEED_KEY="needs-key";
    private String inFlight;
    private boolean refreshAgain;
    Runnable listener;
    String status="";
    String key() throws Exception {
        if(!allowed(client.uid())||pending()||!enabled(prefs)||DeviceSync.blocked(prefs))
            throw new IllegalStateException();
        return unwrap();
    }
    boolean needsKey(){return NEED_KEY.equals(get(DeviceSync.REMOTE))||(!enabled(prefs)&&"enabled".equals(get(DeviceSync.REMOTE)));}
    String label(){
        if(DeviceSync.blocked(prefs))return "Paused";
        if(!prefs.getBoolean(DeviceSync.WRITING,false))return "";
        return needsKey()?"Restore key":pending()?"Pending":"";
    }
    static boolean enabled(SharedPreferences data){return data.contains(WRAP)||data.contains(PENDING);}
    void reset(){inFlight=null;refreshAgain=false;status="";}
    boolean loading(){return inFlight!=null&&inFlight.equals(get("writing.session"));}
    boolean needsUpload(){
        return DeviceSync.active(prefs,DeviceSync.WRITING)
                &&(pending()||prefs.contains(PENDING)||(!enabled(prefs)&&book.hasWriting()));
    }
    boolean waiting(){return loading()||pending()||(automatic()&&!enabled(prefs)&&book.hasWriting());}
    boolean keyAvailable(){return allowed(client.uid())&&prefs.contains(WRAP)&&!prefs.contains(PENDING)
            &&!DeviceSync.blocked(prefs)&&!needsKey();}
    String recoveryKey() throws Exception{
        if(!keyAvailable())throw new IllegalStateException();
        return unwrap();
    }
    boolean pending(){return prefs.contains(OUTBOX)||prefs.contains(DIRTY);}
    WritingBackup(LiveClient client){
        this.client=client;
        prefs=client.prefs;
        book=new PauseBook(prefs);
    }
    static String payload(List<PauseBook.Item> items) throws Exception {
        JSONArray rows=new JSONArray();
        for(PauseBook.Item item:items)if(!item.line.isEmpty())rows.put(new JSONObject(item.bookmark(false).encode()));
        return new JSONObject().put("version",1).put("notes",rows).toString();
    }
    static List<PauseBook.Item> unpack(String plain) throws Exception {
        JSONObject data=new JSONObject(plain);
        if(data.getInt("version")!=1)throw new JSONException("Version");
        List<PauseBook.Item> items=new ArrayList<>();
        Set<String> keys=new HashSet<>();
        JSONArray rows=data.getJSONArray("notes");
        for(int i=0;i<rows.length();i++){
            PauseBook.Item item=PauseBook.Item.restore(rows.getJSONObject(i).toString());
            if(item==null||item.line.isEmpty()||item.saved||!keys.add(item.key()))throw new JSONException("Invalid backup");
            items.add(item);
        }
        return items;
    }
    static String aad(String user,String revision){return "statify.backup.1/"+user+"/"+revision;}
    private String get(String key){return prefs.getString(key,"");}
    private boolean allowed(String user){return Agreement.current(prefs)&&client.active()&&client.uid().equals(user);}
    private String wrap(String key) throws Exception {
        return WritingKeys.seal(WritingKeys.device(prefs),WritingKeys.bind(prefs,WRAP),key);
    }
    private String unwrap() throws Exception {
        return WritingKeys.open(WritingKeys.device(prefs),WritingKeys.bind(prefs,WRAP),get(prefs.contains(PENDING)?PENDING:WRAP));
    }

    // A paused request never reached the transport. Distinguish that from a lost reply.
    static final class Paused extends IllegalStateException {}
    static final String OFF="Writing sync is off.";
    void keepOnPhone(){
        if(client.active())new WritingReturn(client.app,client.uid()).forget();
        prefs.edit().putBoolean(DeviceSync.WRITING,false).apply();
        refreshAgain=false;
        status=OFF;
    }
    private boolean automatic(){
        return !client.ending&&DeviceSync.active(prefs,DeviceSync.WRITING)&&allowed(client.uid());
    }
    void refresh(){
        if(!automatic())return;
        if(loading()){refreshAgain=true;return;}
        if(prefs.contains(OUTBOX)){retry();return;}
        if(enabled(prefs))run("pull","",null);
        else if(needsKey()&&prefs.getBoolean(DeviceSync.TRUSTED,false)){
            String recovery=new WritingReturn(client.app,client.uid()).read();
            if(!recovery.isEmpty())run("linked",recovery,null);
        }else if(!needsKey()&&OnlineLibrary.backupAvailable()&&book.hasWriting())
            run("auto","",null);
    }
    void retry(){
        if(!automatic())return;
        if(loading()){refreshAgain=true;return;}
        if(prefs.contains(OUTBOX))run("sync","",null);
        else if(pending()||!enabled(prefs))refresh();
    }
    private void clearErasures(SharedPreferences.Editor edit){
        for(String name:prefs.getAll().keySet())if(name.startsWith(ERASE))edit.remove(name);
    }
    // All mutations begin on the main thread. Auth checks run again in the client's
    // serial queue and before accepting any result. Only ciphertext enters that queue.
    void run(String action,String code,Consumer<String> callback){
        String user=client.uid();
        if(loading()||!allowed(user)||client.ending||DeviceSync.blocked(prefs)){
            if(callback!=null)callback.accept("Try again when your account is ready.");
            return;
        }
        boolean linked="linked".equals(action);
        if(linked&&(!automatic()||enabled(prefs)||pending())){
            if(callback!=null)callback.accept("Backup is already set up or paused.");
            return;
        }
        boolean first="create".equals(action)||"auto".equals(action);
        if(first&&!automatic()){
            if(callback!=null)callback.accept(OFF);
            return;
        }
        if(first&&!OnlineLibrary.backupAvailable()){
            if(callback!=null)callback.accept("New backups aren’t available on this build yet.");
            return;
        }
        refreshAgain=false;
        String session=prefs.getString("writing.session",null);
        if(session==null){session=UUID.randomUUID().toString();prefs.edit().putString("writing.session",session).apply();}
        final String token=session;
        inFlight=token;
        Consumer<String> finish=message->{
            if(!token.equals(inFlight))return;
            inFlight=null;
            if(!allowed(user)||!token.equals(get("writing.session")))return;
            status=message;
            if(callback!=null)callback.accept(message);
            if(listener!=null)listener.run();
            if(refreshAgain){refreshAgain=false;refresh();}
        };
        if("restore".equals(action)&&pending()&&!needsKey()){
            finish.accept("Finish the pending change before restoring. A previous copy may contain deleted notes.");return;
        }
        if("sync".equals(action)&&prefs.contains(OUTBOX)){
            reconcile(user,token,finish);return;
        }
        if("sync".equals(action)||"rotate".equals(action)){
            if(!enabled(prefs)||("rotate".equals(action)&&pending())){
                finish.accept("Finish your pending backup before rotating the key.");return;
            }
            send(user,token,action,code,get(REV),finish);
            return;
        }
        String before=get("writing.generation");
        client.backupRequest(user,token,Collections.singletonMap("op","backupRead")).addOnCompleteListener(task->{
            if(first&&!automatic()){finish.accept(OFF);return;}
            if(!task.isSuccessful()||!allowed(user)||!token.equals(get("writing.session"))){
                if(allowed(user)&&token.equals(get("writing.session")))DeviceSync.failure(prefs,task.getException());
                finish.accept("Change pending. Reconnect to finish.");return;
            }
            try{
                String revision=(String)task.getResult().get("revision");
                String frame=(String)task.getResult().get("frame");
                if(revision==null||frame==null)throw new IllegalStateException();
                if("delete".equals(action)){
                    send(user,token,action,"",revision,finish);return;
                }
                boolean auto="auto".equals(action);
                if(auto||"create".equals(action)){
                    if(!frame.isEmpty()){
                        prefs.edit().putString(DeviceSync.REMOTE,NEED_KEY).apply();
                        finish.accept("Link this phone to unlock your writing.");return;
                    }
                    if(auto&&!revision.isEmpty()){
                        retired(finish);return;
                    }
                    if(auto){
                        boolean kept=false;
                        for(PauseBook.Item item:book.items(true))if(!item.line.isEmpty()){kept=true;break;}
                        if(!kept){finish.accept("");return;}
                    }
                    send(user,token,action,auto?WritingKeys.newRecoveryKey():code,revision,finish);return;
                }
                if("pull".equals(action)){
                    if(frame.isEmpty()){
                        if(!revision.isEmpty())retired(finish);
                        else finish.accept("Couldn’t find your backup. Your notes are still on this phone.");
                        return;
                    }
                    if(revision.equals(get(REV))){
                        if(prefs.contains(DIRTY))send(user,token,"sync","",revision,finish);
                        else finish.accept("");
                        return;
                    }
                }else if((!linked&&!"restore".equals(action))||frame.isEmpty()){finish.accept("No backup found for this account.");return;}
                String recovery=code.isEmpty()?unwrap():code;
                Tasks.call(IO,()->{
                    String plain=WritingKeys.open(WritingKeys.recovery(recovery),aad(user,revision),frame);
                    return new WritingMerge(prefs,book.items(true),unpack(plain));
                }).addOnCompleteListener(opened->{
                    if(!allowed(user)||!token.equals(get("writing.session"))){finish.accept("");return;}
                    if(linked&&!automatic()){finish.accept(OFF);return;}
                    if(!opened.isSuccessful()){
                        if("pull".equals(action))prefs.edit().putString(DeviceSync.REMOTE,NEED_KEY).apply();
                        finish.accept("Couldn’t unlock the backup. Check your key and try again.");return;
                    }
                    if(!before.equals(get("writing.generation"))){finish.accept("Your writing changed. Please retry.");return;}
                    try{
                        WritingMerge merge=opened.getResult();
                        if(merge.conflict){
                            finish.accept("A note changed on both phones. No writing was replaced. Match the two versions before syncing.");return;
                        }
                        SharedPreferences.Editor edit=prefs.edit();
                        merge.apply(book,edit);
                        edit.remove(PENDING).remove(OUTBOX).remove(DIRTY).putString(REV,revision).putString(WRAP,wrap(recovery))
                                .putString(DeviceSync.REMOTE,"enabled");
                        if("restore".equals(action))edit.putBoolean(DeviceSync.WRITING,true);
                        if(merge.upload)edit.putString(DIRTY,UUID.randomUUID().toString());
                        else clearErasures(edit);
                        if(!commit(edit))throw new IllegalStateException();
                        new WritingReturn(client.app,user).forget();
                        finish.accept("restore".equals(action)?"Restored. Find your writing in Saved.":"Writing synced.");
                        if(merge.upload)retry();
                    }catch(Exception unavailable){finish.accept("Couldn’t finish restoring. Keep your key and try again.");}
                });
            }catch(Exception invalid){finish.accept("Couldn’t read this backup.");}
        });
    }

    // A remote tombstone must not turn into a new first-device upload.
    private void retired(Consumer<String> finish){
        new WritingReturn(client.app,client.uid()).forget();
        SharedPreferences.Editor edit=prefs.edit().remove(WRAP).remove(PENDING).remove(DIRTY).remove(OUTBOX)
                .remove(REV).remove(WritingMerge.BASE).putBoolean(DeviceSync.WRITING,false).putString(DeviceSync.REMOTE,"disabled");
        clearErasures(edit);
        if(!commit(edit)){finish.accept("Check device storage before leaving.");return;}
        finish.accept("Cloud backup deleted. Device notes are unchanged.");
    }

    // Unknown outcome after a dropped reply. Keep only a revision, never the
    // old frame. A new attempt always encrypts what is still in Saved.
    private void reconcile(String user,String token,Consumer<String> finish){
        client.backupRequest(user,token,Collections.singletonMap("op","backupRead")).addOnCompleteListener(task->{
            if(!task.isSuccessful()||!allowed(user)||!token.equals(get("writing.session"))){
                finish.accept("Change pending. Reconnect to finish.");return;
            }
            try{
                JSONObject job=new JSONObject(get(OUTBOX));
                String now=(String)task.getResult().get("revision");
                String action=job.getBoolean("delete")?"delete":"sync";
                if(job.getString("revision").equals(now)){
                    complete(job,now,finish);return;
                }
                if(!job.getString("previous").equals(now)){
                    if("delete".equals(action)){finish.accept("Another phone changed the backup. Check before deleting it.");return;}
                    // A new revision from elsewhere won the race. Never replay the old snapshot.
                    SharedPreferences.Editor edit=prefs.edit().remove(OUTBOX).remove(PENDING);
                    if(!prefs.contains(WRAP))edit.putString(DeviceSync.REMOTE,NEED_KEY);
                    if(!commit(edit))throw new IllegalStateException();
                    finish.accept("Another phone changed your writing. Checking the latest copy.");
                    refresh();return;
                }
                send(user,token,action,"",now,finish);
            }catch(Exception failed){finish.accept("Couldn’t verify the last backup.");}
        });
    }
    private void complete(JSONObject job,String next,Consumer<String> finish){
        boolean remove=job.optBoolean("delete");
        SharedPreferences.Editor done=prefs.edit().remove(OUTBOX).remove(PENDING);
        if(remove){retired(finish);return;}
        else{
            if(prefs.contains(PENDING))done.putString(WRAP,get(PENDING));
            // The reply may arrive after the reader stopped sync. Preserve access to
            // an accepted snapshot without treating the receipt as a new choice.
            done.putString(REV,next).putString(DeviceSync.REMOTE,"enabled");
            if(job.has("baseline"))done.putString(WritingMerge.BASE,job.optString("baseline"));
            if(job.optString("dirty").equals(get("writing.generation"))){done.remove(DIRTY);clearErasures(done);}
        }
        if(!commit(done)){finish.accept("Check device storage before leaving.");return;}
        if(!prefs.getBoolean(DeviceSync.WRITING,false)){
            finish.accept(OFF+" A copy was already sent. You can delete the cloud backup.");
            return;
        }
        finish.accept("Encrypted backup updated.");
        retry();
    }
    private boolean commit(SharedPreferences.Editor edit){
        // A failed Android commit may already have changed the in-memory map.
        Map<String,?> before=prefs.getAll();
        if(edit.commit())return true;
        SharedPreferences.Editor undo=prefs.edit();
        Set<String> keys=new HashSet<>(before.keySet());
        keys.addAll(prefs.getAll().keySet());
        for(String key:keys)if(key.startsWith("writing.")||key.startsWith(PauseBook.PREFIX))
            undo.putString(key,(String)before.get(key));
        undo.putBoolean(DeviceSync.WRITING,Boolean.TRUE.equals(before.get(DeviceSync.WRITING)));
        undo.putString(DeviceSync.REMOTE,(String)before.get(DeviceSync.REMOTE));
        undo.apply();
        return false;
    }

    private void send(String user,String token,String action,String code,String previous,Consumer<String> finish){
        boolean delete="delete".equals(action);
        String dirty=get("writing.generation");
        String revision=UUID.randomUUID().toString();
        Tasks.call(IO,()->{
            if(!allowed(user)||!token.equals(get("writing.session")))throw new IllegalStateException();
            JSONObject update=new JSONObject().put("previous",previous).put("revision",revision).put("dirty",dirty).put("delete",delete);
            if(delete)return update;
            String key=code.isEmpty()?unwrap():code;
            List<PauseBook.Item> snapshot=book.items(true);
            String json=payload(snapshot);
            update.put("baseline",WritingMerge.snapshot(prefs,snapshot));
            String frame=WritingKeys.seal(WritingKeys.recovery(key),aad(user,revision),json);
            if(frame.length()>5242880)throw new IllegalStateException();
            // Check the new key and full backup before replacing a previous revision.
            if(!json.equals(WritingKeys.open(WritingKeys.recovery(key),aad(user,revision),frame)))throw new IllegalStateException();
            return update.put("frame",frame);
        }).addOnCompleteListener(prepared->{
            if(!delete&&!automatic()){finish.accept(OFF);return;}
            if(!prepared.isSuccessful()||!allowed(user)||!token.equals(get("writing.session"))){
                finish.accept("Backup paused. Check device storage and the 3.75 MiB backup limit.");return;
            }
            try{
                JSONObject job=prepared.getResult();
                boolean remove=!job.has("frame");
                String next=job.getString("revision");
                String ciphertext=(String)job.remove("frame");
                if(!remove&&!dirty.equals(get("writing.generation"))){
                    send(user,token,action,code,previous,finish);return;
                }
                SharedPreferences.Editor stage=prefs.edit().putString(OUTBOX,job.toString());
                if(!code.isEmpty())stage.putString(PENDING,wrap(code));
                if(!commit(stage))throw new IllegalStateException();
                Map<String,Object> body=new HashMap<>();
                body.put("op",remove?"backupDelete":"backupPut");
                body.put("previous",job.getString("previous"));
                body.put("revision",next);
                if(!remove){body.put("frame",ciphertext);body.put("notice",Agreement.VERSION);}
                client.backupRequest(user,token,body).addOnCompleteListener(saved->{
                    if(saved.getException() instanceof Paused&&allowed(user)&&token.equals(get("writing.session"))){
                        if(job.toString().equals(get(OUTBOX))){
                            commit(prefs.edit().remove(OUTBOX).remove(PENDING));
                        }
                        finish.accept(OFF);return;
                    }
                    if(!saved.isSuccessful()||!allowed(user)||!token.equals(get("writing.session"))||
                            !next.equals(saved.getResult().get("revision"))){
                        if(allowed(user)&&token.equals(get("writing.session")))DeviceSync.failure(prefs,saved.getException());
                        finish.accept("Change pending. Reconnect to finish.");return;
                    }
                    complete(job,next,finish);
                });
            }catch(Exception failed){finish.accept("Couldn’t prepare this change. Keep your recovery key.");}
        });
    }
}
