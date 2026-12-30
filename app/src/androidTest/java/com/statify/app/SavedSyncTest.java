package com.statify.app;

import android.app.AlertDialog;
import android.os.SystemClock;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.Tasks;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import org.junit.*;
import static org.junit.Assert.*;

/** Instrumentation-only callable, exercising the real Android queue and encrypted local storage. */
public final class SavedSyncTest {
    private static final String EDITION="2026-12-26-3", ID="life-004", NOTE="A synthetic private line.";
    private final AppFlows flow = new AppFlows();
    private final Map<String,Map<String,Object>> server = new HashMap<>();
    private final List<String> operations = new ArrayList<>();
    private final List<Integer> batches = new ArrayList<>();
    private OfflineClient client;
    private PauseBook book;
    private GoodThing story;
    private DailyCard.Wisdom wisdom;
    private String grant;
    private boolean offline, lost, malformed;
    private TaskCompletionSource<Map<String,Object>> held;
    private String skip = "";

    @Before public void setup() {
        flow.start();
        client=flow.client;
        client.saved.reset();
        client.prefs.edit().putBoolean("motion",false).putBoolean(DeviceSync.SAVES,false).apply();
        client.savedTransport=this::call;
        flow.begin();
        flow.see("Write");
        book=new PauseBook(client.prefs);
        story=DailyCard.library(flow.app).morning(DailyCard.FIRST);
        wisdom=DailyCard.library(flow.app).restoreWisdom("wisdom-dawn");
        assertNotNull(story);
        assertNotNull(wisdom);
    }

    @After public void close() {
        client.saved.reset();
        client.savedTransport=null;
        book.clear();
        flow.close();
    }

    private Map<String,Object> receipt(boolean valid) {
        Map<String,Object> value=new HashMap<>();
        value.put("enabled",valid);
        value.put("grant",valid?grant:null);
        value.put("items",valid?new ArrayList<>(server.values()):Collections.emptyList());
        return value;
    }

    private Task<Map<String,Object>> call(Map<String,Object> body) {
        String op=(String)body.get("op");
        body=new HashMap<>(body);
        assertEquals(DeviceSync.device(client.app,client.uid()),body.remove("device"));
        operations.add(op);
        assertFalse(body.toString().contains(NOTE));
        assertFalse(body.toString().contains(client.uid()));
        if (offline) return LiveClient.failure("offline");
        if (held!=null) return held.getTask();
        if ("savedEnable".equals(op)) {
            assertEquals(Boolean.TRUE.equals(body.get("automatic"))?3:2,body.size());
            assertEquals(6,body.get("notice"));
            if (grant==null) grant=UUID.randomUUID().toString();
            return Tasks.forResult(receipt(true));
        }
        if (grant==null || !grant.equals(body.get("grant"))) return Tasks.forResult(receipt(false));
        if ("savedDisable".equals(op)) {
            assertEquals(2,body.size());
            grant=null;
            server.clear();
            return Tasks.forResult(receipt(false));
        }
        if ("savedList".equals(op)) {
            assertEquals(2,body.size());
            return Tasks.forResult(receipt(true));
        }
        assertEquals("savedPatch",op);
        assertEquals(3,body.size());
        List<?> changes=(List<?>)body.get("changes");
        assertTrue(changes.size()>0 && changes.size()<=100);
        batches.add(changes.size());
        List<Map<String,Object>> skipped=new ArrayList<>();
        for (Object raw:changes) {
            Map<String,Object> item=new HashMap<>();
            for (Map.Entry<?,?> entry:((Map<?,?>)raw).entrySet())
                item.put((String)entry.getKey(),entry.getValue());
            boolean saved=(Boolean)item.remove("saved");
            assertTrue(Arrays.asList("thought","news","wisdom").contains(item.get("kind")));
            boolean thought="thought".equals(item.get("kind"));
            Set<String> fields=new HashSet<>(Arrays.asList("id","kind","slot","date"));
            if (thought && Boolean.TRUE.equals(item.get("quoteOnly"))) fields.add("quoteOnly");
            assertEquals(fields,item.keySet());
            String key=item.get("kind")+":"+item.get("id")+
                    (thought?":"+item.get("date")+"-"+item.get("slot"):"");
            if (!saved) server.remove(key);
            else if (item.get("id").equals(skip)) skipped.add(item);
            else server.put(key,item);
        }
        if (lost) return LiveClient.failure("reply lost");
        Map<String,Object> result=receipt(true);
        result.put("skipped",skipped);
        if (malformed) result.put("items",Collections.emptyList());
        return Tasks.forResult(result);
    }

    private void waitFor(BooleanSupplier check) {
        AtomicBoolean done=new AtomicBoolean();
        long until=SystemClock.elapsedRealtime()+8000;
        while (SystemClock.elapsedRealtime()<until) {
            flow.screen.onActivity(a -> done.set(check.getAsBoolean()));
            if (done.get()) return;
            SystemClock.sleep(30);
        }
        fail("Sync did not settle after "+operations);
    }
    private void settled() {
        waitFor(()->client.saved.enabled() && !client.saved.enrolling
                && !client.saved.pending() && !client.saved.failed);
    }
    private void enable() {
        flow.screen.onActivity(a -> client.saved.enable());
        settled();
    }

    @Test public void automaticSyncRequiresDisclosureAndHonoursDeletion(){
        flow.screen.onActivity(a->{
            client.prefs.edit().remove(DeviceSync.SAVES).apply();
            Agreement.accept(client.prefs);
            assertTrue(DeviceSync.active(client.prefs,DeviceSync.SAVES));
            client.saved.connect();
        });
        settled();
        assertEquals(Collections.singletonList("savedEnable"),operations);
        flow.screen.onActivity(a->client.saved.disable());
        waitFor(()->!client.saved.removing());
        flow.screen.onActivity(a->{Agreement.accept(client.prefs);client.saved.connect();});
        assertFalse(client.saved.enabled());
        assertEquals(Arrays.asList("savedEnable","savedDisable"),operations);
    }

    @Test public void consentImportsOfflineAndIssuedReadingsButNeverWriting() {
        PauseBook.Item old=book.offline(EDITION,ID,ThoughtLibrary.savedText(flow.app,ID),flow.app);
        PauseBook.Item note=old.bookmark(true).restrict().write(NOTE,LocalDateTime.of(2026,12,26,22,31));
        assertTrue(book.storeWriting(note));
        book.store(new PauseBook.Item("2026-12-26-1","life-001","A public thought.",true,""));
        assertTrue(book.storeWriting(new PauseBook.Item("2026-12-25-1","life-003","A thought.",false,NOTE)));
        flow.screen.onActivity(a->{
            a.live.goods.toggle(story);
            a.live.goods.toggle(wisdom);
            client.prefs.edit().putString("wisdom.saved."+wisdom.id,"").apply();
            client.flush();
        });
        flow.tap("Settings");flow.tap("Saved & sync");flow.see("Sync saved readings");
        flow.screen.onActivity(a->SavedSettings.confirm(a).getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertFalse(client.saved.enabled());
        assertTrue(operations.isEmpty());
        flow.screen.onActivity(a->SavedSettings.confirm(a).getButton(AlertDialog.BUTTON_POSITIVE).performClick());
        settled();
        assertEquals(Arrays.asList("savedEnable","savedPatch"),operations);
        assertEquals(4,server.size());
        assertEquals(Boolean.TRUE,server.get("thought:"+ID+":"+EDITION).get("quoteOnly"));
        assertEquals("",server.get("wisdom:"+wisdom.id).get("date"));
        assertFalse(client.prefs.getAll().toString().contains(NOTE));
        assertFalse(client.history.enabled());

        // Another device removes a thought bookmark while the encrypted note remains.
        server.remove("thought:"+ID+":"+EDITION);
        flow.tap("Back");flow.tap("Back");flow.tap("Profile");flow.tap("Saved");
        waitFor(()->!book.offline(EDITION,ID,old.text,flow.app).saved);
        PauseBook.Item kept=book.offline(EDITION,ID,old.text,flow.app);
        assertEquals(NOTE,kept.line);
        assertEquals(note.keptAt,kept.keptAt);
        assertTrue(kept.quoteOnly);
        flow.see(story.title);
        flow.tap(story.title);flow.tap("Remove saved good thing");flow.tap("Close good thing");
        settled();
        assertEquals(2,server.size());
        assertFalse(server.containsKey("news:"+story.id));
    }

    @Test public void restoreUsesPublicReferencesWithoutFakingIssuedEditions() throws Exception {
        enable();
        flow.screen.onActivity(a->{
            a.live.goods.toggle(story);
            a.live.goods.toggle(wisdom);
            new SavedShelf(client).bookmark(new PauseBook.Item(EDITION,ID,"Original",false,"").restrict(),true);
        });
        settled();
        assertEquals(3,server.size());
        Map<String,Object> dynamic=new HashMap<>();
        dynamic.put("id","new-maps");dynamic.put("date","2026-12-25");dynamic.put("kind","news");dynamic.put("slot",0);
        org.json.JSONObject payload=new org.json.JSONObject(GoodThingFileTest.ITEM.replace("DAY","2026-12-25"));
        Map<String,String> nasa=new HashMap<>();
        for (Iterator<String> keys=payload.keys();keys.hasNext();) {
            String key=keys.next();
            nasa.put(key,payload.getString(key));
        }
        dynamic.put("story",nasa);
        server.put("news:new-maps",dynamic);
        flow.screen.onActivity(a->{
            String uid=client.uid();
            client.clearReader();
            assertFalse(client.saved.enabled());
            client.prefs.edit().putString("uid",uid).apply();
            Agreement.accept(client.prefs);
            client.flush();
            assertFalse(client.saved.enabled());
            assertFalse(a.live.goods.hasSaves());
        });
        enable();
        assertEquals(1,book.items().size());
        PauseBook.Item restored=book.items().get(0);
        assertTrue(restored.saved && restored.quoteOnly);
        assertFalse(restored.issued());
        assertEquals(ID,restored.publicId(flow.app));
        assertEquals(ThoughtLibrary.savedText(flow.app,ID),restored.title(flow.app));
        assertEquals("",restored.line);
        flow.screen.onActivity(a->{
            assertTrue(a.live.goods.saved(wisdom));
            assertTrue(a.live.goods.saved(story));
            assertEquals(2,a.live.goods.savedItems().size());
            assertTrue(a.live.goods.savedItems().stream().anyMatch(s->GoodThingFileTest.TITLE.equals(s.title)));
            new SavedShelf(client).bookmark(restored,false);
            a.live.goods.toggle(wisdom);
        });
        settled();
        assertEquals(2,server.size());
        assertTrue(book.items().isEmpty());
        assertTrue(client.historyActions.isEmpty());
    }

    @Test public void queuedSaveSurvivesFailedSignOutAndReturnsAfterAutomaticEnrollment(){
        enable();
        offline=true;
        flow.screen.onActivity(a->{
            new SavedShelf(client).bookmark(new PauseBook.Item(EDITION,ID,"Original",false,""),true);
            a.live.end(a,false);
            assertFalse(a.live.ending);
            assertTrue(client.active());
            assertTrue(client.saved.pending());
            assertFalse(client.unregistered);
        });
        waitFor(()->client.saved.failed);
        offline=false;
        flow.screen.onActivity(a->client.saved.connect());
        settled();
        assertEquals(1,server.size());
        flow.screen.onActivity(a->a.live.end(a,false));
        flow.see("Before you begin");
        assertFalse(client.active());
        assertTrue(book.items().isEmpty());
        flow.screen.onActivity(a->{
            assertTrue(Agreement.accept(client.prefs));
            client.prefs.edit().putString("uid",client.reader).apply();
            client.saved.connect();
        });
        settled();
        assertEquals(1,book.items().size());
        assertTrue(book.items().get(0).saved);
        assertEquals(ID,book.items().get(0).publicId(flow.app));
        assertEquals("savedEnable",operations.get(operations.size()-1));
    }

    @Test public void lastTapWinsAcrossLostRepliesAndOfflineRetry() {
        enable();
        lost=true;
        flow.screen.onActivity(a->a.live.goods.toggle(story));
        waitFor(()->client.saved.failed);
        assertEquals(1,server.size());
        lost=false;
        offline=true;
        flow.screen.onActivity(a->{
            a.live.goods.toggle(story);
            a.live.goods.toggle(wisdom);
        });
        waitFor(()->operations.size()>=3 && client.saved.failed);
        assertTrue(client.saved.pending());
        offline=false;
        flow.screen.onActivity(a->{
            client.saved.reset(); // Only the persisted queue survives a new process.
            client.flush();
        });
        settled();
        assertEquals(Collections.singleton("wisdom:"+wisdom.id),server.keySet());
        malformed=true;
        flow.screen.onActivity(a->a.live.goods.toggle(story));
        waitFor(()->client.saved.failed);
        assertTrue(client.saved.pending());
        malformed=false;
        flow.screen.onActivity(a->client.flush());
        settled();
        assertEquals(2,server.size());
    }

    @Test public void removedPhoneCanSignOutWithExplicitWarningAboutPendingCloudRemoval(){
        enable();
        offline=true;
        flow.screen.onActivity(a->client.saved.disable());
        waitFor(()->client.saved.removing()&&client.saved.failed);
        offline=false;
        flow.screen.onActivity(a->{
            client.prefs.edit().putBoolean(DeviceSync.REMOVED,true).apply();
            android.app.AlertDialog dialog=a.confirmAccount(false);
            android.widget.TextView message=dialog.findViewById(android.R.id.message);
            assertTrue(message.getText().toString().contains("cancels the pending removal"));
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
        });
        flow.see(Agreement.INTRO);
        assertFalse(client.active());
        assertNotNull(grant);
    }

    @Test public void revocationStopsOfflineWritesAndInvalidatesInFlightResponses() {
        enable();
        flow.screen.onActivity(a->a.live.goods.toggle(story));
        settled();
        held=new TaskCompletionSource<>();
        flow.screen.onActivity(a->client.saved.refresh());
        waitFor(()->operations.contains("savedList"));
        offline=true;
        flow.screen.onActivity(a->{
            client.saved.disable();
            a.live.goods.toggle(wisdom);
            held.setResult(receipt(true));
        });
        waitFor(()->client.saved.removing() && client.saved.failed);
        assertFalse(client.saved.enabled());
        assertFalse(client.saved.pending());
        held=null;
        offline=false;
        flow.screen.onActivity(a->client.flush());
        waitFor(()->!client.saved.removing());
        assertTrue(server.isEmpty());
        assertFalse(client.saved.enabled());
        flow.screen.onActivity(a->{
            assertTrue(a.live.goods.saved(wisdom));
            assertTrue(a.live.goods.saved(story));
        });
        enable();
        grant=UUID.randomUUID().toString(); // Another phone revoked and opted in again.
        flow.screen.onActivity(a->a.live.goods.toggle(story));
        waitFor(()->!client.saved.enabled());
        assertFalse(client.saved.pending());
        assertEquals(2,server.size());
    }

    @Test public void previousConsentAndLateResponsesCannotFollowAnAccountSwitch() {
        client.prefs.edit().putInt(Agreement.VERSION_KEY,4).apply();
        flow.screen.onActivity(a->client.saved.enable());
        assertTrue(operations.isEmpty());
        assertFalse(client.saved.enabled());
        Agreement.accept(client.prefs);
        enable();
        held=new TaskCompletionSource<>();
        flow.screen.onActivity(a->client.saved.refresh());
        waitFor(()->operations.contains("savedList"));
        flow.screen.onActivity(a->{
            client.clearReader();
            client.prefs.edit().putString("uid","other-test").apply();
            Agreement.accept(client.prefs);
            held.setResult(receipt(true));
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertFalse(client.saved.enabled());
        assertFalse(client.saved.pending());
        assertTrue(book.items().isEmpty());
    }

    @Test public void refusedSaveAllowsConfirmedSignOutAfterQueuedChangesFinish() {
        enable();
        skip=wisdom.id;
        flow.screen.onActivity(a->a.live.goods.toggle(wisdom));
        settled();
        assertTrue(client.saved.hasLocalOnly());
        assertTrue(server.isEmpty());

        // A refused bookmark must not grant permission to discard another upload.
        offline=true;
        flow.screen.onActivity(a->a.live.goods.toggle(story));
        waitFor(()->client.saved.failed);
        flow.screen.onActivity(a->{
            a.live.end(a,false);
            assertFalse(a.live.ending);
            assertTrue(client.active());
            assertTrue(client.saved.pending());
        });
        waitFor(()->!client.saved.loading());
        offline=false;
        flow.screen.onActivity(a->client.saved.connect());
        settled();
        assertEquals(Collections.singleton("news:"+story.id),server.keySet());
        flow.screen.onActivity(a->{
            assertFalse(client.unsynced());
            AlertDialog dialog=a.confirmAccount(false);
            android.widget.TextView message=dialog.findViewById(android.R.id.message);
            assertTrue(message.getText().toString().contains("Some bookmarks are only on this phone"));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.tap("Profile");flow.tap("Saved");
        waitFor(()->!client.saved.loading());
        flow.see("Some bookmarks are only on this phone. Signing out will remove them.");
        flow.screen.onActivity(a->{
            assertNull(flow.find(a.content,"Retry sync"));
            assertTrue(client.active());
            assertTrue(a.live.goods.saved(wisdom));
            a.confirmAccount(false).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        });
        flow.see(Agreement.INTRO);
        assertFalse(client.active());
        assertFalse(client.saved.hasLocalOnly());
        assertFalse(client.prefs.contains("wisdom.saved."+wisdom.id));
        assertEquals(Collections.singleton("news:"+story.id),server.keySet());
    }

    @Test public void migrationIsBoundedAndUnavailableItemsStayLocal() {
        skip=wisdom.id;
        flow.screen.onActivity(a->{
            for (int i=0;i<101;i++) book.store(new PauseBook.Item(DailyCard.FIRST.plusDays(i)+"-3",ID,
                    ThoughtLibrary.savedText(flow.app,ID),true,""));
            a.live.goods.toggle(wisdom);
        });
        enable();
        assertEquals(Arrays.asList(100,2),batches);
        assertEquals(101,server.size());
        assertTrue(client.saved.hasLocalOnly());
        assertFalse(client.saved.pending());
        flow.screen.onActivity(a->assertTrue(a.live.goods.saved(wisdom)));
    }
}
