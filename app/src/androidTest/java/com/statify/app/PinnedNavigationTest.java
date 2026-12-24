package com.statify.app;

import android.os.SystemClock;
import android.view.View;
import com.google.android.gms.tasks.TaskCompletionSource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Runs with OfflineRunner. Use the same signed-in flow as the release journeys. */
public class PinnedNavigationTest {
    private final AppFlows flow = new AppFlows();

    @Before public void start() { flow.start(); }
    @After public void close() { flow.close(); }

    private void waitUntil(Predicate<MainActivity> positioned) {
        AtomicBoolean ready = new AtomicBoolean();
        long deadline = SystemClock.elapsedRealtime() + 4000;
        do {
            flow.screen.onActivity(a -> ready.set(a.navigation != null && a.navigation.isLaidOut()
                    && !a.content.isLayoutRequested() && positioned.test(a)));
            if (ready.get()) return;
            SystemClock.sleep(30);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Page did not settle at the expected offset");
    }

    private void laidOut(int offsetDp) {
        waitUntil(a -> a.scroll.getScrollY() == a.dp(offsetDp));
    }

    private void assertBar(MainActivity a, int height, String action) {
        assertSame(a.content, a.navigation.getParent());
        assertEquals(0, a.navigation.getTop());
        assertEquals(height, a.navigation.getClipBounds().height());
        View control = flow.find(a.navigation, action);
        assertNotNull(action, control);
        assertTrue(control.isClickable());
        assertTrue(control.getHeight() >= a.dp(48));
        assertTrue(control.getWidth() >= a.dp(48));
    }

    @Test public void homeShrinksReversiblyAndKeepsNavigationAboveHistory() throws Exception {
        long previous = LiveEdition.now(ZoneId.of("Asia/Kolkata")) - 1;
        String day = LocalDate.ofEpochDay(Math.floorDiv(previous, 4)).toString();
        int slot = Math.floorMod(previous, 4);
        JSONObject old = new JSONObject(flow.client.edition(false))
                .put("localDate", day).put("slot", slot).put("editionId", day + "-" + slot);
        flow.client.prefs.edit().putString(LiveEdition.CACHE + previous, old.toString()).commit();
        flow.begin();
        flow.see("History");
        flow.see("Helpful");
        laidOut(0);
        flow.screen.onActivity(a -> {
            int expanded = a.dp(48) + a.dp(20);
            assertBar(a, expanded, "Profile");
            a.scroll.scrollTo(0, a.dp(10));
            assertBar(a, expanded - a.dp(10), "Settings");
            a.scroll.scrollTo(0, a.dp(100));
            assertBar(a, a.dp(48), "Profile");
            assertEquals(a.dp(48), a.scroll.getTop());
            a.scroll.scrollTo(0, 0);
            assertBar(a, expanded, "Settings");
            a.scroll.scrollTo(0, a.dp(100));
        });
        flow.tap("Settings");
        flow.tap("Back");
        laidOut(100);
        flow.screen.onActivity(a -> assertBar(a, a.dp(48), "Settings"));
        flow.tap("Earlier editions  ");
        waitUntil(a -> {
            View panel = a.body.getChildAt(a.body.getChildCount() - 1);
            return a.scroll.getScrollY() == panel.getTop() + a.body.getTop();
        });
        flow.tap("Back to today");
        laidOut(0);
        flow.screen.onActivity(a -> assertBar(a, a.dp(48) + a.dp(20), "Profile"));
    }

    @Test public void readerRetainsCompactBackButtonAndPositionAfterRecreation() {
        flow.client.prefs.edit().putBoolean("motion",false).putBoolean("dark",true).commit();
        flow.begin();
        flow.see("Helpful");
        Map<String,Object> article = new HashMap<>();
        article.put("url", flow.client.edition(false).get("url"));
        // A long offline fixture exercises scrolling even with small system type.
        String trail = String.join(" ", Collections.nCopies(8,
                "The path passes through the garden and follows the river."));
        article.put("paragraphs", Arrays.asList(OfflineClient.FIRST_PARAGRAPH,
                "At the entrance. " + trail, "At the halfway point. " + trail, "At the far gate. " + trail));
        flow.client.pendingArticle = new TaskCompletionSource<>();
        flow.client.pendingArticle.setResult(Collections.singletonMap("article", article));
        flow.tap("A new walking trail winds beneath Cubbon Park’s rain trees");
        flow.see(OfflineClient.FIRST_PARAGRAPH);
        laidOut(0);
        flow.screen.onActivity(a -> {
            assertTrue(a.dark);
            assertFalse(a.motion());
            a.scroll.scrollTo(0, a.dp(90));
            assertBar(a, a.dp(48), "Back");
        });
        flow.screen.recreate();
        flow.see(OfflineClient.FIRST_PARAGRAPH);
        laidOut(90);
        flow.screen.onActivity(a -> assertBar(a, a.dp(48), "Back"));
        flow.tap("Back");
        flow.see("Helpful");
        laidOut(0);
        flow.screen.onActivity(a -> assertBar(a, a.dp(48)+a.dp(20), "Settings"));
    }
}
