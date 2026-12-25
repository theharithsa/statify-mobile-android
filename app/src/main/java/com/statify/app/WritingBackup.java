package com.statify.app;

import android.content.SharedPreferences;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import com.google.android.gms.tasks.*;
import org.json.*;

/** One opt-in, replaceable encrypted backup. This is not the pause-history queue. */
final class WritingBackup {
    static final String PAGE="Writing & backup";
    static final String DIRTY="writing.changed",WRAP="writing.wrap",REV="writing.revision",
            OUTBOX="writing.outbox",PENDING="writing.pending";
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private final LiveClient client;
    private final SharedPreferences prefs;
    private final PauseBook book;
    private boolean running;
    static boolean enabled(SharedPreferences data){return data.contains(WRAP)||data.contains(PENDING);}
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

    void retry(){
        if(!running&&pending()&&(enabled(prefs)||prefs.contains(OUTBOX)))run("sync","",null);
    }
    // All mutations begin on the main thread. Auth checks run again in the client's
    // serial queue and before accepting any result. Only ciphertext enters that queue.
    void run(String action,String code,Consumer<String> callback){
        String user=client.uid();
        if(running||!allowed(user)){
            if(callback!=null)callback.accept("Try again when your account is ready.");
            return;
        }
        if("create".equals(action)&&!OnlineLibrary.backupAvailable()){
            if(callback!=null)callback.accept("New backups aren’t available on this build yet.");
            return;
        }
        running=true;
        String session=prefs.getString("writing.session",null);
        if(session==null){session=UUID.randomUUID().toString();prefs.edit().putString("writing.session",session).apply();}
        final String token=session;
        Consumer<String> finish=message->{
            running=false;
            if(!allowed(user)||!token.equals(get("writing.session")))return;
            if(callback!=null)callback.accept(message);
        };
        if("restore".equals(action)&&pending()){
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
            if(!task.isSuccessful()||!allowed(user)||!token.equals(get("writing.session"))){
                finish.accept("Couldn’t reach your backup. Please reconnect and try again.");return;
            }
            try{
                String revision=(String)task.getResult().get("revision");
                String frame=(String)task.getResult().get("frame");
                if(revision==null||frame==null)throw new IllegalStateException();
                if("delete".equals(action)){
                    send(user,token,action,"",revision,finish);return;
                }
                if("create".equals(action)){
                    if(!frame.isEmpty()){finish.accept("There’s already a backup. Restore it with your saved key.");return;}
                    send(user,token,action,code,revision,finish);return;
                }
                if(!"restore".equals(action)||frame.isEmpty()){finish.accept("No backup found for this account.");return;}
                Tasks.call(IO,()->unpack(WritingKeys.open(WritingKeys.recovery(code),aad(user,revision),frame)))
                    .addOnCompleteListener(opened->{
                        if(!opened.isSuccessful()||!allowed(user)||!token.equals(get("writing.session"))){
                            finish.accept("Couldn’t unlock the backup. Check your key and try again.");return;
                        }
                        if(!before.equals(get("writing.generation"))){finish.accept("Your writing changed. Please retry.");return;}
                        try{
                            Map<String,PauseBook.Item> local=new HashMap<>();
                            for(PauseBook.Item item:book.items(true))if(!item.line.isEmpty())local.put(item.key(),item);
                            SharedPreferences.Editor edit=prefs.edit();
                            for(PauseBook.Item remote:opened.getResult()){
                                PauseBook.Item prior=book.item(remote.edition,remote.thoughtId,remote.text);
                                if(!prior.line.isEmpty()&&!prior.line.equals(remote.line)){
                                    finish.accept("A note differs on this phone. Nothing was replaced. Restore on a clear device.");return;
                                }
                                local.remove(remote.key());
                                book.put(edit,remote.bookmark(prior.saved));
                            }
                            edit.remove(PENDING).remove(OUTBOX).remove(DIRTY).putString(REV,revision).putString(WRAP,wrap(code));
                            if(!local.isEmpty())edit.putString(DIRTY,UUID.randomUUID().toString());
                            if(!commit(edit))throw new IllegalStateException();
                            finish.accept("Restored. Find your writing in Saved.");
                            retry();
                        }catch(Exception unavailable){finish.accept("Couldn’t finish restoring. Keep your key and try again.");}
                    });
            }catch(Exception invalid){finish.accept("Couldn’t read this backup.");}
        });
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
                    finish.accept("Another device changed this backup. No notes were replaced. Restore on a clear device or delete the cloud copy.");return;
                }
                send(user,token,action,"",now,finish);
            }catch(Exception failed){finish.accept("Couldn’t verify the last backup.");}
        });
    }
    private void complete(JSONObject job,String next,Consumer<String> finish){
        boolean remove=job.optBoolean("delete");
        SharedPreferences.Editor done=prefs.edit().remove(OUTBOX).remove(PENDING);
        if(remove)done.remove(WRAP).remove(REV).remove(DIRTY);
        else{
            if(prefs.contains(PENDING))done.putString(WRAP,get(PENDING));
            done.putString(REV,next);
            if(job.optString("dirty").equals(get("writing.generation")))done.remove(DIRTY);
        }
        if(!commit(done)){finish.accept("Check device storage before leaving.");return;}
        finish.accept(remove?"Cloud backup deleted. Device notes are unchanged.":"Encrypted backup updated.");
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
            String json=payload(book.items(true));
            String frame=WritingKeys.seal(WritingKeys.recovery(key),aad(user,revision),json);
            if(frame.length()>5242880)throw new IllegalStateException();
            // Check the new key and full backup before replacing a previous revision.
            if(!json.equals(WritingKeys.open(WritingKeys.recovery(key),aad(user,revision),frame)))throw new IllegalStateException();
            return update.put("frame",frame);
        }).addOnCompleteListener(prepared->{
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
                    if(!saved.isSuccessful()||!allowed(user)||!token.equals(get("writing.session"))||
                            !next.equals(saved.getResult().get("revision"))){
                        finish.accept("Change pending. Check your connection. If another phone changed the backup, restore with its latest key.");return;
                    }
                    complete(job,next,finish);
                });
            }catch(Exception failed){finish.accept("Couldn’t prepare this change. Keep your recovery key.");}
        });
    }
}
