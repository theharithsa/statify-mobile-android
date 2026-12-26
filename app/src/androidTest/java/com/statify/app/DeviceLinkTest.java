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

/** Only Google identity and the server are simulated. Login, QR, key wrapping and restore are real. */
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

        Relay(StatifyApp app){super(app);}
        @Override boolean configured(){return true;}
        @Override String uid(){return signedIn;}
        @Override Task<Map<String,Object>> authenticate(Activity unused){
            signedIn=account;
            return Tasks.forResult(EMPTY);
        }
        @Override void leaveUnapproved(){signedIn="";}

        @Override Task<Map<String,Object>> call(StatifyEndpoint endpoint,Map<String,Object> body){
            if(!DeviceSync.device(app,uid()).equals(body.get("device")))
                return failure("Missing installation.");
            Map<String,Object> result=new HashMap<>();
            if(endpoint==StatifyEndpoint.GET_PROFILE){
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

    @After public void close(){client.clearReader();}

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
