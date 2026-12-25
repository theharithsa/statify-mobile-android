package com.statify.app;

import android.content.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.*;
import java.time.*;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Reader invariants across foreground reminders, stale callbacks and changes of clock. */
public class ReaderWindowTest {
    OfflineClient client;
    LiveState live;
    long current;
    City first = new City("bengaluru","Bengaluru","IN","Asia/Kolkata");
    @Before public void setUp(){
        client=(OfflineClient)LiveClient.get(ApplicationProvider.getApplicationContext());
        client.pending=null;client.pendingPresence=null;client.editionRequests=0;
        client.failEdition=client.sensitive=client.empty=client.full=false;
        client.companion=false;client.fixtureDate=null;
        client.prefs.edit().clear().commit();
        SharedPreferences.Editor e=client.prefs.edit().putString("uid","qa-compact-fixture")
            .putBoolean("sync",true).putStringSet("categories",Collections.singleton("business"));
        first.write(e);e.commit();
        current=EditionThought.now(ZoneId.of(first.zone));
        live=new LiveState();live.bind(client);
    }
    @After public void clean(){
        client.pending=null;
        client.clearReader();
    }

    void main(Runnable r){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(r);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }
    Map<String,Object> response(long at,String id) {
        Map<String,Object> data=client.edition(false);
        data.put("slot",Math.floorMod(at,4));data.put("localDate",LocalDate.ofEpochDay(Math.floorDiv(at,4)).toString());
        data.put("thoughtId",id);data.put("thought",ThoughtLibrary.text(client.app,id));
        data.put("editionId",Edition.id(at));
        Map<String,Object> result=new HashMap<>();
        result.put("edition",null);result.put("reflection",data);
        return result;
    }
    @Test public void previousResponseCannotOverwriteAlertInNewWindow(){
        // Simulate a request started in the previous window while the Activity timer is stopped.
        client.pending=new TaskCompletionSource<>();
        main(()->live.get(current-2));
        String firstLine=EditionMessagingService.firstAlert(client,Edition.id(current),"growth-003");
        assertNotNull(firstLine);
        assertEquals("growth-003",VisibleThought.id(client.prefs,current));
        main(()->client.pending.setResult(response(current-2,"life-001")));
        assertEquals("growth-003",VisibleThought.id(client.prefs,current));
        assertEquals(current,client.prefs.getLong("rotation.window",-1));
    }
    @Test public void movingCityMustNotForgetOtherWindows(){
        long old=current-2;
        ThoughtLibrary.record(client.app,client.prefs,old,"growth-003");
        assertTrue(VisibleThought.claim(client.prefs,old,"growth-003",VisibleThought.Source.LOCAL));
        client.prefs.edit().putBoolean("edition.vote."+old,true)
                .putString(EditionThought.CACHE+old,"earlier").commit();
        assertEquals("growth-003",client.prefs.getString("rotation.seen",""));
        main(()->{live.chosen=new City("london","London","GB","Europe/London");live.save();});
        assertEquals("london",City.restore(client.prefs).id);
        assertEquals("growth-003",client.prefs.getString("rotation.seen",""));
        assertFalse(client.prefs.contains("rotation.window"));
        assertFalse(client.prefs.contains("edition.vote."+old));
        assertFalse(client.prefs.contains(EditionThought.CACHE+old));
        new EditionBook(client.prefs).clearHistory();
        assertFalse(client.prefs.contains("rotation.seen"));
    }
    @Test public void currentAlertSurvivesDifferentCurrentResponse(){
        String firstLine=EditionMessagingService.firstAlert(client,Edition.id(current),"growth-003");
        assertNotNull(firstLine);
        main(()->live.get(current));
        assertNull(live.current);
        assertEquals(firstLine,ThoughtLibrary.forWindow(client.app,current,client));
        assertNull(EditionMessagingService.firstAlert(client,Edition.id(current),"life-001"));
        assertFalse(client.prefs.contains(EditionThought.CACHE+current));
    }
    @Test public void sameIdMustNotChangePreviewWhenServiceTextDrifts(){
        String firstLine=EditionMessagingService.firstAlert(client,Edition.id(current),"life-001");
        client.pending=new TaskCompletionSource<>();
        main(()->live.get(current));
        Map<String,Object> reply=response(current,"life-001");
        Map<String,Object> altered=client.edition(false);
        altered.put("thought","Different synthetic text.");
        reply.put("reflection",altered);
        main(()->client.pending.setResult(reply));
        String actual=live.current==null?ThoughtLibrary.forWindow(client.app,current,client):live.current.thought;
        assertEquals(firstLine,actual);
    }
    @Test public void staleAndDisabledRemindersLeaveNavigationAlone(){
        assertTrue(Agreement.accept(client.prefs));
        live.usage.choose(false);
        client.prefs.edit().putBoolean("notifications",true).commit();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            AppFlows flow=new AppFlows();
            flow.screen=screen;
            flow.see("Write");
            screen.onActivity(a->{
                a.open(MainActivity.OPTIONS);
                a.onNewIntent(new Intent().putExtra("editionId",Edition.id(current-2)));
                assertEquals(MainActivity.OPTIONS,a.page);
                client.prefs.edit().putBoolean("notifications",false).apply();
                a.onNewIntent(new Intent().putExtra("editionId",Edition.id(current)));
                assertEquals(MainActivity.OPTIONS,a.page);
                client.prefs.edit().putBoolean("notifications",true).apply();
                a.onNewIntent(new Intent().putExtra("editionId",Edition.id(current))
                        .putExtra("thoughtId","growth-003"));
                assertEquals(MainActivity.HOME,a.page);
                assertEquals("life-001",a.live.current.thoughtId);
            });
            flow.see(OfflineClient.REFLECTION);
            assertEquals(1,client.editionRequests);
        }
    }

    @Test public void unrecognisedPreviewIsNeutralAndCannotPin(){
        assertEquals("Your edition is ready.",EditionMessagingService.firstAlert(client,
                Edition.id(current),"missing-999"));
        assertNull(VisibleThought.id(client.prefs,current));
        assertFalse(client.prefs.contains("rotation.seen"));
    }

    @Test public void withdrawnCategoryChangesChoice(){
        String selected=EditionMessagingService.firstAlert(client,Edition.id(current),"business-003");
        assertNotNull(selected);
        client.prefs.edit().remove("categories").commit();
        assertNull(VisibleThought.id(client.prefs,current));
        assertNotEquals(selected,ThoughtLibrary.forWindow(client.app,current,client));
    }
    private void previousLocal(String id) {
        assertTrue(VisibleThought.claim(client.prefs,current-2,id,VisibleThought.Source.LOCAL));
        ThoughtLibrary.record(client.app,client.prefs,current-2,id);
    }

    @Test public void unpinnedRepeatFromCacheAndServiceUsesANewLocalChoice() throws Exception {
        previousLocal("life-001");
        new EditionResult(response(current,"life-001"),first,current).thought.cache(client.prefs);
        client.pending=new TaskCompletionSource<>();
        main(()->assertNull(live.get(current)));
        assertNull(VisibleThought.id(client.prefs,current));
        main(()->client.pending.setResult(response(current,"life-001")));
        assertNull(live.current);
        assertFalse(client.prefs.contains(EditionThought.CACHE+current));
        String line=ThoughtLibrary.forWindow(client.app,current,client);
        assertNotEquals(ThoughtLibrary.text(client.app,"life-001"),line);
        assertTrue(VisibleThought.local(client.prefs,current));
        assertEquals(line,ThoughtLibrary.forWindow(client.app,current,client));
        assertNull(EditionMessagingService.firstAlert(client,Edition.id(current),"life-001"));
    }

    @Test public void lastRememberedLocalChoiceAlsoWorksWithoutAPin() {
        ThoughtLibrary.record(client.app,client.prefs,current-2,"life-001");
        main(()->live.get(current));
        assertNull(live.current);
        String local=ThoughtLibrary.forWindow(client.app,current,client);
        assertNotEquals(ThoughtLibrary.text(client.app,"life-001"),local);
        assertTrue(VisibleThought.local(client.prefs,current));
    }

    @Test public void sensitiveIssueIsNeverSubstitutedWithOrdinaryContent() {
        previousLocal("gentle-003");
        client.sensitive=true;
        main(()->live.get(current));
        assertNotNull(live.current);
        assertTrue(live.current.sensitive);
        assertEquals("gentle-003",live.current.thoughtId);
    }

    @Test public void issuedChoiceDifferentFromThePriorLocalChoiceStillWins() {
        previousLocal("growth-003");
        main(()->live.get(current));
        assertNotNull(live.current);
        assertEquals("life-001",live.current.thoughtId);
        assertFalse(VisibleThought.local(client.prefs,current));
        assertTrue(client.prefs.contains(EditionThought.CACHE+current));
    }

    @Test public void previouslyClaimedAlertKeepsItsExactIssuedLineEvenOnRepeat() {
        previousLocal("life-001");
        String alert=EditionMessagingService.firstAlert(client,Edition.id(current),"life-001");
        assertNotNull(alert);
        main(()->live.get(current));
        assertNotNull(live.current);
        assertEquals(alert,live.current.thought);
        assertEquals("life-001",VisibleThought.id(client.prefs,current));
    }

    @Test public void archiveOffAvoidsAnIssuedRepeatWithoutStartingHistory() {
        client.prefs.edit().putBoolean("remember",false).commit();
        previousLocal("life-001");
        main(()->live.get(current));
        assertNull(live.current);
        String line=ThoughtLibrary.forWindow(client.app,current,client);
        assertNotEquals(ThoughtLibrary.text(client.app,"life-001"),line);
        assertTrue(VisibleThought.local(client.prefs,current));
        for (String key:client.prefs.getAll().keySet()) {
            assertFalse(key.startsWith("rotation."));
            assertFalse(key.startsWith(EditionThought.CACHE));
        }
    }

    @Test public void noArchiveRetainsOnlySingleMarker(){
        client.prefs.edit().putBoolean("remember",false).commit();
        String firstLine=ThoughtLibrary.forWindow(client.app,current,client);
        assertEquals(firstLine,ThoughtLibrary.forWindow(client.app,current,client));
        assertFalse(client.prefs.contains("rotation.seen"));
        assertFalse(client.prefs.contains("rotation.window"));
        assertNotNull(VisibleThought.id(client.prefs,current));
        assertNotEquals(firstLine,ThoughtLibrary.forWindow(client.app,current+2,client));
        assertNull(VisibleThought.id(client.prefs,current));
        assertNotNull(VisibleThought.id(client.prefs,current+2));
    }
    @Test public void ninetyDaysNeverReissueWhileUnseenRemain(){
        Set<String> seen=new HashSet<>();
        for(int n=0;n<180;n++){
            long window=current+n*2L;
            String one=ThoughtLibrary.forWindow(client.app,window,client);
            String id=VisibleThought.id(client.prefs,window);
            assertNotNull(id);assertNotNull(one);
            assertEquals(one,ThoughtLibrary.forWindow(client.app,window,client));
            assertTrue(ThoughtLibrary.matches(client.app,id,window));
            assertTrue(ThoughtLibrary.allowed(id,new EditionBook(client.prefs).categories()));
            assertFalse(id.startsWith("rich-mindset-"));
            assertFalse(id.startsWith("inventions-"));
            String[] ordered=client.prefs.getString("rotation.seen","").split(",");
            assertEquals(id,ordered[0]);
            assertEquals(ordered.length,new HashSet<>(Arrays.asList(ordered)).size());
            if(seen.contains(id))assertTrue(ordered.length<seen.size());
            seen=new HashSet<>(Arrays.asList(ordered));
        }
    }
}
