package com.statify.app;

import android.content.res.Configuration;
import android.os.Build;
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
    private static final String STAY = "Stay with this thought";
    private static final String MORNING = "emotions-002", EVENING = "life-004";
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
        flow.tap("See my edition");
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

    private View target(MainActivity a, String label) {
        View v = flow.find(a.content, label);
        assertNotNull(label, v);
        while (!v.isClickable() && v.getParent() instanceof View) v = (View)v.getParent();
        assertTrue(label, v.isClickable() && v.isEnabled() && v.isFocusable());
        assertTrue(label, v.getWidth() >= a.dp(48) && v.getHeight() >= a.dp(48));
        return v;
    }

    private static int top(View v) {
        int[] xy = new int[2];
        v.getLocationInWindow(xy);
        return xy[1];
    }

    private static int bottom(View v) { return top(v) + v.getHeight(); }

    private static View child(ViewGroup group, Class<?> type) {
        for (int i = 0; i < group.getChildCount(); i++)
            if (type.isInstance(group.getChildAt(i))) return group.getChildAt(i);
        throw new AssertionError("Missing " + type.getSimpleName());
    }

    private void checkLayout(MainActivity a, String line, boolean evening) {
        View quote = flow.find(a.content, line);
        assertTrue(ViewCompat.isAccessibilityHeading(quote));
        assertSame(quote, target(a, line));
        View hint = target(a, STAY);
        View left = target(a, evening ? "One wise line" : "One good thing");
        View right = target(a, "Write");
        assertSame(right, target(a, "Keep it, or let it go"));
        if (!evening) assertSame(left, target(a, "Today’s story"));
        assertSame(left.getParent(), right.getParent());
        ViewGroup pair = (ViewGroup)left.getParent();
        assertTrue(Math.abs(left.getWidth() - right.getWidth()) <= 1);
        assertTrue(left.getWidth() + right.getWidth() >= pair.getWidth() - a.dp(2));
        assertEquals(left.getHeight(), right.getHeight());
        assertTrue(left.getRight() <= right.getLeft());
        assertEquals(top(left), top(right));
        View days = flow.find(a.content, " Today’s line is gold.");
        assertNotNull(days);
        View arc = child((ViewGroup)a.todayArt.getParent(), Horizon.class);
        assertTrue(bottom(a.todayArt) <= top(days));
        assertTrue(bottom(days) <= top(quote));
        assertTrue(bottom(quote) <= top(hint));
        assertTrue(bottom(hint) <= top(arc));
        assertTrue(bottom(arc) <= top(left));
        View support = target(a, "Talk to someone");
        assertTrue(bottom(a.scroll) <= top(support));
        assertNotNull(flow.find(a.content, evening ? "Next edition at 6 am" : "Next edition at 6 pm"));
        for (String removed : new String[]{"I’m here", "I'm here", "Helpful", "Less like this",
                "Save thought", "Share thought", "Report this thought", "Report a mistake",
                "Save good thing", "Share good thing", "Tap the thought"})
            assertNull(removed, flow.find(a.content, removed));
    }

    @Test public void reviewMorningStoryAndEvening() throws Exception {
        boolean capture = "true".equals(InstrumentationRegistry.getArguments().getString("captureHome14"));
        String morning = open(false, MORNING, 12);
        flow.screen.onActivity(a -> checkLayout(a, morning, false));
        if (capture) flow.shot("home14-morning");
        flow.tap("One good thing");
        GoodThing story = DailyCard.library(flow.app).morning(DailyCard.FIRST);
        flow.see(story.title);
        flow.see("Read at NASA");
        flow.screen.onActivity(a -> {
            assertNotNull(a.reading);
            assertNotNull(flow.find(a.reading.panel, story.text));
            assertNull(a.live.writing);
        });
        if (capture) flow.shot("home14-story");

        flow.close();
        flow.start();
        String evening = open(true, EVENING, 47);
        flow.screen.onActivity(a -> {
            checkLayout(a, evening, true);
            assertNull(a.reading);
            assertNull(a.live.writing);
        });
        if (capture) flow.shot("home14-evening");
    }

    @Test public void aThoughtWithoutAReflectionIsPlainText() {
        String line = open(false, "life-001", 1);
        flow.screen.onActivity(a -> {
            assertNull(Reflection.find(a, line));
            assertNull(flow.find(a.content, STAY));
            assertFalse(flow.find(a.content, line).isClickable());
            assertNull(a.reading);
        });
    }

    @Test public void stayAndTheThoughtOpenTheSameReading() {
        String line = open(false, MORNING, 12);
        for (String label : new String[]{STAY, line}) {
            flow.tap(label);
            flow.see("Write about it");
            flow.screen.onActivity(a -> {
                assertEquals("Reflection", ViewCompat.getAccessibilityPaneTitle(a.reading.panel));
                assertNotNull(flow.find(a.reading.panel, "Share thought"));
                assertNotNull(flow.find(a.reading.panel, "Report this thought"));
            });
            flow.tap("Close reflection");
            flow.see(STAY);
        }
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

    @Test public void compactLargeTextPreservesReadingOrderAndSupport() {
        String line = open(false, MORNING, 12);
        flow.screen.onActivity(a -> {
            Configuration config = new Configuration(a.getResources().getConfiguration());
            config.fontScale = 1.7f;
            DisplayMetrics scaled = a.createConfigurationContext(config).getResources().getDisplayMetrics();
            scaleText(a.scroll, scaled);
            View support = flow.find(a.content, "Talk to someone");
            scaleText(support, scaled);
            int width = a.dp(320), height = a.dp(568);
            // Support and header margins are set by layout listeners on the first pass.
            for (int i = 0; i < 2; i++) {
                a.content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                a.content.layout(0, 0, width, height);
            }
            checkLayout(a, line, false);
            assertTrue(a.scroll.canScrollVertically(1));
            int y = top(support);
            a.scroll.scrollTo(0, a.body.getHeight());
            assertEquals(y, top(support));
            assertTrue(bottom(target(a, "Write")) <= y);
            assertTrue(top(target(a, "One good thing")) >= top(a.scroll));
        });
    }
}
