package com.statify.app;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.core.app.ApplicationProvider;
import com.google.android.gms.tasks.Tasks;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercise the real Android parser, cache, cards and offline transport without opening a connection. */
public final class OnlineLibraryTest {
    private static final String ID = "life-004";
    private static final String CORRECTED = "A corrected test reading.";
    private static final LocalDate JAN = LocalDate.of(2027, 1, 1);
    private Context app;
    private OfflineClient client;
    private SharedPreferences disk;
    private String seed;

    @Before public void setUp() throws Exception {
        Context target = ApplicationProvider.getApplicationContext();
        client = (OfflineClient) LiveClient.get(target);
        client.simulatedCredential = null;
        client.failReport = false;
        client.report = null;
        client.clearReader();
        disk = target.getSharedPreferences("test-public-editions", Context.MODE_PRIVATE);
        assertTrue(disk.edit().clear().commit());
        app = new ContextWrapper(target) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return "editorial-public-v1".equals(name) ? disk : super.getSharedPreferences(name, mode);
            }
        };
        OnlineLibrary.resetForTest();
        JSONArray books = new JSONArray(asset("wisdom"));
        for (int i = 0; i < books.length(); i++) {
            JSONObject book = books.getJSONObject(i);
            book.put("id", "wisdom-" + book.getString("art"));
        }
        seed = new JSONObject().put("version", 1)
                .put("thoughts", new JSONObject(asset("thoughts")))
                .put("reflections", new JSONObject(asset("reflections")))
                .put("wisdom", books).put("mornings", new JSONArray(asset("mornings")))
                .put("hidden", new JSONArray()).toString();
    }

    @After public void clean() {
        OnlineLibrary.resetForTest();
        if (disk != null) disk.edit().clear().commit();
        if (client != null) {
            client.report = null;
            client.clearReader();
        }
    }

    private String asset(String name) throws Exception {
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                app.getAssets().open(name + ".json"), StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) text.append(line);
        }
        return text.toString();
    }

    private JSONObject correction() throws JSONException {
        JSONObject next = new JSONObject(seed).put("version", 2);
        JSONArray rows = next.getJSONObject("thoughts").getJSONArray("thoughts");
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (ID.equals(row.getString("id"))) row.put("text", CORRECTED);
        }
        next.getJSONObject("reflections").getJSONObject(ID).put("thought", CORRECTED);
        next.getJSONArray("mornings").getJSONObject(0).put("title", "Corrected headline");
        return next;
    }

    private void reject(String raw, OnlineLibrary previous) {
        try {
            new OnlineLibrary(raw, previous);
            fail("Accepted invalid or stale reading data");
        } catch (JSONException expected) {
            // A rejected candidate must leave the previous copy intact.
        }
        assertSame(previous.data, OnlineLibrary.data());
    }

    @Test public void countsDistinctCityDaysAcrossSixAmAndGapsWithoutAnalytics() {
        SharedPreferences p = client.prefs;
        p.edit().putBoolean("usage.opt-in.v1", false).putBoolean("remember", false).commit();
        ZonedDateTime morning = JAN.atTime(6, 0).atZone(ZoneId.of("Asia/Kolkata"));
        assertEquals(JAN.minusDays(1), Visits.date(Edition.windowAt(morning.minusSeconds(1))));
        assertEquals(JAN, Visits.date(Edition.windowAt(morning)));
        for (ZonedDateTime visit : Arrays.asList(morning, morning, morning.plusHours(12),
                morning.plusDays(1).minusSeconds(1))) Visits.record(p, Edition.windowAt(visit));
        assertEquals(1, Visits.count(p));
        Visits.record(p, Edition.windowAt(morning.plusDays(4)));
        Visits.record(p, Edition.windowAt(morning));
        assertEquals(2, Visits.count(p));
        assertFalse(p.contains("usage.jan-2027"));
        client.signOutLocally();
        assertEquals(0, Visits.count(p));
    }

    @Test public void previewAndScheduledWeekUseTheSameSevenCards() throws Exception {
        OnlineLibrary first = new OnlineLibrary(seed, null);
        OnlineLibrary.use(first, Collections.emptySet());
        DailyCard cards = DailyCard.library(app);
        assertNull(cards.morning(DailyCard.preview(JAN.minusDays(8))));
        assertNull(cards.morning(DailyCard.preview(JAN.plusDays(7))));
        for (int i = 0; i < 7; i++) {
            LocalDate day = JAN.plusDays(i);
            assertEquals(day, DailyCard.preview(day.minusDays(7)));
            assertEquals(day, DailyCard.preview(day));
            assertEquals(day.toString(), cards.morning(day).day);
            assertNotNull(cards.evening(day));
        }
        assertEquals(11, first.data.getJSONArray("wisdom").length());
        assertEquals(1, new OnlineLibrary(seed, first).version);
    }

    @Test public void correctsCachedEditionsThenWithdrawsAllReadingTypes() throws Exception {
        OnlineLibrary first = new OnlineLibrary(seed, null);
        OnlineLibrary.use(first, Collections.emptySet());
        String original = ThoughtLibrary.text(app, ID);
        assertNotNull(Reflection.find(app, original));
        String book = DailyCard.library(app).evening(JAN).id;
        String news = DailyCard.library(app).morning(JAN).id;
        long window = EditionBook.window(JAN, 3);
        SharedPreferences.Editor edit = client.prefs.edit();
        new City("bengaluru", "Bengaluru", "IN", "Asia/Kolkata").write(edit);
        edit.commit();
        JSONObject cached = new JSONObject().put("slot", 3).put("localDate", JAN.toString())
                .put("editionId", Edition.id(window)).put("city", "Bengaluru").put("country", "IN")
                .put("zone", "Asia/Kolkata").put("expiresMs", System.currentTimeMillis() + 120000)
                .put("sensitive", false).put("thoughtId", ID).put("thought", original);
        new EditionThought(cached, window).cache(client.prefs);
        JSONObject update = correction();
        OnlineLibrary fixed = new OnlineLibrary(update.toString(), first);
        OnlineLibrary.use(fixed, Collections.emptySet());
        assertEquals(CORRECTED, EditionThought.cached(client.prefs, window).thought);
        assertEquals(CORRECTED, ThoughtLibrary.savedText(app, ID));
        assertEquals(ID, OnlineLibrary.idFor(CORRECTED));
        assertNull(Reflection.find(app, original));
        assertEquals(ID, Reflection.find(app, CORRECTED)[0]);
        assertEquals("Corrected headline", DailyCard.library(app).morning(JAN).title);
        update.put("version", 3).getJSONArray("hidden").put("reflection:" + ID)
                .put("news:" + news).put("wisdom:" + book);
        OnlineLibrary withdrawn = new OnlineLibrary(update.toString(), fixed);
        OnlineLibrary.use(withdrawn, Collections.emptySet());
        assertNull(Reflection.find(app, CORRECTED));
        assertEquals(CORRECTED, ThoughtLibrary.text(app, ID));
        assertNull(DailyCard.library(app).morning(JAN));
        assertNull(DailyCard.library(app).restore("bundled:" + news));
        DailyCard.Wisdom replacement = DailyCard.library(app).evening(JAN);
        assertTrue(replacement == null || !book.equals(replacement.id));
        OnlineLibrary.use(withdrawn, Collections.singleton("thought:" + ID));
        assertNull(ThoughtLibrary.text(app, ID));
        assertNull(ThoughtLibrary.savedText(app, ID));
        assertNull(EditionThought.cached(client.prefs, window));
        assertFalse(client.prefs.contains(EditionThought.CACHE + window));
    }

    @Test public void malformedStaleOrIncompleteCandidatesLeaveTheLastGoodCopy() throws Exception {
        OnlineLibrary first = new OnlineLibrary(seed, null);
        OnlineLibrary good = new OnlineLibrary(correction().toString(), first);
        OnlineLibrary.use(good, Collections.emptySet());
        reject(seed, good);
        reject(new JSONObject(seed).put("version", 2).toString(), good);
        reject(seed + "{}", good);
        reject("{", good);
        reject(new String(new char[OnlineLibrary.MAX_BYTES + 1]), good);
        JSONObject bad = correction().put("version", 3);
        bad.getJSONArray("hidden").put("news:nonexistent");
        reject(bad.toString(), good);
        bad = correction().put("version", 3);
        bad.getJSONArray("wisdom").remove(1);
        reject(bad.toString(), good);
        bad = correction().put("version", 3);
        bad.getJSONArray("mornings").getJSONObject(0).put("url", "http://example.org/");
        reject(bad.toString(), good);
        bad = correction().put("version", 3);
        bad.getJSONObject("thoughts").put("showUnreviewed", true);
        reject(bad.toString(), good);
        bad = correction().put("version", 3);
        bad.getJSONObject("reflections").getJSONObject(ID).put("thought", "Different thought");
        reject(bad.toString(), good);
        bad = correction().put("version", 3);
        bad.getJSONObject("reflections").getJSONObject(ID).put("reflection", "Only one paragraph?");
        reject(bad.toString(), good);
        assertEquals(CORRECTED, OnlineLibrary.resolve(ID, "old"));
    }

    @Test public void offlinePairsMatchExactActiveThoughtsAndEndWithOneQuestion() throws Exception {
        JSONObject notes = new JSONObject(asset("reflections"));
        JSONArray rows = new JSONObject(asset("thoughts")).getJSONArray("thoughts");
        int active=0, paired=0, held=0;
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i);
            String id=row.getString("id");
            if(!row.getBoolean("active")){assertFalse(notes.has(id));continue;}
            active++;
            String title=ThoughtLibrary.text(app,id);
            if(OnlineLibrary.hidden("thought",id)){
                assertNull(title);
                assertNull(Reflection.find(app,row.getString("text")));
                held++;
                continue;
            }
            assertEquals(row.getString("text"),title);
            String[] pair=Reflection.find(app,title);
            if(!notes.has(id)){ assertNull(id,pair); continue; }
            assertNotNull(id,pair);
            assertEquals(id,pair[0]);
            assertEquals(notes.getJSONObject(id).getString("reflection"),pair[1]);
            assertTrue(id,Reflection.valid(pair[1]));
            paired++;
        }
        assertEquals(160,active);
        assertEquals(7,held);
        assertEquals(notes.length(),paired+held);
        assertEquals(153,paired);
    }

    @Test public void firstOpenAndUnprotectedCacheRespectIndividualWithdrawals() throws Exception {
        OnlineLibrary.restore(app);
        for(int phase=0;phase<3;phase++){
            if(phase>0){
                JSONObject packet=new JSONObject(seed).put("version",phase==1?6:7);
                if(phase==2)packet.put("hidden",new JSONArray(Arrays.asList(
                        "thought:emotions-052","wisdom:wisdom-web")));
                OnlineLibrary.use(new OnlineLibrary(packet.toString(),null),Collections.emptySet());
            }
            for(String id:Arrays.asList("emotions-052","emotions-014","emotions-037","emotions-098",
                    "love-045","love-051","love-065")){
                assertNull(id,ThoughtLibrary.text(app,id));
                assertTrue(OnlineLibrary.hidden("reflection",id));
                assertTrue(OnlineLibrary.widgetHidden(app,id));
            }
            DailyCard cards=DailyCard.library(app);
            for(String art:Arrays.asList("moon","pool","door","web"))
                assertNull(cards.restoreWisdom("wisdom-"+art));
            for(int i=0;i<31;i++)assertNotNull(cards.evening(JAN.plusDays(i)));
            assertNotNull(cards.restoreWisdom("wisdom-web-f02377f61c81e71d"));
        }
        OnlineLibrary.use(null,Collections.singleton("wisdom:wisdom-web-f02377f61c81e71d"));
        assertNull(DailyCard.library(app).restoreWisdom("wisdom-web-f02377f61c81e71d"));
    }

    @Test public void oldDiskCannotReplaceTheReviewedAssetOrClearAHold() throws Exception {
        JSONObject older = new JSONObject(seed).put("version", 4);
        older.getJSONObject("reflections").remove("emotions-002");
        disk.edit().putString("copy", older.toString()).putString("etag","v4")
                .putStringSet("holds", Collections.singleton("reflection:" + ID)).commit();
        OnlineLibrary.restore(app);
        assertEquals(6, OnlineLibrary.version());
        assertNull(OnlineLibrary.data());
        assertNotNull(Reflection.find(app, ThoughtLibrary.text(app, "emotions-002")));
        assertNull(Reflection.find(app, ThoughtLibrary.text(app, ID)));
    }

    @Test public void offlineRestartKeepsCorrectionsAndIndependentHolds() throws Exception {
        String corrected = correction().put("version",6).toString();
        disk.edit().putString("copy", corrected).putString("etag", "v6").commit();
        OnlineLibrary.restore(app);
        assertEquals(6, OnlineLibrary.version());
        assertFalse(OnlineLibrary.apply(app));
        OnlineLibrary.hold(app, "thought:" + ID);
        assertEquals(CORRECTED, ThoughtLibrary.text(app, ID));
        assertTrue(OnlineLibrary.apply(app));
        assertFalse(OnlineLibrary.apply(app));
        assertTrue(OnlineLibrary.hidden("reflection", ID));
        assertNull(OnlineLibrary.resolve(ID, "old"));
        OnlineLibrary.resetForTest();
        OnlineLibrary.restore(app);
        assertEquals(6, OnlineLibrary.version());
        assertNull(ThoughtLibrary.text(app, ID));
        assertEquals("Corrected headline", DailyCard.library(app).morning(JAN).title);
        disk.edit().remove("holds").commit();
        assertTrue(OnlineLibrary.apply(app));
        assertEquals(CORRECTED, ThoughtLibrary.text(app, ID));
        OnlineLibrary.resetForTest();
        disk.edit().putString("copy", "{").commit();
        OnlineLibrary.restore(app);
        assertNull(OnlineLibrary.data());
        assertEquals(new OnlineLibrary(seed, null).texts.get(ID), ThoughtLibrary.text(app, ID));
        assertNotNull(DailyCard.library(app).morning(JAN));
    }

    @Test public void correctingLocalBookmarksDoesNotMoveWritingOrAuthorizeCloudHistory() throws Exception {
        String old=new OnlineLibrary(seed,null).texts.get(ID);
        String edition="2027-01-01-3";
        PauseBook book=new PauseBook(client.prefs);
        PauseBook.Item initial=book.item(edition,"",old).bookmark(true).write("offline test");
        book.store(initial);
        JSONObject library=new JSONObject(seed);
        JSONArray rows=library.getJSONObject("thoughts").getJSONArray("thoughts");
        for(int i=0;i<rows.length();i++)if(ID.equals(rows.getJSONObject(i).getString("id")))
            rows.getJSONObject(i).put("text",CORRECTED);
        library.getJSONObject("reflections").getJSONObject(ID).put("thought",CORRECTED);
        OnlineLibrary next=new OnlineLibrary(library.toString(),null);
        OnlineLibrary.use(next,Collections.emptySet());
        PauseBook.Item item=book.offline(edition,ID,CORRECTED,app);
        assertEquals(initial.key(),item.key());assertEquals(CORRECTED,item.title(app));
        assertFalse(item.issued());assertTrue(item.saved);assertEquals("offline test",item.line);
        book.store(item.write("kept"));
        OnlineLibrary.use(next,Collections.singleton("thought:"+ID));
        assertNull(book.items().get(0).title(app));
        assertEquals("kept",book.items().get(0).line);assertEquals(1,book.items().size());
    }

    @Test public void reportingDoesNotDependOnAnalyticsOrIncludePrivateFields() throws Exception {
        client.prefs.edit().putString("uid", "synthetic-reader").putBoolean("usage.opt-in.v1", false).commit();
        for (String kind : Arrays.asList("thought", "reflection", "news", "wisdom")) {
            String id = kind.equals("news") ? "jan27-roman" : kind.equals("wisdom")
                    ? "wisdom-river" : ID;
            Tasks.await(client.reportEdition(kind, id, 2, "incorrect"), 4, TimeUnit.SECONDS);
            assertEquals(new HashSet<>(Arrays.asList("kind", "itemId", "contentVersion", "reason", "appVersion")),
                    client.report.keySet());
            assertEquals(kind, client.report.get("kind"));
            assertEquals(id, client.report.get("itemId"));
            assertEquals(2, client.report.get("contentVersion"));
            assertEquals("incorrect", client.report.get("reason"));
            assertEquals(BuildConfig.VERSION_NAME, client.report.get("appVersion"));
        }
        assertFalse(client.prefs.contains("usage.jan-2027"));
    }

    @Test public void approvedFirestoreCopySurvivesRestartAndInvalidResponsesButNotSafetyHolds() {
        OnlineLibrary.restore(app);
        String title="A thought can visit tonight without moving in.";
        String words="A test paragraph.\n\nWhat do you notice?";
        String source="https://www.gutenberg.org/ebooks/123";
        String original=Reflection.find(app,title)[1];
        Map<String,Object> row=new HashMap<>(),publicCopy=new HashMap<>(),review=new HashMap<>();
        row.put("thought",title);row.put("reflection",words);row.put("sourceUrl",source);row.put("reviewed",true);
        review.put("editor","PASS");review.put("independent","PASS");
        publicCopy.put("status","published");publicCopy.put("reviews",review);
        publicCopy.put("version",4);publicCopy.put("libraryVersion",6);
        publicCopy.put("removed",Collections.emptyList());
        publicCopy.put("reflections",Collections.singletonMap(ID,row));
        publicCopy.put("contentDigest","27e9355f746fae68f53c7100f0bcd9e8579f72cdd825a79de056f2485f110869");
        publicCopy.put("tag",ThoughtLibrary.digest(String.join("\0",(String)publicCopy.get("contentDigest"),"4","6","",ID,title,words,source)));
        OnlineLibrary.acceptCheck(app,Collections.emptySet(),publicCopy);
        assertEquals(original,Reflection.find(app,title)[1]);
        assertTrue(OnlineLibrary.apply(app));
        assertArrayEquals(new String[]{ID,words,source},Reflection.find(app,title));
        OnlineLibrary.resetForTest();
        OnlineLibrary.restore(app);
        assertArrayEquals(new String[]{ID,words,source},Reflection.find(app,title));
        row.put("reflection","Unexpected content.\n\nIs this new?");
        OnlineLibrary.acceptCheck(app,Collections.singleton("reflection:"+ID),publicCopy);
        assertTrue(OnlineLibrary.apply(app));
        assertNull(Reflection.find(app,title));
        OnlineLibrary.acceptCheck(app,Collections.emptySet(),null);
        assertTrue(OnlineLibrary.apply(app));
        assertArrayEquals(new String[]{ID,words,source},Reflection.find(app,title));
        OnlineLibrary.acceptCheck(app,Collections.singleton("thought:"+ID),null);
        assertTrue(OnlineLibrary.apply(app));
        assertNull(Reflection.find(app,title));
    }

    @Test public void weeklyUpdatesPersistAndCannotRewriteParentsOrIgnoreWithdrawals() throws Exception {
        JSONObject copy=new JSONObject(seed).put("version",6);
        disk.edit().putString("copy",copy.toString()).commit();
        OnlineLibrary.restore(app);
        String id="life-600001", title="An extra test thought.";
        String text="A new passage.\n\nWhat do you see?";
        JSONObject line=new JSONObject(copy.getJSONObject("thoughts").getJSONArray("thoughts").getJSONObject(0).toString())
                .put("id",id).put("text",title);
        JSONObject note=new JSONObject().put("thought",title).put("reflection",text).put("reviewed",true);
        assertEquals("https://example.org/#V30",DailyCard.Wisdom.source("wisdom-tree-other","tree",
                "Matthew 11:30","fixture","https://example.org/#V28"));
        assertEquals("https://example.org/#119:105",DailyCard.Wisdom.source("wisdom-dawn-other","dawn",
                "Psalm 119:105, part","fixture","https://example.org/#:~:text=previous"));
        String bookId="wisdom-river-abcde01234567890";
        JSONObject book=new JSONObject(copy.getJSONArray("wisdom").getJSONObject(0).toString())
                .put("id",bookId).put("line","A fixture from the same edition.");
        JSONObject extra=new JSONObject().put("version",1).put("thoughts",new JSONArray().put(line))
                .put("reflections",new JSONObject().put(id,note)).put("wisdom",new JSONArray().put(book));
        assertTrue(OnlineLibrary.acceptWeekly(app,extra.toString()));
        assertTrue(OnlineLibrary.apply(app));
        assertEquals(title,ThoughtLibrary.text(app,id));
        assertEquals(text,Reflection.find(app,title)[1]);
        assertTrue(OnlineLibrary.data().getJSONArray("wisdom").toString().contains(bookId));
        assertFalse(OnlineLibrary.acceptWeekly(app,extra.toString()));
        extra.put("version",2);
        note.put("reflection","Rewritten body.\n\nAnother question?");
        assertFalse(OnlineLibrary.acceptWeekly(app,extra.toString()));
        note.put("reflection",text);
        book.put("sourceUrl","https://example.org/unsuitable");
        assertFalse(OnlineLibrary.acceptWeekly(app,extra.toString()));
        OnlineLibrary.resetForTest();
        OnlineLibrary.restore(app);
        assertEquals(text,Reflection.find(app,title)[1]);
        assertEquals(6,OnlineLibrary.version());
        OnlineLibrary.hold(app,"thought:"+id);
        assertTrue(OnlineLibrary.apply(app));
        assertNull(ThoughtLibrary.text(app,id));
        assertNull(Reflection.find(app,title));
    }
}
