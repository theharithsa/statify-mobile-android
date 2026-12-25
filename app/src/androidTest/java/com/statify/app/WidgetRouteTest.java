package com.statify.app;

import android.content.Intent;
import android.view.WindowManager;
import android.widget.EditText;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import com.statify.app.StatifyWidgets.Kind;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** Real activity and click handlers backed only by the synthetic offline reader. */
public final class WidgetRouteTest {
    private final AppFlows flow = new AppFlows();
    private static final String PROMPT = "What’s on your mind?";

    @Before public void start(){
        flow.start();
        flow.client.fixtureDate = DailyCard.FIRST;
        flow.client.prefs.edit().putBoolean("motion",false).commit();
    }

    @After public void close(){flow.close();}

    private Intent tap(String kind){
        Kind target=Kind.valueOf(kind.toUpperCase(java.util.Locale.ROOT));
        return WidgetTap.intent(flow.app,23,target,WidgetState.read(flow.app));
    }

    private void cold(String kind){
        flow.screen.close();
        flow.screen = ActivityScenario.launch(tap(kind));
    }

    private void warm(String kind){
        flow.screen.onActivity(a->a.onNewIntent(tap(kind)));
    }

    @Test public void gatesNeverForwardAWriteRequestToTheNextScreen(){
        cold("write");
        flow.tap("Sign in with Google");
        flow.see("No, thanks");
        warm("write");
        flow.tap("No, thanks");
        flow.see("City name");
        flow.screen.onActivity(a->{
            EditText search=(EditText)flow.find(a.content,"City name");
            search.setText("Synthetic search");
            a.onNewIntent(tap("thought"));
            assertEquals(MainActivity.CITY,a.page);
            assertSame(search,flow.find(a.content,"City name"));
            assertEquals("Synthetic search",search.getText().toString());
            assertNull(a.live.writing);
        });
        flow.client.prefs.edit().remove(Agreement.VERSION_KEY).commit();
        cold("write");
        flow.see("Agree and continue");
    }

    @Test public void coldWriteAndAllWarmShortcutsPreserveTheSecureDraft(){
        flow.begin();
        flow.see("Write");
        cold("write");
        flow.see(PROMPT);
        flow.screen.onActivity(a->{
            assertEquals(Edition.id(a.currentWindow()),a.live.writing.edition);
            assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0);
            EditText editor=(EditText)flow.find(a.content,PROMPT);
            editor.setText("Unsaved synthetic draft");
            for(String kind:new String[]{"thought","days","write"}){
                a.onNewIntent(tap(kind));
                assertSame(editor,flow.find(a.content,PROMPT));
                assertEquals("Unsaved synthetic draft",a.live.draft);
            }
        });
        flow.tap("Keep it");
        flow.see("Edit writing");
        warm("write");
        flow.see(PROMPT);
        flow.screen.onActivity(a->assertEquals("Unsaved synthetic draft",
                ((EditText)flow.find(a.content,PROMPT)).getText().toString()));
        assertTrue(flow.client.historyActions.isEmpty());
    }

    @Test public void warmThoughtIgnoresPayloadAndDaysReturnsToTheSameDay(){
        flow.client.companion=true;
        flow.begin();
        flow.tap("Settings");
        flow.see("Home screen widgets");
        flow.screen.onActivity(a->{
            a.onNewIntent(tap("write").setClass(a,MainActivity.class));
            a.onNewIntent(tap("write").putExtra("lineId","life-001"));
            a.onNewIntent(tap("write").setAction(a.getPackageName()+".widget.write.extra"));
            a.onNewIntent(tap("write").addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY));
            assertEquals(MainActivity.OPTIONS,a.page);
            a.onNewIntent(tap("thought").putExtra("thought","Forged text")
                    .putExtra("thoughtId","other").putExtra("draft","Forged draft"));
        });
        flow.see("Close reflection");
        flow.screen.onActivity(a->{
            assertNotNull(flow.find(a.reading.panel,ThoughtLibrary.text(a,"life-004")));
            assertNull(flow.find(a.content,"Forged text"));
            assertNull(a.live.draft);
        });
        warm("days");
        flow.see("Write");
        flow.screen.onActivity(a->{
            assertNull(a.reading);
            assertEquals(MainActivity.HOME,a.page);
            assertEquals(1,a.stack.size());
            assertEquals(1,Visits.count(a.prefs));
        });
    }

    @Test public void realWriteIntentMovesFromTheReaderIntoTheCurrentEditor() throws Exception {
        flow.client.companion=true;
        flow.begin();
        flow.tap("Stay with this thought");
        flow.see("Close reflection");
        WidgetTap.open(flow.app,51,Kind.WRITE,WidgetState.read(flow.app)).send();
        flow.see(PROMPT);
        flow.screen.onActivity(a->{
            assertNull(a.reading);
            assertEquals(MainActivity.LINE,a.page);
            assertEquals("life-004",a.live.writing.thoughtId);
            assertTrue(flow.find(a.content,PROMPT).isFocused());
            assertEquals(Edition.id(a.currentWindow()),a.live.writing.edition);
        });
        flow.tap("Back");
        flow.see("Stay with this thought");
    }

    private WidgetState priorMorning(){
        flow.client.companion=true;
        flow.begin();
        flow.see("One wise line");
        ZonedDateTime prior=ZonedDateTime.now(ZoneId.of(City.restore(flow.client.prefs).zone))
                .minusDays(2).withHour(10);
        ThoughtLibrary.record(flow.app,flow.client.prefs,Edition.windowAt(prior),"life-001");
        WidgetState old=WidgetState.read(flow.app,prior.toInstant());
        assertEquals("life-001",old.thoughtId);
        return old;
    }

    @Test public void staleTapOpensTheExactReviewedExplanationWithoutPinningAgain(){
        WidgetState old=priorMorning();
        String[] entry=Reflection.find(flow.app,old.thought);
        assertNotNull(entry);
        Intent intent=WidgetTap.intent(flow.app,48,Kind.THOUGHT,old);
        assertNotEquals(WidgetTap.open(flow.app,48,Kind.THOUGHT,old),
                WidgetTap.open(flow.app,48,Kind.THOUGHT,WidgetState.read(flow.app)));
        assertNotEquals(WidgetTap.open(flow.app,48,Kind.THOUGHT,old),WidgetTap.open(flow.app,48,Kind.WRITE,old));
        flow.screen.onActivity(a->a.onNewIntent(intent));
        flow.see("Close reflection");
        flow.screen.onActivity(a->{
            assertNotNull(flow.find(a.reading.panel,old.thought));
            for(String part:entry[1].split("\n\n"))assertNotNull(flow.find(a.reading.panel,part));
            assertEquals("life-004",VisibleThought.id(a.prefs,a.currentWindow()));
            assertEquals(1,Visits.count(a.prefs));
            assertNull(flow.find(a.reading.panel,"Share thought"));
        });
        flow.tap("Write about it");
        flow.see(PROMPT);
        flow.screen.onActivity(a->assertEquals(Edition.id(old.window),a.live.writing.edition));
    }

    @Test public void staleWriteUsesTheTappedTitleAndKeepsItsOriginalDate(){
        WidgetState old=priorMorning();
        flow.screen.onActivity(a->a.onNewIntent(WidgetTap.intent(a,48,Kind.WRITE,old)));
        flow.see(PROMPT);
        flow.screen.onActivity(a->{
            assertNotNull(flow.find(a.content,old.thought));
            assertEquals(Edition.id(old.window),a.live.writing.edition);
            assertEquals("life-001",a.live.writing.publicId(a));
            assertFalse(a.live.writing.issued());
        });
    }

    @Test public void newlySensitiveArchiveCannotOpenTheFormerExplanation() throws Exception {
        WidgetState old=priorMorning();
        Intent intent=WidgetTap.intent(flow.app,46,Kind.THOUGHT,old);
        org.json.JSONObject sensitive=new org.json.JSONObject(flow.client.edition(true))
                .put("localDate",Visits.date(old.window).toString()).put("slot",1)
                .put("editionId",Edition.id(old.window)).put("thoughtId",old.thoughtId).put("thought",old.thought);
        new EditionThought(sensitive,old.window).cache(flow.client.prefs);
        flow.screen.onActivity(a->a.onNewIntent(intent));
        flow.see("Close reflection");
        flow.screen.onActivity(a->{
            assertNull(flow.find(a.reading.panel,old.thought));
            assertNotNull(flow.find(a.reading.panel,ThoughtLibrary.text(a,"life-004")));
        });
    }

    @Test public void withdrawnTapOpensTheCurrentThoughtInstead(){
        WidgetState old=priorMorning();
        android.content.SharedPreferences storage=OnlineLibrary.store(flow.app);
        Set<String> previous=storage.getStringSet("holds",null);
        try{
            OnlineLibrary.hold(flow.app,"thought:"+old.thoughtId);
            flow.screen.onActivity(a->a.onNewIntent(WidgetTap.intent(a,42,Kind.THOUGHT,old)));
            flow.see("Close reflection");
            flow.screen.onActivity(a->{
                assertNull(flow.find(a.reading.panel,old.thought));
                assertNotNull(flow.find(a.reading.panel,ThoughtLibrary.text(a,"life-004")));
            });
        }finally{
            storage.edit().putStringSet("holds",previous).commit();
            OnlineLibrary.apply(flow.app);
        }
    }

    @Test public void launchCannotCrossAccountsOrUseAnExportedActivity(){
        WidgetState old=priorMorning();
        Intent intent=WidgetTap.intent(flow.app,48,Kind.THOUGHT,old);
        assertNotNull(WidgetTap.read(flow.app,intent));
        assertNull(WidgetTap.read(flow.app,new Intent(intent).setClass(flow.app,MainActivity.class)));
        assertNull(WidgetTap.read(flow.app,new Intent(intent).putExtra("window",old.window+4)));
        assertNull(WidgetTap.read(flow.app,new Intent(intent).putExtra("instance",87)));
        flow.client.prefs.edit().putString("uid","new-synthetic-account").commit();
        assertTrue(flow.client.active());
        assertNull(WidgetTap.read(flow.app,intent));
    }

    @Test public void aSecondInteractionCancelsDeferredReaderNavigation(){
        flow.begin();
        flow.see("Write");
        flow.screen.onActivity(a->{
            a.onNewIntent(tap("thought"));
            a.onUserInteraction();
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a->assertNull(a.reading));
    }
}
