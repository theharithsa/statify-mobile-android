package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.view.View;
import android.widget.TextView;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** OfflineRunner only. No account, cloud history, publishing or external image editor is used. */
public final class ReaderBookmarksTest {
    private final AppFlows flow = new AppFlows();
    private Context app;
    private OfflineClient client;
    private GoodThings goods;
    private GoodThing story;
    private DailyCard.Wisdom wisdom;

    @Before public void start() {
        app = ApplicationProvider.getApplicationContext();
        client = (OfflineClient)LiveClient.get(app);
        client.companion = false;
        client.fixtureDate = null;
        client.simulatedCredential = null;
        client.reader = "offline-test";
        client.goodRequests = 0;
        client.clearReader();
        client.historyActions.clear();
        OnlineLibrary.resetForTest();
        goods = new GoodThings(client);
        story = DailyCard.library(app).morning(DailyCard.FIRST);
        wisdom = DailyCard.library(app).evening(DailyCard.FIRST);
    }

    @After public void clean() {
        if (flow.screen != null) flow.close();
        client.companion = false;
        client.fixtureDate = null;
        client.simulatedCredential = null;
        client.clearReader();
        OnlineLibrary.resetForTest();
    }

    private LocalDate city(String zone) {
        SharedPreferences.Editor settings = client.prefs.edit().putString("uid",client.reader);
        new City("fixture","Fixture","IN",zone).write(settings);
        assertTrue(settings.commit());
        return LocalDate.now(ZoneId.of(zone));
    }

    @Test public void actualCityDatesSurviveTravelAndNeverUseEditionDates() {
        LocalDate saved = city(OfflineClient.zoneAtHour(2));
        goods.toggle(wisdom);
        goods.toggle(story);
        assertEquals(saved,goods.savedDay(wisdom));
        assertEquals(saved,goods.savedDay(story));
        assertEquals(saved.toString(),client.prefs.getString("wisdom.saved."+wisdom.id,null));
        assertEquals("bundled:"+story.id,client.prefs.getString("good.saved."+story.id,null));
        city("+14:00");
        goods.choose(false);
        goods = new GoodThings(client);
        assertEquals(saved,goods.savedDay(goods.savedWisdom().get(0)));
        assertEquals(saved,goods.savedDay(goods.savedItems().get(0)));
        assertTrue(client.historyActions.isEmpty());
        assertEquals(0,client.goodRequests);
        goods.clearSaved();
        assertFalse(goods.hasSaves());
        assertNull(goods.savedDay(story));
        assertNull(goods.savedDay(wisdom));
        assertFalse(client.prefs.contains("good.saved-day."+story.id));
        assertFalse(client.prefs.contains("wisdom.saved."+wisdom.id));
        assertFalse(goods.enabled());
    }

    @Test public void legacyBookmarksAndDownloadedStoriesRemainReadableWithoutInventedDates() {
        city("UTC");
        GoodThing downloaded = GoodThing.read(GoodThingFileTest.data(DailyCard.FIRST.plusDays(20)),null);
        assertNotNull(downloaded);
        client.prefs.edit().putString("good.saved."+story.id,"bundled:"+story.id)
                .putString("good.saved."+downloaded.id,downloaded.copy())
                .putString("good.saved-day."+downloaded.id,"not-a-date")
                .putString("good.saved.wrong-key",downloaded.copy()).apply();
        List<GoodThing> items = goods.savedItems();
        assertEquals(2,items.size());
        for (GoodThing item : items) {
            assertNull(goods.savedDay(item));
            assertEquals(item.id.equals(story.id)?story.text:downloaded.text,item.text);
        }
        goods.toggle(downloaded);
        goods.toggle(downloaded);
        items = new GoodThings(client).savedItems();
        assertEquals(downloaded.url,items.get(0).url);
        assertNotNull(goods.savedDay(items.get(0)));
        assertNull(goods.savedDay(items.get(1)));
    }

    @Test public void mismatchedAccountCannotReadOrToggleAndSessionEndErasesBoth() {
        city("UTC");
        goods.toggle(story);
        goods.toggle(wisdom);
        client.simulatedCredential = "unrelated-fixture";
        assertTrue(goods.savedItems().isEmpty());
        assertTrue(goods.savedWisdom().isEmpty());
        assertFalse(goods.saved(wisdom));
        assertFalse(goods.saved(story));
        assertNull(goods.savedDay(wisdom));
        assertNull(goods.savedDay(story));
        goods.toggle(wisdom);
        goods.toggle(story);
        client.simulatedCredential = null;
        assertTrue(goods.saved(story));
        assertTrue(goods.saved(wisdom));
        client.signOutLocally();
        city("UTC");
        assertFalse(goods.hasSaves());
        goods.toggle(story);
        goods.toggle(wisdom);
        assertTrue(client.deleteAccount(null).isSuccessful());
        city("UTC");
        assertFalse(goods.hasSaves());
    }

    private String asset(String name) throws Exception {
        StringBuilder raw = new StringBuilder();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                app.getAssets().open(name+".json"),StandardCharsets.UTF_8))) {
            for (String row; (row=in.readLine())!=null;) raw.append(row);
        }
        return raw.toString();
    }

    @Test public void acceptedCorrectionsAndIndependentHoldsApplyToExistingBookmarks() throws Exception {
        city("UTC");
        goods.toggle(story);
        goods.toggle(wisdom);
        JSONArray books = new JSONArray(asset("wisdom"));
        for (int i=0;i<books.length();i++) {
            JSONObject book = books.getJSONObject(i);
            book.put("id",book.optString("id","wisdom-"+book.getString("art")));
            if (wisdom.id.equals(book.getString("id"))) book.put("explanation","Updated test explanation.");
        }
        JSONArray stories = new JSONArray(asset("mornings"));
        for (int i=0;i<stories.length();i++)
            if (story.id.equals(stories.getJSONObject(i).getString("id")))
                stories.getJSONObject(i).put("title","Updated test title");
        JSONObject next = new JSONObject().put("version",OnlineLibrary.BUNDLED_VERSION+1)
                .put("thoughts",new JSONObject(asset("thoughts")))
                .put("reflections",new JSONObject(asset("reflections")))
                .put("wisdom",books).put("mornings",stories).put("hidden",new JSONArray());
        OnlineLibrary corrected = new OnlineLibrary(next.toString(),null);
        OnlineLibrary.use(corrected,Collections.emptySet());
        assertEquals("Updated test title",goods.savedItems().get(0).title);
        assertEquals("Updated test explanation.",goods.savedWisdom().get(0).explanation);
        OnlineLibrary.use(corrected,new HashSet<>(Arrays.asList("news:"+story.id,"wisdom:"+wisdom.id)));
        assertFalse(goods.hasSaves());
        assertFalse(goods.saved(wisdom));
        assertFalse(goods.saved(story));
        goods.toggle(wisdom);
        goods.toggle(story);
        OnlineLibrary.use(corrected,Collections.emptySet());
        assertTrue(goods.saved(story));
        assertTrue(goods.saved(wisdom));
    }

    @Test public void visibleStoryBookmarkSurvivesReopening() { reader(false); }
    @Test public void visibleWisdomBookmarkSurvivesReopening() { reader(true); }

    private void reader(boolean evening) {
        flow.start();
        client.companion = evening;
        client.fixtureDate = DailyCard.FIRST;
        client.prefs.edit().putBoolean("motion",false).apply();
        flow.begin();
        String door = evening?"One wise line":"One good thing";
        String name = evening?"wisdom":"good thing";
        flow.tap(door);
        checkButton("Save "+name,"Save");
        flow.tap("Save "+name);
        checkButton("Remove saved "+name,"Saved");
        flow.tap("Close "+name);
        flow.screen.recreate();
        flow.tap(door);
        checkButton("Remove saved "+name,"Saved");
        flow.tap("Remove saved "+name);
        checkButton("Save "+name,"Save");
        assertFalse(goods.hasSaves());
        assertTrue(client.historyActions.isEmpty());
        assertNull(client.report);
    }

    private void checkButton(String description,String label) {
        flow.see(description);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a -> {
            View control = flow.find(a.reading.panel,description);
            assertTrue(control.isFocusable() && control.isClickable() && control.isEnabled());
            control.requestRectangleOnScreen(new Rect(0,0,control.getWidth(),control.getHeight()),true);
            Rect visible = new Rect();
            assertTrue(control.getGlobalVisibleRect(visible));
            assertTrue(visible.height() >= a.dp(48) && visible.width() >= a.dp(48));
            View text = flow.find(control,label);
            assertTrue(text instanceof TextView && text.isShown() && text.getGlobalVisibleRect(visible));
            assertEquals("Saved".equals(label),control.isSelected());
        });
    }
}
