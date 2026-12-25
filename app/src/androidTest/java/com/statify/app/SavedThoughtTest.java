package com.statify.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.intent.IntentStubberRegistry;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Synthetic OfflineRunner fixtures. No real profile, network request or external browser. */
public final class SavedThoughtTest {
    private static final String ID="life-004", EDITION="2026-02-27-3";
    private static final String SOURCE="https://www.gutenberg.org/ebooks/205";
    private static final String COPY="A test passage.\n— Test book\n\nIts context.\n\nA reflection.\n\nWhat do you notice?";
    private final AppFlows flow=new AppFlows();
    private SharedPreferences editorial;
    private String title;
    private PauseBook book;

    @Before public void start(){
        Context app=ApplicationProvider.getApplicationContext();
        editorial=OnlineLibrary.store(app);
        assertTrue(editorial.edit().clear().commit());
        OnlineLibrary.resetForTest();
        flow.start();
        flow.client.prefs.edit().putBoolean("motion",false).commit();
        flow.client.fixtureDate=DailyCard.FIRST;
        flow.begin();flow.see("Write");
        title=ThoughtLibrary.text(app,ID);
        book=new PauseBook(flow.client.prefs);
    }
    @After public void stop(){
        if(flow.screen!=null)flow.close();
        editorial.edit().clear().commit();
        OnlineLibrary.resetForTest();
    }
    private void saved(){
        flow.tap("Profile");flow.tap("Saved");flow.see(title);
    }
    private void pair(String words,boolean source){
        flow.see("Close thought");
        flow.screen.onActivity(a->{
            assertNotNull(flow.find(a.reading.panel,title));
            for(String paragraph:words.split("\n\n"))
                assertNotNull(flow.find(a.reading.panel,paragraph));
            assertEquals(source,flow.find(a.reading.panel,"Read the source ↗")!=null);
            assertNull(flow.find(a.reading.panel,"Share thought"));
        });
    }
    private void standalone(){
        flow.see("Close thought");
        flow.screen.onActivity(a->{
            assertNotNull(flow.find(a.reading.panel,title));
            assertNull(flow.find(a.reading.panel,"Report a mistake"));
            assertNull(flow.find(a.reading.panel,"Read the source ↗"));
            assertNull(flow.find(a.reading.panel,"Share thought"));
        });
    }

    // Use screen coordinates within the rendered thought, not a call to the resolver.
    private void tapVisibleTitle(){
        Instrumentation input=InstrumentationRegistry.getInstrumentation();
        Rect box=new Rect();
        long end=SystemClock.uptimeMillis()+6500;
        while(SystemClock.uptimeMillis()<end){
            input.waitForIdleSync();
            flow.screen.onActivity(a->{
                box.setEmpty();
                View text=flow.find(a.body,title);
                if(text==null||!a.hasWindowFocus()||!text.isShown())return;
                if(!text.getGlobalVisibleRect(box)||box.height()<a.dp(15)){
                    text.requestRectangleOnScreen(new Rect(0,0,text.getWidth(),text.getHeight()),true);
                    box.setEmpty();return;
                }
                int[] xy=new int[2];
                text.getRootView().getLocationOnScreen(xy);box.offset(xy[0],xy[1]);
            });
            if(!box.isEmpty())break;
            SystemClock.sleep(40);
        }
        assertFalse(box.isEmpty());
        long down=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent e=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,
                    box.exactCenterX(),box.exactCenterY(),0);
            e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            try{input.sendPointerSync(e);}finally{e.recycle();}
        }
    }

    private void correction(){
        String digest=ThoughtLibrary.digest(COPY);
        Map<String,Object> row=new HashMap<>(),payload=new HashMap<>(),reviews=new HashMap<>();
        row.put("thought",title);row.put("reflection",COPY);row.put("sourceUrl",SOURCE);row.put("reviewed",true);
        reviews.put("editor","PASS");reviews.put("independent","PASS");
        payload.put("reviews",reviews);payload.put("status","published");
        payload.put("version",10);payload.put("libraryVersion",1);
        payload.put("removed",Collections.emptyList());
        payload.put("reflections",Collections.singletonMap(ID,row));
        payload.put("contentDigest",digest);
        payload.put("tag",ThoughtLibrary.digest(String.join("\0",digest,"10","1","",ID,title,COPY,SOURCE)));
        OnlineLibrary.acceptCheck(flow.app,Collections.emptySet(),payload);
    }

    @Test public void originalOfflineSaveOpensNewReadingAndItsSourceAfterRestart(){
        PauseBook.Item local=book.offline(EDITION,ID,title,flow.app).bookmark(true);
        book.store(local);
        saved();flow.see("Evening thought  ·  Read reflection");
        String[] original=Reflection.find(flow.app,title);
        tapVisibleTitle();pair(original[1],original.length>2);flow.tap("Close thought");
        correction(); // Accept while Saved is open. Re-resolve instead of retaining stale prose.
        flow.tap(title);pair(COPY,true);
        flow.screen.close();OnlineLibrary.resetForTest();
        flow.screen=ActivityScenario.launch(MainActivity.class);
        saved();flow.tap(title);pair(COPY,true);
        AtomicReference<String> opened=new AtomicReference<>();
        IntentStubberRegistry.load(intent->{
            if(!Intent.ACTION_VIEW.equals(intent.getAction()))return null;
            opened.set(intent.getDataString());
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        });
        try{
            flow.tap("Read the source ↗");
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals(SOURCE,opened.get());
        }finally{IntentStubberRegistry.reset();}
        assertFalse(book.items().get(0).issued());
        assertEquals(local.key(),book.items().get(0).key());
        assertTrue(flow.client.historyActions.isEmpty());
    }

    @Test public void legacyTextMatchesExactlyAndHoldsAreAppliedAtTheTap(){
        book.store(new PauseBook.Item(EDITION,"",title,true,""));
        correction();saved();flow.tap(title);pair(COPY,true);flow.tap("Close thought");
        OnlineLibrary.hold(flow.app,"reflection:"+ID);
        flow.tap(title);standalone();flow.tap("Close thought");
        flow.see(title);
        OnlineLibrary.hold(flow.app,"thought:"+ID);
        flow.tap(title);
        flow.screen.onActivity(a->{
            assertNull(a.reading);
            assertNull(flow.find(a.body,title));
        });
        assertEquals(1,book.items().size());
    }

    @Test public void syncedIdOpensItsPublicPairWithoutCreatingALocalSave(){
        correction();
        flow.tap("Profile");flow.tap("Saved");
        flow.screen.onActivity(a->{
            flow.client.historyGrant=UUID.randomUUID().toString();
            flow.client.history.restore(flow.client.historyGrant);
            a.live.syncedSaves.put(EDITION,ID);
            a.draw(0);
        });
        flow.tap(title);pair(COPY,true);
        assertTrue(book.items().isEmpty());
        assertTrue(flow.client.historyActions.isEmpty());
    }

    @Test public void mismatchedIdCannotBorrowTheVisibleLinesExplanation(){
        book.store(new PauseBook.Item(EDITION,"life-001",title,true,""));
        saved();flow.tap(title);standalone();
    }

    @Test public void expiredPublicEditionRetainsItsReadingButCannotShare() throws Exception {
        PauseBook.Item old=new PauseBook.Item(EDITION,ID,title,true,"");
        long window=EditionBook.window(old.editionDate(),3);
        String cache=EditionThought.CACHE+window;
        String stale=new org.json.JSONObject(flow.client.edition(false))
                .put("localDate",old.editionDate().toString()).put("slot",3)
                .put("editionId",EDITION).put("thoughtId",ID).put("thought",title)
                .put("expiresMs",1).toString();
        flow.client.prefs.edit().putString(cache,stale).commit();
        book.store(old);
        correction();saved();flow.tap(title);pair(COPY,true);
        flow.tap("Close thought");flow.tap(title);pair(COPY,true);
    }

    @Test public void sensitiveRestrictionSurvivesCacheEvictionAndIsNeverPartOfBackup() throws Exception {
        PauseBook.Item note=new PauseBook.Item(EDITION,ID,title,true,"Synthetic note");
        long window=EditionBook.window(note.editionDate(),3);
        flow.client.prefs.edit().putString(EditionThought.CACHE+window,
                new org.json.JSONObject().put("thoughtId",ID).put("sensitive",true).put("expiresMs",1).toString()).commit();
        assertTrue(book.storeWriting(note));
        new EditionBook(flow.client.prefs).clearHistory();
        assertTrue(book.items().get(0).quoteOnly);
        assertFalse(WritingBackup.payload(book.items()).contains("quoteOnly"));
        saved();flow.tap(title);standalone();
        flow.screen.onActivity(a->assertNull(flow.find(a.content,note.line)));
    }
}
