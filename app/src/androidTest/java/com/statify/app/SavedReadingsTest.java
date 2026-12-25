package com.statify.app;

import androidx.core.view.ViewCompat;
import androidx.test.platform.app.InstrumentationRegistry;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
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

    @Test public void calendarThoughtRequiresMatchingNonSensitiveEditionForShareAndReflection() throws Exception{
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
                assertEquals(!sensitive,flow.find(a.reading.panel,"Written and checked with AI")!=null);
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
}
