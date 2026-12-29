package com.statify.app;

import android.content.SharedPreferences;
import android.view.WindowManager;
import com.google.android.gms.tasks.Tasks;
import java.util.*;
import java.util.concurrent.*;
import org.junit.*;
import static org.junit.Assert.*;

public final class WritingBackupTest {
    private final AppFlows flow=new AppFlows();
    private SharedPreferences store;
    private PauseBook book;
    private final PauseBook.Item note=new PauseBook.Item("2026-12-24-1","life-004","A thought.",true,"Valid synthetic note 🦋");
    private String frame="", revision="";
    private boolean lost,offline;
    private int sent;
    @Before public void setup(){
        OnlineLibrary.backupHeader("restore-verified-v4");
        flow.start();flow.begin();flow.see("Write");
        store=flow.client.prefs;
        book=new PauseBook(store);
        flow.client.backupTransport=body->{
            Map<String,Object> result=new HashMap<>();
            assertEquals(DeviceSync.device(flow.app,flow.client.uid()),body.get("device"));
            if("backupPut".equals(body.get("op")))assertEquals(6,body.get("notice"));
            if(offline)return LiveClient.failure("offline");
            if("backupRead".equals(body.get("op"))){
                result.put("frame",frame);result.put("revision",revision);return Tasks.forResult(result);
            }
            assertEquals(revision,body.get("previous"));
            assertFalse(body.containsKey("key"));
            assertFalse(body.toString().contains(note.line));
            revision=(String)body.get("revision");
            frame=body.containsKey("frame")?(String)body.get("frame"):"";
            sent++;
            result.put("revision",revision);
            if(lost)return LiveClient.failure("reply lost");
            return Tasks.forResult(result);
        };
    }
    @After public void close(){
        OnlineLibrary.backupHeader(null);
        flow.client.backupTransport=null;
        book.clear();flow.close();
    }
    private String act(String op,String key)throws Exception{
        ArrayBlockingQueue<String> result=new ArrayBlockingQueue<>(1);
        // Production edits arrive on the main loop. Do not unblock the test thread
        // while the completion callback is still checking for another pending save.
        flow.screen.onActivity(a->a.live.client.writingBackup.run(op,key,
                status->a.clock.post(()->result.add(status))));
        String status=result.poll(12,TimeUnit.SECONDS);
        assertNotNull(status);
        return status;
    }
    @Test public void migrateEncryptedOnlyAndAllowLocalRecoveryWithoutUpload()throws Exception{
        store.edit().putString(note.key(),note.encode()).commit();
        book.migrate();
        assertFalse(store.getAll().toString().contains(note.line));
        assertEquals(note.line,book.items().get(0).line);
        long now=System.currentTimeMillis();
        assertTrue(book.release(note,note.line,now));
        assertTrue(book.items().get(0).line.isEmpty());
        assertFalse(store.getAll().toString().contains(note.line));
        String key=ReleasedWriting.clean(flow.app,store).get(0);
        assertTrue(ReleasedWriting.available(key,now+86399999L));
        assertFalse(ReleasedWriting.available(key,now-1));
        assertTrue(book.restoreReleased(key,now+500));
        assertEquals(note.line,book.items().get(0).line);
        assertFalse(store.contains(key));
        assertTrue(book.release(note,note.line,now));
        key=ReleasedWriting.clean(flow.app,store).get(0);
        assertFalse(book.restoreReleased(key,now+86400000L));
        assertFalse(store.contains(key));
        assertTrue(book.items().get(0).line.isEmpty());
        assertEquals(0,sent);
    }
    @Test public void cancellingWhileFirstReadIsPendingNeverStagesOrSends()throws Exception{
        assertTrue(book.storeWriting(note));
        com.google.android.gms.tasks.TaskCompletionSource<Map<String,Object>> read =
                new com.google.android.gms.tasks.TaskCompletionSource<>();
        CountDownLatch started=new CountDownLatch(1);
        flow.client.backupTransport=body->{
            assertEquals("backupRead",body.get("op"));
            started.countDown();
            return read.getTask();
        };
        flow.tap("Settings");flow.tap(DeviceSync.PAGE);flow.tap(WritingBackup.PAGE);
        ArrayBlockingQueue<String> finished=new ArrayBlockingQueue<>(1);
        flow.screen.onActivity(a->flow.client.writingBackup.run("auto","",finished::add));
        assertTrue(started.await(5,TimeUnit.SECONDS));
        flow.tap("Keep writing on this phone");
        Map<String,Object> empty=new HashMap<>();
        empty.put("frame","");empty.put("revision","");
        read.setResult(empty);
        assertEquals(WritingBackup.OFF,finished.poll(8,TimeUnit.SECONDS));
        assertFalse(store.getBoolean(DeviceSync.WRITING,true));
        assertFalse(WritingBackup.enabled(store));assertFalse(store.contains(WritingBackup.OUTBOX));
        assertEquals(note.line,book.items().get(0).line);
    }

    @Test public void cancellingDuringPreparationNeverStagesAKeyOrOutbox()throws Exception{
        assertTrue(book.storeWriting(note));
        java.util.concurrent.atomic.AtomicBoolean staged=new java.util.concurrent.atomic.AtomicBoolean();
        SharedPreferences.OnSharedPreferenceChangeListener watch=(prefs,name)->{
            if(WritingBackup.OUTBOX.equals(name)||WritingBackup.PENDING.equals(name))staged.set(true);
        };
        flow.client.backupTransport=body->{
            assertEquals("backupRead",body.get("op"));
            Map<String,Object> reply=new HashMap<String,Object>(){
                @Override public Object get(Object name){
                    // Queue the tap after the read listener, before the encryption completion listener.
                    if("frame".equals(name))new android.os.Handler(android.os.Looper.getMainLooper())
                            .post(flow.client.writingBackup::keepOnPhone);
                    return super.get(name);
                }
            };
            reply.put("frame","");reply.put("revision","");
            return Tasks.forResult(reply);
        };
        store.registerOnSharedPreferenceChangeListener(watch);
        try{assertEquals(WritingBackup.OFF,act("auto",""));}
        finally{store.unregisterOnSharedPreferenceChangeListener(watch);}
        assertFalse(staged.get());
        assertFalse(store.getBoolean(DeviceSync.WRITING,true));
        assertFalse(WritingBackup.enabled(store));
    }

    @Test public void cancelAfterStagingStopsSerializedDispatchAndRemovesUnsentKey()throws Exception{
        assertTrue(book.storeWriting(note));
        SharedPreferences.OnSharedPreferenceChangeListener stop=(prefs,name)->{
            if(WritingBackup.OUTBOX.equals(name)&&prefs.contains(name))flow.client.writingBackup.keepOnPhone();
        };
        store.registerOnSharedPreferenceChangeListener(stop);
        try{assertEquals(WritingBackup.OFF,act("auto",""));}
        finally{store.unregisterOnSharedPreferenceChangeListener(stop);}
        assertEquals(0,sent);
        assertFalse(store.getBoolean(DeviceSync.WRITING,true));
        assertFalse(WritingBackup.enabled(store));assertFalse(store.contains(WritingBackup.OUTBOX));
    }

    @Test public void alreadySentBackupReceiptPreservesKeyAndHonorsCancellation()throws Exception{
        assertTrue(book.storeWriting(note));
        java.util.function.Function<Map<String,Object>,com.google.android.gms.tasks.Task<Map<String,Object>>> original=flow.client.backupTransport;
        flow.client.backupTransport=body->{
            com.google.android.gms.tasks.Task<Map<String,Object>> receipt=original.apply(body);
            if("backupPut".equals(body.get("op")))flow.client.writingBackup.keepOnPhone();
            return receipt;
        };
        assertTrue(act("auto","").startsWith(WritingBackup.OFF));
        assertEquals(1,sent);
        assertFalse(store.getBoolean(DeviceSync.WRITING,true));
        assertTrue(flow.client.writingBackup.keyAvailable());
        assertFalse(flow.client.writingBackup.pending());
        flow.screen.onActivity(a->flow.client.writingBackup.retry());
        assertEquals(1,sent);
    }

    @Test public void noSignOutWhileAnEncryptedEditIsOnlyOnThisPhone()throws Exception{
        assertTrue(book.storeWriting(note));
        assertTrue(act("auto","").startsWith("Encrypted"));
        offline=true;
        assertTrue(book.storeWriting(note.write("Updated",java.time.LocalDateTime.now())));
        flow.screen.onActivity(a->{
            assertTrue(flow.client.writingBackup.pending());
            a.live.end(a,false);
            assertFalse(a.live.ending);
            assertTrue(flow.client.active());
            assertFalse(flow.client.unregistered);
        });
        assertEquals("Updated",book.items().get(0).line);
        assertTrue(flow.client.writingBackup.pending());
    }

    @Test public void firstKeepCreatesOneKeyAndOtherPhonesNeedItBeforeMerging()throws Exception{
        assertTrue(store.getBoolean(DeviceSync.WRITING,false));
        assertTrue(book.storeWriting(note));
        assertTrue(act("auto","").startsWith("Encrypted"));
        String recovery=flow.client.writingBackup.key();
        assertFalse(store.getAll().toString().contains(recovery));
        assertEquals(1,sent);
        flow.screen.onActivity(a->{
            android.app.AlertDialog dialog=a.confirmAccount(false);
            android.widget.TextView message=dialog.findViewById(android.R.id.message);
            assertTrue(message.getText().toString().contains("permanently lose access"));
            assertEquals("Show key",dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).getText().toString());
            dialog.cancel();
        });
        book.clear();
        PauseBook.Item second=new PauseBook.Item("2026-12-25-3","life-005","Another thought.",false,"Another synthetic note");
        assertTrue(book.storeWriting(second));
        assertTrue(act("auto","").startsWith("Link this phone"));
        assertEquals(1,sent);
        assertTrue(act("restore",recovery).startsWith("Restored"));
        long until=android.os.SystemClock.elapsedRealtime()+6000;
        while(flow.client.writingBackup.pending()&&android.os.SystemClock.elapsedRealtime()<until)
            android.os.SystemClock.sleep(20);
        assertEquals(2,sent);
        assertEquals(2,book.items().size());
        String plain=WritingKeys.open(WritingKeys.recovery(recovery),WritingBackup.aad(flow.client.uid(),revision),frame);
        assertEquals(2,WritingBackup.unpack(plain).size());
        // A deletion on the other phone clears its line but preserves a local bookmark.
        book.setBookmark(note,true);
        revision=UUID.randomUUID().toString();
        frame=WritingKeys.seal(WritingKeys.recovery(recovery),WritingBackup.aad(flow.client.uid(),revision),
                WritingBackup.payload(Collections.singletonList(second)));
        assertEquals("Writing synced.",act("pull",""));
        PauseBook.Item remaining=book.item(note.edition,note.thoughtId,note.text);
        assertTrue(remaining.saved);assertTrue(remaining.line.isEmpty());
        revision=UUID.randomUUID().toString();frame="";
        assertTrue(act("pull","").contains("deleted"));
        assertFalse(store.getBoolean(DeviceSync.WRITING,true));
        flow.screen.onActivity(a->flow.client.writingBackup.refresh());
        assertEquals(2,sent);
    }

    @Test public void onlyCorrectKeyAccountAndRevisionCanRestoreAfterRotation()throws Exception{
        String key=WritingKeys.newRecoveryKey(),second=WritingKeys.newRecoveryKey();
        assertTrue(book.storeWriting(note));
        assertFalse(WritingBackup.enabled(store));
        assertTrue(act("create",key).startsWith("Encrypted"));
        String original=frame;
        assertFalse(store.getAll().toString().contains(key));
        assertTrue(act("rotate",second).startsWith("Encrypted"));
        assertNotEquals(original,frame);
        for(String wrong:new String[]{"wrong/"+revision,flow.client.uid()+"/wrong"}){
            try{WritingKeys.open(WritingKeys.recovery(second),"statify.backup.1/"+wrong,frame);fail();}
            catch(java.security.GeneralSecurityException expected){ /* authenticated */ }
        }
        book.clear();
        assertTrue(act("restore",key).contains("unlock"));
        assertTrue(book.items().isEmpty());
        assertTrue(act("restore",second).startsWith("Restored"));
        assertEquals(note.line,book.items().get(0).line);
        assertTrue(act("delete","").contains("deleted"));
        assertEquals("",frame);assertFalse(WritingBackup.enabled(store));
        assertEquals(note.line,book.items().get(0).line);
    }
    @Test public void droppedReplyAndOfflineReleaseCannotReplayOldWords()throws Exception{
        String code=WritingKeys.newRecoveryKey();
        lost=true;
        assertTrue(act("create",code).contains("pending"));
        lost=false;
        assertTrue(act("sync","").startsWith("Encrypted"));
        assertEquals(1,sent);
        offline=true;
        assertTrue(book.storeWriting(note));
        assertTrue(act("sync","").contains("pending"));
        assertTrue(book.release(note,note.line,System.currentTimeMillis()));
        offline=false;
        assertTrue(act("restore",code).contains("pending"));
        assertTrue(act("sync","").startsWith("Encrypted"));
        String decoded=WritingKeys.open(WritingKeys.recovery(code),WritingBackup.aad(flow.client.uid(),revision),frame);
        assertTrue(WritingBackup.unpack(decoded).isEmpty());
        assertEquals(2,sent);
        assertFalse(flow.client.writingBackup.pending());
    }
    @Test public void closedTrackCannotCreateAnUnverifiedBackupOrLoseLocalRecovery()throws Exception{
        OnlineLibrary.backupHeader(null);
        assertFalse(OnlineLibrary.backupAvailable());
        OnlineLibrary.backupHeader("draft");
        assertFalse(OnlineLibrary.backupAvailable());
        assertTrue(book.release(note,note.line,System.currentTimeMillis()));
        flow.tap("Settings");flow.tap(DeviceSync.PAGE);flow.tap(WritingBackup.PAGE);
        flow.see("Restore to Saved");
        flow.screen.onActivity(a->{
            assertNull(flow.find(a.content,"Generate recovery key"));
            assertNull(flow.find(a.content,"Encrypted backup off"));
        });
        assertTrue(act("create",WritingKeys.newRecoveryKey()).startsWith("New backups"));
        assertEquals(0,sent);
        assertFalse(WritingBackup.enabled(store));
    }
    @Test public void closingEnrollmentDoesNotStrandAnExistingCopy()throws Exception{
        String code=WritingKeys.newRecoveryKey();
        assertTrue(book.storeWriting(note));
        assertTrue(act("create",code).startsWith("Encrypted"));
        book.clear();
        OnlineLibrary.backupHeader(null);
        assertTrue(act("restore",code).startsWith("Restored"));
        assertEquals(note.line,book.items().get(0).line);
        assertTrue(act("delete","").contains("deleted"));
    }
    @Test public void settingsIsSecureAndRecoveryCannotOverwriteNewerWriting(){
        long now=System.currentTimeMillis();
        assertTrue(book.release(note,note.line,now));
        assertTrue(book.storeWriting(note.write("Newer")));
        flow.tap("Settings");flow.tap(DeviceSync.PAGE);flow.tap(WritingBackup.PAGE);
        flow.see("Encrypted writing");flow.see("Delete now");
        flow.screen.onActivity(a->assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0));
        flow.tap("Restore to Saved");
        assertEquals("Newer",book.items().get(0).line);
        assertEquals(1,ReleasedWriting.clean(flow.app,store).size());
        flow.tap("Back");
        flow.screen.onActivity(a->assertEquals(0,a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE));
    }
}
