package com.statify.app;

import android.view.WindowManager;
import android.widget.EditText;
import androidx.test.core.app.ActivityScenario;
import androidx.core.view.ViewCompat;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.TaskCompletionSource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Synthetic public content only. No saved note or profile appears in the review captures. */
public final class SavedReadingsTest {
    private final AppFlows flow=new AppFlows();
    private LocalDate today,previous;
    private GoodThing story,second;
    private DailyCard.Wisdom verse;
    private String thought;

    @Before public void start(){flow.start();}
    @After public void close(){flow.close();}

    private void seed(boolean dark){
        flow.client.fixtureDate=DailyCard.FIRST;
        flow.client.prefs.edit().putBoolean("motion",false).putBoolean("dark",dark).commit();
        flow.begin();flow.see("Write");
        DailyCard catalog=DailyCard.library(flow.app);
        story=catalog.morning(DailyCard.FIRST);
        second=catalog.morning(DailyCard.FIRST.plusDays(1));
        verse=catalog.restoreWisdom("wisdom-dawn");
        assertNotNull(verse);
        today=LocalDate.now(ZoneId.of(City.restore(flow.client.prefs).zone));
        previous=today.withDayOfMonth(1).minusDays(1);
        thought=ThoughtLibrary.text(flow.app,"life-004");
        flow.screen.onActivity(a->{
            a.live.goods.toggle(story);a.live.goods.toggle(verse);a.live.goods.toggle(second);
            a.prefs.edit().putString("good.saved-day."+second.id,previous.toString()).apply();
            a.pauses.store(new PauseBook.Item(today.minusDays(1)+"-1","life-004",thought,true,""));
        });
        flow.tap("Profile");flow.tap("Saved");flow.see(story.title);
    }
    private static String tile(LocalDate day,int amount){
        return DateTimeFormatter.ofPattern("d MMMM uuuu",Locale.ENGLISH).format(day)+", "+amount+" saved";
    }
    private void shot(String name) throws Exception{
        if(!"true".equals(InstrumentationRegistry.getArguments().getString("captureSaved16")))return;
        flow.screen.onActivity(a->{
            assertEquals(MainActivity.SAVED,a.page);
            assertNull(a.live.writing);
            for(PauseBook.Item item:a.pauses.items())assertTrue(item.line.isEmpty());
        });
        flow.shot("saved16-"+name);
    }
    private void shown(String s,boolean expected){
        flow.screen.onActivity(a->assertEquals(s,expected,flow.find(a.content,s)!=null));
    }

    @Test public void timelineReopensSavedPagesAndRemovesWithoutChangingHistory() throws Exception {
        seed(false);
        flow.see(verse.line);flow.see(thought);flow.see(second.title);
        shot("timeline");
        flow.tap(verse.line);flow.see("Remove saved wisdom");flow.see("See source");
        flow.screen.onActivity(a->assertEquals("Wisdom",ViewCompat.getAccessibilityPaneTitle(a.reading.panel)));
        shot("wisdom");
        flow.tap("Remove saved wisdom");flow.see("Save wisdom");flow.tap("Close wisdom");
        flow.see(story.title);shown(verse.line,false);
        flow.tap(story.title);flow.see("Remove saved good thing");flow.see("Read at NASA");
        flow.tap("Remove saved good thing");flow.tap("Close good thing");
        shown(story.title,false);flow.see(thought);flow.see(second.title);
        assertTrue(flow.client.historyActions.isEmpty());
    }

    @Test public void calendarPicksDatesAcrossMonthsAndSurvivesRotation() throws Exception{
        seed(true);shot("night");
        flow.tap("Calendar");flow.see(tile(today,2));flow.see("Previous month");
        flow.see(verse.line);shown(second.title,false);shot("calendar");
        flow.tap(tile(today,2));flow.tap("Previous month");flow.tap(tile(previous,
                previous.equals(today.minusDays(1))?2:1));flow.see(second.title);
        shown(verse.line,false);flow.screen.recreate();flow.see(second.title);flow.see("Timeline");
        flow.tap("Next month");flow.see(verse.line);flow.tap("Timeline");flow.see(second.title);
        flow.tap("Wisdom");flow.see(verse.line);shown(story.title,false);shown(thought,false);
        flow.tap("Good things");flow.see(story.title);shown(verse.line,false);
        flow.tap("Thoughts");flow.see(thought);shown(verse.line,false);shown(story.title,false);
        flow.tap("All");flow.see(story.title);flow.see(verse.line);
    }

    @Test public void undatedSavesRemainReadableAndPrivateWritingStaysOutOfRows() {
        seed(false);
        String secret="Synthetic fixture. Must not appear in a saved row.";
        flow.screen.onActivity(a->{
            a.prefs.edit().remove("good.saved-day."+story.id).apply();
            a.pauses.store(new PauseBook.Item(today+"-3","life-004",thought,true,secret));
            a.live.goods.choose(false);
            a.draw(0);
        });
        flow.see("Earlier saves");flow.see("Edit writing");shown(secret,false);
        flow.tap("Calendar");flow.see("Earlier saves");flow.see(story.title);shown(secret,false);
        flow.tap(story.title);flow.see("Close good thing");flow.tap("Close good thing");
        flow.tap("Timeline");flow.tap("Edit writing");flow.see(secret);
    }

    @Test public void savedThoughtUsesItsOwnDateAndNeverLeaksWriting() throws Exception{
        seed(false);
        String secret="Kept on the test phone";
        String id=today.minusDays(1)+"-1";
        flow.screen.onActivity(a->{
            a.pauses.store(new PauseBook.Item(id,"life-004",thought,true,secret));
            a.draw(0);
        });
        flow.tap(thought);flow.see("Close thought");
        flow.screen.onActivity(a->{
            assertNotNull(flow.find(a.reading.panel,"Morning thought"));
            assertNotNull(flow.find(a.reading.panel,thought));
            for(String paragraph:Reflection.find(a,thought)[1].split("\n\n"))
                assertNotNull(flow.find(a.reading.panel,paragraph));
            assertNull(flow.find(a.reading.panel,"Share thought"));
            assertNull(flow.find(a.reading.panel,"Written and checked with AI"));
            assertNull(flow.find(a.content,secret));
            assertTrue(flow.find(a.reading.panel,"Remove saved thought").performClick());
            assertNotNull(flow.find(a.reading.panel,"Save thought"));
        });
        flow.tap("Write about it");flow.see(secret);
        flow.screen.onActivity(a->{
            assertEquals(id,a.live.writing.edition);
            assertFalse(a.live.writing.saved);
            assertEquals(secret,a.live.writing.line);
        });
    }

    @Test public void calendarThoughtKeepsShareRestrictedAndHidesSensitiveReflection() throws Exception{
        seed(true);
        LocalDate date=today.minusDays(1);
        java.util.Map<String,Object> data=flow.client.edition(false);
        data.put("localDate",date.toString());data.put("slot",1);data.put("editionId",date+"-1");
        data.put("thoughtId","life-004");data.put("thought",thought);
        flow.tap("Calendar");
        if(previous.equals(date))flow.tap("Previous month");
        flow.tap(tile(date,previous.equals(date)?2:1));
        for(boolean sensitive:new boolean[]{true,false}){
            data.put("sensitive",sensitive);
            new EditionThought(new org.json.JSONObject(data),EditionBook.window(date,1)).cache(flow.client.prefs);
            flow.tap(thought);flow.see("Close thought");
            flow.screen.onActivity(a->{
                assertEquals(!sensitive,flow.find(a.reading.panel,"Share thought")!=null);
                for(String paragraph:Reflection.find(a,thought)[1].split("\n\n"))
                    assertEquals(!sensitive,flow.find(a.reading.panel,paragraph)!=null);
                assertNull(flow.find(a.reading.panel,"Written and checked with AI"));
            });
            flow.tap("Close thought");flow.see("Timeline");flow.see(thought);
        }
    }

    @Test public void calendarSupportsEmptyDaysAndDeviceClearing() throws Exception{
        seed(false);flow.tap("Calendar");flow.see("Timeline");shot("day");
        LocalDate blank=today.getDayOfMonth()>2?today.minusDays(2):today.plusDays(1);
        flow.tap(tile(blank,0));shown(verse.line,false);shown(story.title,false);
        flow.tap(tile(today,2));flow.see(story.title);
        flow.screen.onActivity(a->{a.pauses.clear();a.live.goods.clearSaved();a.draw(0);});
        shown(verse.line,false);shown(story.title,false);flow.see(tile(today,0));
        flow.tap("Timeline");flow.see("A place to return to");
    }

    private void enter(String words){
        flow.screen.onActivity(a->((EditText)flow.find(a.content,"What’s on your mind?")).setText(words));
    }

    @Test public void keptWritingNeedsNoBookmarkAndReopensPrivatelyAfterRelaunch(){
        flow.client.prefs.edit().putBoolean("motion",false).commit();
        flow.begin();flow.tap("Write");
        String words="A private synthetic note\nಸಂಜೆ";
        enter(words);flow.tap("Keep it");flow.see("Edit writing");
        flow.screen.close();flow.screen=ActivityScenario.launch(MainActivity.class);
        flow.tap("Profile");flow.tap("Saved");flow.see("Read writing");shown(words,false);
        flow.tap("Writing");flow.see("Read writing");shown(words,false);
        flow.tap("Read writing");flow.see(words);shown("Keep it",false);
        flow.screen.recreate();flow.see(words);
        flow.screen.onActivity(a->{
            assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0);
            assertFalse(flow.find(a.content,words).isSaveEnabled());
            assertNull(flow.find(a.content,"Share thought"));
            assertFalse(a.live.writing.saved);
            assertNotNull(a.live.writing.keptAt);
        });
        flow.tap("Edit writing");flow.see("Keep it");
        enter("  \n");
        flow.screen.onActivity(a->{
            assertFalse(flow.find(a.content,"Keep it").isEnabled());
            assertEquals(words,a.pauses.items().get(0).line);
        });
        enter("Updated synthetic note");flow.tap("Keep it");shown("Updated synthetic note",false);
        flow.tap("Calendar");flow.tap("Read writing");flow.see("Updated synthetic note");
        flow.tap("Back");flow.see("Timeline");shown("Updated synthetic note",false);
        assertTrue(flow.client.historyActions.isEmpty());
    }

    @Test public void writingAtTwoAmBelongsToItsOwnDateWhileBookmarkStaysWithEdition(){
        flow.client.prefs.edit().putBoolean("motion",false).commit();
        flow.begin();flow.see("Write");
        LocalDate keeper=LocalDate.of(2026,3,1);
        LocalDate edition=keeper.minusDays(1);
        PauseBook.Item note=new PauseBook.Item(edition+"-3","life-004",
                ThoughtLibrary.text(flow.app,"life-004"),true,"")
                .write("After midnight",keeper.atTime(2,8,17));
        assertTrue(new PauseBook(flow.client.prefs).storeWriting(note));
        flow.tap("Profile");flow.tap("Saved");flow.tap("Calendar");
        flow.see(tile(keeper,1));flow.see("Read writing");shown("After midnight",false);
        flow.tap("Previous month");flow.see(tile(edition,1));flow.see("Remove saved thought");
        shown("Read writing",false);
        flow.tap("Writing");flow.see(tile(keeper,1));flow.tap("Read writing");flow.see("After midnight");
        flow.tap("Edit writing");enter("Changed later");flow.tap("Keep it");
        flow.see(tile(keeper,1));shown("Changed later",false);
        PauseBook.Item stored=new PauseBook(flow.client.prefs).items().get(0);
        assertEquals(keeper.atTime(2,8),stored.keptAt);
        assertEquals("Changed later",stored.line);
        assertEquals(edition,stored.editionDate());
        flow.tap("Thoughts");flow.see(tile(edition,1));flow.see("Remove saved thought");
    }

    @Test public void syncedBookmarkDoesNotMaskOrErasePrivateWriting(){
        flow.client.prefs.edit().putBoolean("motion",false).commit();
        flow.begin();flow.tap("Profile");flow.tap("Saved");
        String edition="2026-02-27-3",id="life-004";
        String thought=ThoughtLibrary.text(flow.app,id);
        flow.screen.onActivity(a->{
            flow.client.historyGrant=java.util.UUID.randomUUID().toString();
            flow.client.history.restore(flow.client.historyGrant);
            a.live.syncedSaves.put(edition,id);
            a.pauses.store(new PauseBook.Item(edition,id,thought,false,"Local only"));
            a.draw(0);
        });
        flow.see("Read writing");flow.see("Remove saved thought");shown("Local only",false);
        flow.tap("Remove saved thought");flow.see("Save thought");
        flow.tap("Read writing");flow.see("Local only");
        flow.screen.onActivity(a->{
            assertFalse(a.live.writing.saved);
            assertNull(a.live.writing.keptAt);
            assertEquals("Local only",a.pauses.items().get(0).line);
        });
    }

    @Test public void delayedCloudListCannotRestoreARemovedBookmarkOverLocalWriting(){
        flow.client.prefs.edit().putBoolean("motion",false).commit();
        flow.begin();flow.tap("Profile");
        String date="2026-02-27",edition=date+"-3",id="life-004",other="life-001";
        String grant=java.util.UUID.randomUUID().toString();
        TaskCompletionSource<Map<String,Object>> list=new TaskCompletionSource<>();
        Map<String,Object> slots=new HashMap<>();
        for(String slot:new String[]{"1","3"}){
            Map<String,Object> entry=new HashMap<>();
            entry.put("editionId",date+"-"+slot);
            entry.put("thoughtId",slot.equals("3")?id:other);
            entry.put("saved",true);
            slots.put(slot,entry);
        }
        Map<String,Object> day=new HashMap<>(),reply=new HashMap<>();
        day.put("date",date);day.put("slots",slots);
        reply.put("days",Collections.singletonList(day));
        reply.put("enabled",true);reply.put("grant",grant);
        try {
            flow.screen.onActivity(a->{
                flow.client.historyGrant=grant;
                flow.client.history.restore(grant);
                flow.client.pendingHistoryList=list;
                a.live.syncedSaves.put(edition,id);
                a.pauses.store(new PauseBook.Item(edition,id,ThoughtLibrary.text(flow.app,id),true,"Private local note"));
            });
            flow.tap("Saved");flow.tap("Remove saved thought");flow.see("Save thought");
            assertEquals("unsave",flow.client.history.next().get("action"));
            list.setResult(reply);
            // The unrelated bookmark proves the delayed snapshot has been applied.
            flow.see(ThoughtLibrary.savedText(flow.app,other));
            flow.screen.onActivity(a->{
                assertEquals(Collections.singletonMap(date+"-1",other),a.live.syncedSaves);
                assertFalse(a.pauses.items().get(0).saved);
            });
            flow.tap("Read writing");flow.see("Private local note");
            flow.screen.onActivity(a->assertFalse(a.live.writing.saved));
        } finally {
            list.trySetResult(reply);
            flow.client.pendingHistoryList=null;
        }
    }

    @Test public void staleBookmarkCannotDeleteNewerWritingOrRecoverErasedWords() throws Exception{
        PauseBook book=new PauseBook(flow.client.prefs);
        PauseBook.Item snapshot=new PauseBook.Item("2026-02-28-3","","Original line",true,"");
        LocalDateTime kept=LocalDateTime.of(2026,3,1,1,54);
        PauseBook.Item withNote=snapshot.write("Earlier",kept);
        assertTrue(book.storeWriting(withNote.write("Latest",kept.plusDays(1))));
        book.setBookmark(snapshot,false);
        PauseBook.Item saved=book.items().get(0);
        assertEquals("Latest",saved.line);assertEquals(kept,saved.keptAt);assertFalse(saved.saved);
        String malformed=new org.json.JSONObject(saved.encode()).put("keptAt","?").toString();
        PauseBook.Item legacy=PauseBook.Item.restore(malformed);
        assertEquals("Latest",legacy.line);
        assertEquals(legacy.editionDate(),legacy.writingDate());
        assertTrue(book.storeWriting(saved.write("")));
        assertTrue(book.items().isEmpty());
        book.setBookmark(withNote,true);
        assertEquals("",book.items().get(0).line);assertNull(book.items().get(0).keptAt);
    }
}
