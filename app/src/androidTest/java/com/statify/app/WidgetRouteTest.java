package com.statify.app;

import android.content.Intent;
import android.view.WindowManager;
import android.widget.EditText;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.TaskCompletionSource;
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
        return new Intent(flow.app,MainActivity.class)
                .setAction(flow.app.getPackageName()+".widget."+kind)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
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
            for(String kind:new String[]{"thought","days","write","good"}){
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
            a.onNewIntent(tap("write.extra").putExtra("editionId",Edition.id(a.currentWindow())));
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
        StatifyWidgets.Kind.WRITE.open(flow.app).send();
        flow.see(PROMPT);
        flow.screen.onActivity(a->{
            assertNull(a.reading);
            assertEquals(MainActivity.LINE,a.page);
            assertEquals("life-004",a.live.writing.thoughtId);
            assertEquals(Edition.id(a.currentWindow()),a.live.writing.edition);
        });
        flow.tap("Back");
        flow.see("Stay with this thought");
    }

    @Test public void coldDailyOpensEveningWisdomAndHonoursTheSwitch(){
        flow.client.companion=true;
        flow.begin();
        flow.see("One wise line");
        cold("good");
        flow.see(DailyCard.library(flow.app).evening(DailyCard.FIRST).line);
        flow.tap("Close wisdom");
        flow.tap("Settings");
        flow.tap("Daily card");
        warm("good");
        flow.see("Write");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a->{
            assertNull(a.reading);
            assertNull(flow.find(a.content,"One wise line"));
        });
    }

    private void pendingMorning(){
        flow.client.fixtureDate=DailyCard.FIRST.minusDays(2);
        flow.client.pendingGood=new TaskCompletionSource<>();
        flow.begin();
        flow.see("Write");
        warm("good");
        flow.see("Write");
    }

    private void deliver(){
        flow.client.pendingGood.setResult(GoodThing.read(
                GoodThingFileTest.data(flow.client.fixtureDate),flow.client.fixtureDate));
    }

    @Test public void morningOpensOnlyAfterItsEligibleStoryArrives(){
        pendingMorning();
        deliver();
        flow.see(GoodThingFileTest.TITLE);
        flow.see("Close good thing");
        assertEquals(1,flow.client.goodRequests);
    }

    @Test public void lateStoryCannotTakeOverAfterAnotherInteraction(){
        pendingMorning();
        flow.screen.onActivity(MainActivity::onUserInteraction);
        deliver();
        flow.see("One good thing");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a->assertNull(a.reading));
    }
}
