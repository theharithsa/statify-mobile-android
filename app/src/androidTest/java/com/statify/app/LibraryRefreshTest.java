package com.statify.app;

import android.content.Context;
import android.os.SystemClock;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ApplicationProvider;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public final class LibraryRefreshTest {
    private final AppFlows flow=new AppFlows();
    private static final String ID="life-004", SENTENCE="An updated paragraph.", SOURCE="https://www.gutenberg.org/ebooks/205";
    private String title;

    @Before public void setUp(){
        Context app=ApplicationProvider.getApplicationContext();
        OnlineLibrary.store(app).edit().clear().commit();
        OnlineLibrary.resetForTest();
        flow.start();
        flow.client.companion=true;
        flow.client.prefs.edit().putBoolean("motion",false).commit();
        flow.begin();
        flow.see("Stay with this thought");
        title=ThoughtLibrary.text(app,ID);
    }

    @After public void clean(){
        flow.close();
        OnlineLibrary.store(flow.app).edit().clear().commit();
        OnlineLibrary.resetForTest();
    }

    private void deliver(){
        String words=SENTENCE+"\n\nWhat do you see?";
        String digest=ThoughtLibrary.digest(words);
        Map<String,Object> row=new HashMap<>(),payload=new HashMap<>(),reviews=new HashMap<>();
        row.put("thought",title);row.put("reflection",words);row.put("sourceUrl",SOURCE);row.put("reviewed",true);
        reviews.put("editor","PASS");reviews.put("independent","PASS");
        payload.put("reviews",reviews);payload.put("status","published");
        payload.put("version",4);payload.put("libraryVersion",6);
        payload.put("removed",Collections.emptyList());
        payload.put("reflections",Collections.singletonMap(ID,row));
        payload.put("contentDigest",digest);
        payload.put("tag",ThoughtLibrary.digest(String.join("\0",digest,"4","6","",ID,title,words,SOURCE)));
        assertTrue(OnlineLibrary.acceptCheck(flow.app,Collections.emptySet(),payload));
    }

    private int check(){
        int[] number={0};
        flow.screen.onActivity(a->number[0]=a.beginWordCheck());
        return number[0];
    }

    private void verify(){
        flow.see("Write");
        flow.screen.onActivity(a->assertEquals(ID,VisibleThought.id(a.prefs,a.currentWindow())));
        flow.tap(title);flow.see(SENTENCE);flow.see("Read the source ↗");
    }

    @Test public void resultAfterTheActualTimeoutUpdatesTheVisibleEdition(){
        int number=check();
        flow.see("One moment…");
        SystemClock.sleep(1850);
        flow.see("Write");
        deliver();
        flow.screen.onActivity(a->a.finishWords(number,true));
        verify();
    }

    @Test public void updateDuringReadingWaitsForClose(){
        int number=check();
        flow.screen.onActivity(a->a.finishWords(number,false));
        flow.tap(title);flow.see("Close reflection");
        deliver();
        flow.screen.onActivity(a->{
            ReadingLayer page=a.reading;
            a.finishWords(number,true);
            assertSame(page,a.reading);
            assertNull(flow.find(page.panel,SENTENCE));
        });
        flow.tap("Close reflection");
        verify();
    }

    @Test public void shortForegroundReturnAppliesCompletedData(){
        check();
        flow.screen.moveToState(Lifecycle.State.CREATED);
        deliver();
        flow.screen.moveToState(Lifecycle.State.RESUMED);
        verify();
    }

    @Test public void lateCorrectionDoesNotReplacePrivateWriting(){
        int number=check();
        flow.screen.onActivity(a->a.finishWords(number,false));
        flow.tap("Write");flow.see("What’s on your mind?");
        deliver();
        flow.screen.onActivity(a->{
            android.widget.EditText field=(android.widget.EditText)flow.find(a.content,"What’s on your mind?");
            field.setText("Synthetic draft");
            a.finishWords(number,true);
            assertSame(field,flow.find(a.content,"What’s on your mind?"));
            assertEquals("Synthetic draft",a.live.draft);
            assertEquals(3,OnlineLibrary.reflections().version);
            field.setText("");
        });
        flow.tap("Back");verify();
    }

    @Test public void settingsRefreshDoesNotExposeOtherReadingsOrChangeToday() throws Exception {
        org.json.JSONObject originals=Reflection.asset(flow.app,"reflections.json");
        assertEquals(6,OnlineLibrary.version());
        PublishedReflections notes=OnlineLibrary.reflections();
        assertNotNull(notes);
        assertEquals(3,notes.version);
        assertEquals(160,notes.ids().size());
        int days=Visits.count(flow.client.prefs);
        flow.tap("Settings");flow.tap("Check for updates");
        flow.see("Check for updates");
        flow.screen.onActivity(a->{
            assertNull(flow.find(a.content,"Reading library"));
            assertNull(flow.find(a.content,"From books"));
            for(String id:notes.ids()){
                String original=originals.optJSONObject(id).optString("thought");
                assertFalse(original.isEmpty());
                assertNull(flow.find(a.content,original));
            }
        });
        flow.tap("Back");flow.see(title);
        assertEquals(days,Visits.count(flow.client.prefs));
        flow.screen.onActivity(a->assertEquals(ID,VisibleThought.id(a.prefs,a.currentWindow())));
        flow.tap(title);flow.see("Read the source ↗");
    }
}
