package com.statify.app;

import android.content.res.Configuration;
import android.os.Build;
import android.text.Layout;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.view.ViewCompat;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.TaskCompletionSource;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** OfflineRunner only. No system clock, font preferences or live accounts are changed. */
public final class HomeEditionTest {
    private static final String STAY = "Stay with this thought", OPEN = "Open thought";
    private static final String MORNING = "emotions-002", EVENING = "life-004", PLAIN = "life-001";
    private final AppFlows flow = new AppFlows();

    @Before public void start() { flow.start(); }
    @After public void close() { flow.close(); }

    private String open(boolean evening, String id, int days) {
        OfflineClient client = flow.client;
        client.fixtureDate = DailyCard.FIRST;
        client.companion = evening;
        client.prefs.edit().putBoolean("dark", evening).putBoolean("motion", false).apply();
        flow.topics();
        flow.tap(id.startsWith("emotions-") ? "Emotions" : "Life");
        flow.tap("Continue with my choices");
        flow.see("See my edition");
        String line = ThoughtLibrary.text(flow.app, id);
        assertNotNull(id, line);
        flow.screen.onActivity(a -> {
            // Put this synthetic city at the study's 62% morning / 30% evening positions.
            ZonedDateTime utc = ZonedDateTime.now(ZoneOffset.UTC);
            int minute = evening ? 21 * 60 + 36 : 13 * 60 + 26;
            int delta = Math.floorMod(minute - utc.getHour() * 60 - utc.getMinute() + 720, 1440) - 720;
            ZoneOffset offset = ZoneOffset.ofTotalSeconds(delta * 60);
            City city = a.live.chosen;
            a.live.chosen = new City(city.id, city.city, city.country, offset.getId());
            ZonedDateTime now = utc.withZoneSameInstant(offset);
            LocalDate day = Edition.dateAt(now);
            Set<String> earlier = new HashSet<>();
            for (int n = 1; n < days; n++) earlier.add(day.minusDays(n).toString());
            client.prefs.edit().putStringSet(Visits.KEY, earlier).apply();

            Map<String,Object> edition = client.edition(false);
            edition.put("zone", offset.getId());
            edition.put("localDate", day.toString());
            edition.put("slot", Edition.slot(now.getHour()));
            edition.put("editionId", Edition.id(Edition.windowAt(now)));
            edition.put("thoughtId", id);
            edition.put("thought", line);
            client.pending = new TaskCompletionSource<>();
            client.pending.setResult(Collections.singletonMap("edition", edition));
        });
        flow.tap("See my edition");flow.tap("Skip");
        flow.see(line);
        flow.see(evening ? "One wise line" : "One good thing");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a -> {
            assertEquals(MainActivity.HOME, a.page);
            assertNotNull(a.live.current);
            assertEquals(id, a.live.current.thoughtId);
            assertEquals(days, Visits.count(a.prefs));
            assertEquals(evening, a.dark);
            assertFalse(a.motion());
        });
        return line;
    }

    private View target(MainActivity a, String label) { return target(a, a.content, label); }

    private View target(MainActivity a, View root, String label) {
        View v = flow.find(root, label);
        assertNotNull(label, v);
        while (v != root && !v.isClickable() && v.getParent() instanceof View) v = (View)v.getParent();
        assertTrue(label, v != root && v.isShown() && v.isClickable() && v.isEnabled() && v.isFocusable());
        assertTrue(label + " " + v.getWidth() + " x " + v.getHeight() + " (minimum " + a.dp(48) + ")", v.getWidth() >= a.dp(48) && v.getHeight() >= a.dp(48));
        return v;
    }

    private static int top(View v) {
        int[] xy = new int[2];
        v.getLocationInWindow(xy);
        return xy[1];
    }

    private static int bottom(View v) { return top(v) + v.getHeight(); }

    private static int left(View v) {
        int[] xy = new int[2];
        v.getLocationInWindow(xy);
        return xy[0];
    }

    private static float centerX(View v) { return left(v) + v.getWidth() / 2f; }

    private static View child(ViewGroup group, Class<?> type) {
        for (int i = 0; i < group.getChildCount(); i++)
            if (type.isInstance(group.getChildAt(i))) return group.getChildAt(i);
        throw new AssertionError("Missing " + type.getSimpleName());
    }

    // Measure the drawn lines too. A full-width TextView can still paint its text on the left.
    private static void centered(MainActivity a, View door, TextView text) {
        Layout layout = text.getLayout();
        assertNotNull(layout);
        for (int i = 0; i < layout.getLineCount(); i++) {
            float mid = left(text) + text.getTotalPaddingLeft()
                    + (layout.getLineLeft(i) + layout.getLineRight(i)) / 2f;
            assertEquals(text.getText().toString(), centerX(door), mid, a.dp(1) + 1f);
            assertEquals(0, layout.getEllipsisCount(i));
        }
    }

    private void checkDoors(MainActivity a, boolean evening, boolean daily) {
        String label = evening ? "One wise line" : "One good thing";
        ViewGroup write = (ViewGroup)target(a, "Write");
        assertSame(write, target(a, "Keep it, or let it go"));
        ViewGroup pair = (ViewGroup)write.getParent();
        View pen = child(write, WisdomArt.class);
        TextView writeTitle = (TextView)flow.find(write, "Write");
        assertEquals(centerX(write), centerX(pen), 1f);
        centered(a, write, writeTitle);
        centered(a, write, (TextView)flow.find(write, "Keep it, or let it go"));
        assertNull(flow.find(pair, "Share thought"));
        target(a, "Share thought");
        if (!daily) {
            assertFalse(a.live.goods.enabled());
            assertNull(flow.find(a.content, "One good thing"));
            assertNull(flow.find(a.content, "One wise line"));
            assertEquals(pair.getWidth(), write.getWidth());
            assertEquals(centerX(a.content), centerX(write), 1f);
            return;
        }
        ViewGroup reading = (ViewGroup)target(a, label);
        String caption = evening ? DailyCard.library(a).evening(DailyCard.FIRST).origin() : "Today’s story";
        assertSame(reading, target(a, caption));
        assertSame(pair, reading.getParent());
        assertTrue(Math.abs(reading.getWidth() - write.getWidth()) <= 1);
        assertTrue(reading.getWidth() + write.getWidth() >= pair.getWidth() - a.dp(2));
        assertEquals(reading.getHeight(), write.getHeight());
        assertTrue(reading.getRight() <= write.getLeft());
        assertEquals(top(reading), top(write));
        View art = child(reading, WisdomArt.class);
        TextView heading = (TextView)flow.find(reading, label);
        assertEquals(centerX(reading), centerX(art), 1f);
        centered(a, reading, heading);
        centered(a, reading, (TextView)flow.find(reading, caption));
        assertEquals(top(flow.find(reading, caption)), top(flow.find(write, "Keep it, or let it go")));
        assertEquals(top(art), top(pen));
        assertEquals(top(heading) + heading.getBaseline(), top(writeTitle) + writeTitle.getBaseline());
    }

    private void checkLayout(MainActivity a, String line, boolean evening) {
        View quote = flow.find(a.content, line);
        assertTrue(ViewCompat.isAccessibilityHeading(quote));
        assertSame(quote, target(a, line));
        boolean paired = Reflection.find(a, line) != null;
        View hint = target(a, paired ? STAY : OPEN);
        assertNull(flow.find(a.content, paired ? OPEN : STAY));
        checkDoors(a, evening, true);
        View days = flow.find(a.content, " Today’s line is gold.");
        assertNotNull(days);
        View arc = child((ViewGroup)a.goodPanel.getParent(), Horizon.class);
        assertTrue(bottom(a.todayArt) <= top(days));
        assertTrue(bottom(days) <= top(quote));
        assertTrue(bottom(quote) <= top(hint));
        assertTrue(bottom(hint) <= top(arc));
        assertTrue(bottom(arc) <= top(target(a, "Write")));
        View support = target(a, "Talk to someone");
        assertTrue(bottom(a.scroll) <= top(support));
        assertNotNull(flow.find(a.content, evening ? "Next edition at 6 am" : "Next edition at 6 pm"));
        for (String removed : new String[]{"I’m here", "I'm here", "Helpful", "Less like this",
                "Save thought", "Report this thought", "Report a mistake",
                "Save good thing", "Share good thing", "Tap the thought"})
            assertNull(removed, flow.find(a.content, removed));
    }

    private void capture(String name) throws Exception {
        if (!"true".equals(InstrumentationRegistry.getArguments().getString("captureHome15"))) return;
        flow.screen.onActivity(a -> {
            assertEquals(MainActivity.HOME, a.page);
            assertNull(a.live.writing);
            if ("home15-expanded".equals(name))
                assertEquals("Thought", ViewCompat.getAccessibilityPaneTitle(a.reading.panel));
            else if ("home15-paired".equals(name))
                assertEquals("Reflection", ViewCompat.getAccessibilityPaneTitle(a.reading.panel));
            else assertNull(a.reading);
        });
        flow.shot(name);
    }

    @Test public void reviewMorningStoryAndEvening() throws Exception {
        String morning = open(false, MORNING, 12);
        flow.screen.onActivity(a -> checkLayout(a, morning, false));
        capture("home15-morning");
        if ("true".equals(InstrumentationRegistry.getArguments().getString("captureHome15"))) {
            flow.screen.onActivity(a -> a.scroll.scrollTo(0, a.body.getHeight()));
            capture("home15-actions");
        }
        flow.tap("One good thing");
        GoodThing story = DailyCard.library(flow.app).morning(DailyCard.FIRST);
        flow.see(story.title);
        flow.see("Read at NASA");
        flow.screen.onActivity(a -> {
            assertNotNull(a.reading);
            assertNotNull(flow.find(a.reading.panel, story.text));
            assertNull(a.live.writing);
        });

        flow.close();
        flow.start();
        String evening = open(true, EVENING, 47);
        flow.screen.onActivity(a -> {
            checkLayout(a, evening, true);
            assertNull(a.reading);
            assertNull(a.live.writing);
        });
        capture("home15-evening");
    }

    private static void noExtraReading(View root, String line) {
        if (root instanceof TextView) {
            String text = ((TextView)root).getText().toString();
            assertTrue("Unexpected text in standalone thought", text.isEmpty() || line.equals(text)
                    || "Morning thought".equals(text) || "Evening thought".equals(text)
                    || "Write about it".equals(text));
        } else if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)root;
            for (int i = 0; i < group.getChildCount(); i++) noExtraReading(group.getChildAt(i), line);
        }
    }

    // Exercise the actual Today click and paragraph views with the public bundle.
    // The fixtures reuse one activity per time of day to avoid 160 onboarding runs.
    @Test public void allBundledReflectionsOpenFromTheirOwnThought() throws Exception {
        String data;
        try (java.io.BufferedReader file = new java.io.BufferedReader(new java.io.InputStreamReader(
                flow.app.getAssets().open("reflections.json"),java.nio.charset.StandardCharsets.UTF_8))) {
            StringBuilder text=new StringBuilder();
            for (String row; (row=file.readLine())!=null;) text.append(row);
            data=text.toString();
        }
        org.json.JSONObject pairs=new org.json.JSONObject(data);
        Set<String> opened=new HashSet<>();
        for(boolean evening:new boolean[]{false,true}){
            if(evening){ flow.close(); flow.start(); }
            open(evening,evening?EVENING:MORNING,12);
            long window=EditionThought.now(java.time.ZoneId.of(flow.client.prefs.getString("zone","UTC")));
            flow.client.prefs.edit().putStringSet("categories",
                    new HashSet<>(java.util.Arrays.asList(Edition.categories))).commit();
            for(java.util.Iterator<String> it=pairs.keys();it.hasNext();){
                String id=it.next();
                if(opened.contains(id)||!ThoughtLibrary.matches(flow.app,id,window))continue;
                org.json.JSONObject entry=pairs.getJSONObject(id);
                String title=entry.getString("thought");
                String[] parts=Reflection.find(flow.app,title)[1].split("\n\n");
                Map<String,Object> source=flow.client.edition(false);
                source.put("thought",title);
                source.put("thoughtId",id);
                EditionThought picked=new EditionThought(new org.json.JSONObject(source),window);
                flow.screen.onActivity(a -> {
                    android.content.SharedPreferences.Editor edit=a.prefs.edit();
                    VisibleThought.clear(edit);
                    edit.apply();
                    assertTrue(id,VisibleThought.claim(a.prefs,window,id,VisibleThought.Source.ISSUED));
                    a.live.current=picked;
                    a.draw(0);
                });
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                flow.tap(title);
                flow.screen.onActivity(a -> {
                    assertNotNull(id,a.reading);
                    for(String part:parts)assertNotNull(id,flow.find(a.reading.panel,part));
                    assertTrue(a.reading.close.performClick());
                    assertNull(a.reading);
                });
                opened.add(id);
            }
        }
        int held=0;
        for(java.util.Iterator<String> it=pairs.keys();it.hasNext();){
            String id=it.next();
            if(OnlineLibrary.hidden("thought",id)){held++;assertFalse(opened.contains(id));}
        }
        assertEquals(7,held);
        assertEquals(pairs.length(),opened.size()+held);
    }

    @Test public void eveningReturnsToExactlyTheSameThoughtAfterReading() throws Exception {
        String line = open(true, EVENING, 47);
        flow.screen.onActivity(a -> {
            a.prefs.edit().putBoolean("motion", true).apply();
            a.draw(0);
        });
        flow.see(STAY);
        boolean preview = "true".equals(InstrumentationRegistry.getArguments().getString("previewReader"));
        if (preview) {
            java.io.File ready = new java.io.File(flow.app.getFilesDir(), "public-home-ready");
            assertTrue(ready.createNewFile());
            android.os.SystemClock.sleep(1900);
            assertTrue(ready.delete());
        }
        flow.tap(line);
        flow.see("Close reflection");
        android.os.SystemClock.sleep(preview ? 4900 : 2050);
        flow.screen.onActivity(a -> {
            assertNotNull(a.reading);
            assertNotNull(flow.find(a.reading.panel,line));
            assertNull(flow.find(a.reading.panel,"Written and checked with AI"));
        });
        flow.tap("Close reflection");
        android.os.SystemClock.sleep(preview ? 2900 : 1300);
        flow.see(STAY);
        flow.screen.onActivity(a -> {
            assertNull(a.reading);
            assertEquals(1f, target(a, line).getScaleX(), .001f);
            assertEquals(1f, target(a, line).getAlpha(), .001f);
        });
    }

    private void checkReading(String id, boolean paired) throws Exception {
        String line = open(false, id, 12);
        String hint = paired ? STAY : OPEN;
        flow.screen.onActivity(a -> {
            assertEquals(paired, Reflection.find(a, line) != null);
            checkLayout(a, line, false);
        });
        for (String label : new String[]{line, hint}) {
            flow.tap(label);
            flow.see("Write about it");
            if (label.equals(line)) capture(paired ? "home15-paired" : "home15-expanded");
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            flow.screen.onActivity(a -> {
                assertNotNull(a.reading);
                ViewGroup panel = a.reading.panel;
                assertEquals(paired ? "Reflection" : "Thought", ViewCompat.getAccessibilityPaneTitle(panel));
                assertEquals(a.content.getWidth(), panel.getWidth());
                assertEquals(a.content.getHeight(), panel.getHeight());
                assertNotNull(flow.find(panel, line));
                for (String action : new String[]{"Share thought", "Save thought", "Report this thought", "Write about it"})
                    target(a, panel, action);
                if (paired) {
                    for (String paragraph : Reflection.find(a, line)[1].split("\n\n"))
                        assertNotNull(flow.find(panel, paragraph));
                } else {
                    noExtraReading(panel, line);
                    assertNull(flow.find(panel, STAY));
                }
                View share = target(a, panel, "Share thought");
                int before = top(share);
                a.reading.scroll.scrollTo(0, a.reading.page.getHeight());
                assertEquals(before, top(share));
                View last = flow.find(panel, paired ? "Report a mistake" : line);
                assertNotNull(last);
                assertTrue("Final text above fixed controls", bottom(last) <= top(share));
                assertTrue(bottom(target(a, panel, "Write about it")) <= bottom(panel));
            });
            flow.tap(paired ? "Close reflection" : "Close thought");
            flow.see(hint);
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            flow.screen.onActivity(a -> {
                assertNull(a.reading);
                target(a, line);
                target(a, "Share thought");
            });
        }
    }

    @Test public void standaloneThoughtAndHintOpenOnlyTheOriginalLine() throws Exception {
        flow.withHeldReflection(PLAIN, () -> {
            try { checkReading(PLAIN, false); }
            catch (Exception e) { throw new AssertionError(e); }
        });
    }

    @Test public void stayAndTheThoughtOpenTheSameReading() throws Exception {
        checkReading(MORNING, true);
    }

    @Test public void writeStaysCenteredWhenDailyCardIsOff() throws Exception {
        open(false, MORNING, 12);
        flow.tap("Settings");
        flow.tap("Daily card");
        flow.tap("Back");
        flow.see("Write");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a -> checkDoors(a, false, false));
        capture("home15-write");
        flow.screen.onActivity(a -> {
            reflow(a);
            checkDoors(a, false, false);
        });
    }

    // Reflow this test view only. Android 14+ can scale different font sizes nonlinearly.
    private static void scaleText(View view, DisplayMetrics scaled) {
        if (view instanceof TextView) {
            TextView text = (TextView)view;
            DisplayMetrics normal = text.getResources().getDisplayMetrics();
            float sp = Build.VERSION.SDK_INT >= 34
                    ? TypedValue.deriveDimension(TypedValue.COMPLEX_UNIT_SP, text.getTextSize(), normal)
                    : text.getTextSize() / TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 1, normal);
            text.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, scaled));
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); i++) scaleText(group.getChildAt(i), scaled);
        }
    }

    private void reflow(MainActivity a) {
        Configuration config = new Configuration(a.getResources().getConfiguration());
        config.fontScale = 1.7f;
        DisplayMetrics scaled = a.createConfigurationContext(config).getResources().getDisplayMetrics();
        scaleText(a.scroll, scaled);
        scaleText(flow.find(a.content, "Talk to someone"), scaled);
        int width = a.dp(320), height = a.dp(568);
        // Support and header margins are set by layout listeners on the first pass.
        for (int i = 0; i < 2; i++) {
            a.content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            a.content.layout(0, 0, width, height);
        }
    }

    private void checkCompact(boolean evening) {
        String line = open(evening, evening ? EVENING : MORNING, 12);
        flow.screen.onActivity(a -> {
            reflow(a);
            View support = flow.find(a.content, "Talk to someone");
            checkLayout(a, line, evening);
            assertTrue(a.scroll.canScrollVertically(1));
            int y = top(support);
            a.scroll.scrollTo(0, a.body.getHeight());
            assertEquals(y, top(support));
            assertTrue(bottom(target(a, "Write")) <= y);
            assertTrue(top(target(a, evening ? "One wise line" : "One good thing")) >= top(a.scroll));
        });
    }

    @Test public void compactLargeTextPreservesReadingOrderAndSupport() { checkCompact(false); }

    @Test public void compactLargeTextKeepsEveningDoorsAligned() { checkCompact(true); }
}
