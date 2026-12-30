package com.statify.app;

import android.app.Activity;
import android.graphics.Bitmap;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.*;
import static org.junit.Assert.*;

/** Google identity, the credential provider and server are simulated. Login, QR, key wrapping and restore are real. */
public final class DeviceLinkTest {
    private static final String READER="synthetic-reader";
    private static final PauseBook.Item NOTE=new PauseBook.Item(
            "2026-12-24-1","life-004","A thought.",false,"Synthetic writing from another phone.");
    private Relay client;

    private static final class Relay extends LiveClient {
        final List<String> calls=new ArrayList<>();
        final String revision=UUID.randomUUID().toString();
        String account=READER, signedIn="", admission="admitted", challenge, box, frame;
        boolean linked=true;
        int outages;
        String manager;
        Map<?,?> move;
        boolean cancelSave,loseReceipt;
        @Override Task<Map<String,Object>> verifiedChange(Activity unused,String user,Operation op){
            return user.equals(uid())?op.run():failure("Wrong user.");
        }
        @Override Task<Void> saveTransfer(Activity unused,String user,String secret){
            if(cancelSave)return Tasks.forException(new IllegalStateException());
            manager=secret;
            return Tasks.forResult(null);
        }
        @Override Task<String> chooseTransfer(Activity unused,String user){
            return Tasks.forResult(manager);
        }
        private boolean matches(Object raw,String expected){
            try{return raw instanceof String&&move.get(expected).equals(LinkEnvelope.digest((String)raw));}
            catch(Exception failed){return false;}
        }

        Relay(StatifyApp app){super(app);}
        @Override boolean configured(){return true;}
        @Override String uid(){return signedIn;}
        @Override Task<Map<String,Object>> authenticate(Activity unused){
            signedIn=account;
            return Tasks.forResult(EMPTY);
        }
        @Override Task<Map<String,Object>> endSession(Map<String,Object> reply){
            clearReader();
            signedIn="";
            return Tasks.forResult(reply);
        }
        @Override void leaveUnapproved(){signedIn="";}

        @Override Task<Map<String,Object>> call(StatifyEndpoint endpoint,Map<String,Object> body){
            if(!DeviceSync.device(app,uid()).equals(body.get("device")))
                return failure("Missing installation.");
            Map<String,Object> result=new HashMap<>();
            if(endpoint==StatifyEndpoint.UNREGISTER_DEVICE){
                calls.add("unregister");
                if(body.containsKey("move")){
                    move=(Map<?,?>)body.get("move");
                    result.put("moveReady",true);
                }
            }else if("moveRead".equals(body.get("op"))||"moveClaim".equals(body.get("op"))){
                calls.add((String)body.get("op"));
                if(move==null||!matches(body.get("proof"),"locator")||active())return failure("Move denied.");
                if("moveRead".equals(body.get("op"))){
                    result.put("box",move.get("box"));
                    result.put("revision",move.get("revision"));
                }else{
                    if(!matches(body.get("challenge"),"commitment"))return failure("Bad challenge.");
                    result.put("replaced",true);move=null;linked=true;
                    if(loseReceipt)return failure("Interrupted.");
                }
            }else if(endpoint==StatifyEndpoint.GET_PROFILE){
                calls.add("profile");
                if(active()||Agreement.existing(prefs)||body.size()!=3||
                        !Boolean.TRUE.equals(body.get("admission"))||!Integer.valueOf(1).equals(body.get("linkVersion")))
                    return failure("Expected admission before local access.");
                result.put("admission",admission);
                if("link-required".equals(admission))return Tasks.forResult(result);
                result.put("linked",linked);
                result.put("deviceAllowed",linked);
                result.put("limit",DeviceSync.LIMIT);
                result.put("removed",false);
                result.put("writing",frame==null?"new":"enabled");
            }else if(endpoint==StatifyEndpoint.PAUSE_HISTORY&&"linkClaim".equals(body.get("op"))){
                calls.add("claim");
                if(active()||Agreement.existing(prefs)||body.size()!=3||box==null||!challenge.equals(body.get("challenge")))
                    return failure("Expected only a single-use claim.");
                result.put("box",box);
                box=null;
            }else if(endpoint==StatifyEndpoint.PAUSE_HISTORY&&"savedEnable".equals(body.get("op"))){
                if(!active()||!Boolean.TRUE.equals(body.get("automatic")))return failure("Expected admitted reader.");
                calls.add("bookmarks");
                Map<String,Object> bookmark=SavedBookmark.thought(NOTE.thoughtId,NOTE.edition,true,false).wire();
                bookmark.remove("saved");
                result.put("enabled",true);
                result.put("grant",UUID.randomUUID().toString());
                result.put("items",Collections.singletonList(bookmark));
            }else if(endpoint==StatifyEndpoint.PAUSE_HISTORY&&"backupRead".equals(body.get("op"))){
                calls.add("read");
                if(outages-->0)return failure("Interrupted read.");
                if(!active()||body.size()!=2||frame==null)return failure("Unexpected backup read.");
                result.put("revision",revision);
                result.put("frame",frame);
            }else{
                calls.add("unexpected");
                return failure("Unexpected request.");
            }
            return Tasks.forResult(result);
        }
    }

    @Before public void start(){
        client=new Relay(ApplicationProvider.getApplicationContext());
        client.clearReader();
        assertTrue(Agreement.accept(client.prefs));
    }

    @After public void close(){
        new WritingReturn(client.app,READER).forget();
        client.clearReader();
    }

    private Map<String,Object> finish(Task<Map<String,Object>> login)throws Exception{
        try{return Tasks.await(login,15,TimeUnit.SECONDS);}
        finally{InstrumentationRegistry.getInstrumentation().waitForIdleSync();}
    }

    private void noAccess(){
        assertFalse(client.active());
        assertFalse(Agreement.existing(client.prefs));
        assertTrue(client.uid().isEmpty());
        assertFalse(WritingBackup.enabled(client.prefs));
        assertTrue(new PauseBook(client.prefs).items().isEmpty());
    }

    private void rejects(Task<Map<String,Object>> login)throws Exception{
        try{finish(login);fail("Unexpected admission.");}
        catch(ExecutionException expected){noAccess();}
    }

    private String linkedThenSignedOut()throws Exception{
        String key;
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            key=approve(receiver);
            finish(client.login(null,receiver));
        }
        assertTrue(client.writingBackup.keyAvailable());
        client.ending=true;
        finish(client.signOut());
        client.ending=false;
        noAccess();
        assertTrue(client.prefs.getAll().isEmpty());
        String disk=client.app.getSharedPreferences("statify-installation",0).getAll().toString();
        assertFalse(disk.contains(key));
        assertFalse(disk.contains(NOTE.line));
        Relay fresh=new Relay(ApplicationProvider.getApplicationContext());
        fresh.frame=WritingKeys.seal(WritingKeys.recovery(key),WritingBackup.aad(READER,fresh.revision),
                WritingBackup.payload(Collections.singletonList(NOTE)));
        client=fresh;
        assertTrue(Agreement.accept(client.prefs));
        return key;
    }

    @Test public void returningAccountRestoresLatestWritingWithoutAnotherScan()throws Exception{
        String key=linkedThenSignedOut();
        finish(client.signIn(null));
        assertEquals(Arrays.asList("profile","read"),client.calls);
        assertTrue(key.equals(client.writingBackup.key()));
        assertEquals(NOTE.line,new PauseBook(client.prefs).items().get(0).line);
        assertTrue(new WritingReturn(client.app,READER).read().isEmpty());
        assertFalse(client.prefs.getAll().toString().contains(key));
    }

    @Test public void returnCannotResurrectWritingDeletedOnAnotherPhone()throws Exception{
        String key=linkedThenSignedOut();
        client.frame=WritingKeys.seal(WritingKeys.recovery(key),WritingBackup.aad(READER,client.revision),
                WritingBackup.payload(Collections.emptyList()));
        finish(client.signIn(null));
        assertTrue(client.writingBackup.keyAvailable());
        assertTrue(new PauseBook(client.prefs).items().isEmpty());
    }

    @Test public void returnRequiresSameAccountAdmissionAndSyncChoice()throws Exception{
        linkedThenSignedOut();
        client.account="other-reader";
        client.admission="admitted";
        finish(client.signIn(null));
        assertFalse(client.writingBackup.keyAvailable());
        assertTrue(new PauseBook(client.prefs).items().isEmpty());
        client.clearReader();
        client.account=READER;
        assertTrue(Agreement.accept(client.prefs,false));
        finish(client.signIn(null));
        assertFalse(client.writingBackup.keyAvailable());
        assertTrue(new PauseBook(client.prefs).items().isEmpty());
        assertTrue(new WritingReturn(client.app,READER).available());
        client.clearReader();
        assertTrue(Agreement.accept(client.prefs));
        client.admission="link-required";
        finish(client.signIn(null));
        noAccess();
        assertFalse(new WritingReturn(client.app,READER).available());
        assertEquals(Arrays.asList("profile","profile","profile"),client.calls);
    }

    private void checkCombinedShelf()throws Exception{
        java.util.concurrent.CountDownLatch loaded=new java.util.concurrent.CountDownLatch(1);
        client.saved.listener=()->{if(!client.saved.loading())loaded.countDown();};
        InstrumentationRegistry.getInstrumentation().runOnMainSync(client.saved::connect);
        assertTrue(loaded.await(10,TimeUnit.SECONDS));
        assertTrue(client.saved.enabled());
        List<PauseBook.Item> items=new PauseBook(client.prefs).items();
        assertEquals(1,items.size());
        assertTrue(items.get(0).saved);
        assertEquals(NOTE.line,items.get(0).line);
    }

    private String prepareMove()throws Exception{
        String key;
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            key=approve(receiver);
            finish(client.login(null,receiver));
        }
        client.ending=true;
        finish(client.moveOut(null));
        client.ending=false;
        noAccess();
        assertNotNull(client.manager);
        assertNotNull(client.move);
        assertEquals(148,((String)client.move.get("box")).length());
        for(String privateValue:Arrays.asList(client.manager,key,NOTE.line))
            assertFalse(client.move.toString().contains(privateValue));
        // Simulate a clean installation without access to the source Keystore slot.
        new WritingReturn(client.app,READER).forget();
        String source=DeviceSync.device(client.app,READER);
        assertTrue(client.app.getSharedPreferences("statify-installation",0).edit().clear().commit());
        assertNotEquals(source,DeviceSync.device(client.app,READER));
        assertTrue(Agreement.accept(client.prefs));
        client.linked=false;
        return key;
    }

    @Test public void signedOutSourceRestoresNoteAndBookmarkOnCleanInstallation()throws Exception{
        String key=prepareMove();
        finish(client.restorePhone(null));
        checkCombinedShelf();
        assertTrue(key.equals(client.writingBackup.key()));
        assertFalse(client.prefs.getAll().toString().contains(client.manager));
        assertEquals(Arrays.asList("claim","profile","read","unregister","moveRead","moveClaim",
                "profile","read","bookmarks"),client.calls);
        assertNull(client.move);
    }

    @Test public void cancelledCredentialSaveKeepsReaderSignedIn()throws Exception{
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            approve(receiver);finish(client.login(null,receiver));
        }
        client.cancelSave=true;
        try{finish(client.moveOut(null));fail("Unexpected sign-out.");}
        catch(ExecutionException expected){assertTrue(client.active());}
        assertTrue(client.writingBackup.keyAvailable());
        assertFalse(client.calls.contains("unregister"));
        assertEquals(NOTE.line,new PauseBook(client.prefs).items().get(0).line);
        client.prefs.edit().putBoolean(WritingBackup.DIRTY,true).commit();
        assertFalse(client.moveReady());
    }

    @Test public void invalidTransferOrWrongGoogleAccountCannotClaim()throws Exception{
        prepareMove();
        String right=client.manager;
        client.manager=WritingKeys.newRecoveryKey();
        rejects(client.restorePhone(null));
        client.manager=right;client.account="another-reader";
        rejects(client.restorePhone(null));
        client.account=READER;
        Map<String,Object> corrupt=new HashMap<>();
        client.move.forEach((k,v)->corrupt.put((String)k,v));
        corrupt.put("revision",UUID.randomUUID().toString());
        client.move=corrupt;
        rejects(client.restorePhone(null));
        assertFalse(client.calls.contains("moveClaim"));
    }

    @Test public void droppedClaimReplyCanResumeThroughNormalGoogleLogin()throws Exception{
        prepareMove();
        client.loseReceipt=true;
        rejects(client.restorePhone(null));
        finish(client.signIn(null));
        checkCombinedShelf();
    }

    @Test public void bookmarksOnlyMoveDoesNotCreateWritingKey()throws Exception{
        finish(client.signIn(null));
        finish(client.moveOut(null));
        assertTrue(Agreement.accept(client.prefs));
        finish(client.restorePhone(null));
        assertFalse(client.writingBackup.keyAvailable());
        assertTrue(client.active());
        assertFalse(client.calls.contains("read"));
    }

    @Test public void linkedAndReturningPhonesGetBookmarkAndNoteTogether()throws Exception{
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            approve(receiver);
            finish(client.login(null,receiver));
        }
        checkCombinedShelf();
        finish(client.signOut());
        assertTrue(Agreement.accept(client.prefs));
        finish(client.signIn(null));
        checkCombinedShelf();
        assertEquals(Arrays.asList("claim","profile","read","bookmarks","unregister",
                "profile","read","bookmarks"),client.calls);
    }

    @Test public void interruptedReturnCanRetryWithoutLosingTheKey()throws Exception{
        linkedThenSignedOut();
        client.outages=2;
        assertEquals(Boolean.TRUE,finish(client.signIn(null)).get("writingRecovery"));
        assertFalse(client.writingBackup.keyAvailable());
        client.prefs.edit().putBoolean(DeviceSync.TRUSTED,true).apply();
        java.util.concurrent.CountDownLatch done=new java.util.concurrent.CountDownLatch(1);
        client.writingBackup.listener=done::countDown;
        InstrumentationRegistry.getInstrumentation().runOnMainSync(client.writingBackup::refresh);
        assertTrue(done.await(10,TimeUnit.SECONDS));
        assertTrue(client.writingBackup.keyAvailable());
        assertEquals(NOTE.line,new PauseBook(client.prefs).items().get(0).line);
    }

    @Test public void firstPhoneSignsInAfterAdmissionWithoutScanning()throws Exception{
        assertEquals("admitted",finish(client.signIn(null)).get("admission"));
        assertTrue(client.active());
        assertTrue(DeviceSync.active(client.prefs,DeviceSync.WRITING));
        assertTrue(DeviceSync.active(client.prefs,DeviceSync.SAVES));
        assertEquals(Collections.singletonList("profile"),client.calls);
    }

    @Test public void additionalPhoneNeedsApprovalBeforeAccess()throws Exception{
        client.admission="link-required";
        client.linked=false;
        assertEquals("link-required",finish(client.signIn(null)).get("admission"));
        noAccess();
        assertEquals(Collections.singletonList("profile"),client.calls);
    }

    @Test public void inconsistentAdmissionCannotOpenReader()throws Exception{
        client.linked=false;
        rejects(client.signIn(null));
        assertEquals(Collections.singletonList("profile"),client.calls);
    }

    private static String scan(String qr)throws Exception{
        Bitmap code=KeyTransfer.render(qr,320);
        try{
            int w=code.getWidth(),h=code.getHeight();
            int[] pixels=new int[w*h];
            code.getPixels(pixels,0,w,0,0,w,h);
            RGBLuminanceSource source=new RGBLuminanceSource(w,h,pixels);
            BinaryBitmap image=new BinaryBitmap(new HybridBinarizer(source));
            // The fixture is an axis-aligned single symbol, not a camera frame.
            // Decode the real pixels with checksum validation and compare all text below.
            return new QRCodeReader().decode(image,
                    Collections.singletonMap(DecodeHintType.PURE_BARCODE,Boolean.TRUE)).getText();
        }finally{code.recycle();}
    }

    private String approve(LinkEnvelope receiver)throws Exception{
        String qr=scan(receiver.qr());
        assertTrue(receiver.qr().equals(qr));
        client.challenge=receiver.challenge();
        assertFalse(qr.contains(client.challenge));
        assertTrue(LinkEnvelope.digest(client.challenge).equals(LinkEnvelope.challengeOf(qr)));
        String key=WritingKeys.newRecoveryKey();
        client.box=LinkEnvelope.seal(qr,READER,key);
        client.frame=WritingKeys.seal(WritingKeys.recovery(key),WritingBackup.aad(READER,client.revision),
                WritingBackup.payload(Collections.singletonList(NOTE)));
        return key;
    }

    @Test public void sameAccountRestoresCiphertextAndKeepsOnlyWrappedKey()throws Exception{
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            String key=approve(receiver);
            assertEquals("admitted",finish(client.login(null,receiver)).get("admission"));
            assertTrue(receiver.expired());
            assertEquals(Arrays.asList("claim","profile","read"),client.calls);
            assertTrue(client.active());
            assertTrue(client.writingBackup.keyAvailable());
            assertTrue(key.equals(client.writingBackup.key()));
            assertEquals(client.revision,client.prefs.getString(WritingBackup.REV,null));
            List<PauseBook.Item> notes=new PauseBook(client.prefs).items();
            assertEquals(1,notes.size());
            assertEquals(NOTE.line,notes.get(0).line);
            String disk=client.prefs.getAll().toString();
            assertFalse(disk.contains(key));
            assertFalse(disk.contains(NOTE.line));
        }
    }

    @Test public void retriesInterruptedRestoreWithTheOriginalKey()throws Exception{
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            String key=approve(receiver);
            client.outages=1;
            assertNull(finish(client.login(null,receiver)).get("writingRecovery"));
            assertTrue(key.equals(client.writingBackup.key()));
            assertEquals(Arrays.asList("claim","profile","read","read"),client.calls);
        }
    }

    @Test public void failedRestoreLeavesCloudCopyIntactAndAsksForRecovery()throws Exception{
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            approve(receiver);
            client.box=LinkEnvelope.seal(receiver.qr(),READER,WritingKeys.newRecoveryKey());
            assertEquals(true,finish(client.login(null,receiver)).get("writingRecovery"));
            assertTrue(client.active());
            assertTrue(client.writingBackup.needsKey());
            assertFalse(client.writingBackup.keyAvailable());
            assertTrue(new PauseBook(client.prefs).items().isEmpty());
            assertEquals(Arrays.asList("claim","profile","read","read"),client.calls);
        }
    }

    @Test public void linkedPhoneRespectsDeclinedSync()throws Exception{
        assertTrue(Agreement.accept(client.prefs,false));
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            approve(receiver);
            finish(client.login(null,receiver));
            assertTrue(client.active());
            assertFalse(DeviceSync.active(client.prefs,DeviceSync.WRITING));
            assertFalse(WritingBackup.enabled(client.prefs));
            assertEquals(Arrays.asList("claim","profile"),client.calls);
        }
    }

    @Test public void deliveryForDifferentAccountNeverReachesAdmissionOrBackup()throws Exception{
        try(LinkEnvelope receiver=LinkEnvelope.create()){
            approve(receiver);
            // The relay deliberately hands the other account a valid box for READER.
            client.account="different-synthetic-reader";
            rejects(client.login(null,receiver));
            assertTrue(receiver.expired());
            assertEquals(Collections.singletonList("claim"),client.calls);
        }
    }
}
