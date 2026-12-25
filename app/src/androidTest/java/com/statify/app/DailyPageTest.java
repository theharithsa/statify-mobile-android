package com.statify.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.intent.IntentStubberRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Uses the offline runner. No publisher, account, analytics or report service is contacted. */
public final class DailyPageTest {
    private final AppFlows flow = new AppFlows();

    @Before public void start() {
        flow.start();
        flow.client.fixtureDate = DailyCard.FIRST;
        flow.client.prefs.edit().putBoolean("motion",false).commit();
    }

    @After public void close() { flow.close(); }

    @Test public void illustrationAndCaptionFollowTheActualStory() {
        DailyCard readings = DailyCard.library(flow.app);
        String[] keys = {"roman","tree","web","tree","stars","tree","web"};
        for (int i=0; i<keys.length; i++)
            assertEquals(keys[i], WisdomArt.storyKey(readings.morning(DailyCard.FIRST.plusDays(i))));
        flow.client.fixtureDate = DailyCard.FIRST.plusDays(4);
        flow.begin();
        flow.tap("One good thing");
        flow.see("Read at ESA");
        flow.screen.onActivity(a -> {
            assertNotNull(a.reading);
            assertNull(flow.find(a.reading.panel,
                    "There are 300 stars in this drawing. Each one stands for a million."));
            assertNull(flow.find(a.reading.panel,GoodThing.DISCLAIMER));
        });
    }

    @Test public void morningPageKeepsActionsAndSourceInsideTheReader() {
        flow.begin();
        GoodThing story = DailyCard.library(flow.app).morning(DailyCard.FIRST);
        flow.tap("One good thing");
        flow.see(story.title);
        flow.see("There are 300 stars in this drawing. Each one stands for a million.");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a -> {
            ReadingLayer r = a.reading;
            assertTrue(r.panel.getClipToOutline());
            assertFalse(flow.find(a.content,"Talk to someone").isFocusable());
            assertEquals(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS, a.scroll.getDescendantFocusability());
            assertEquals(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS, a.navigation.getDescendantFocusability());
            assertEquals(a.content.getHeight(), r.panel.getHeight());
            assertEquals(1f, r.panel.getAlpha(), 0f);
            assertNotNull(flow.find(r.panel,story.text));
            for (String text : new String[]{"Read at NASA","Save good thing","Share good thing","Report a mistake"}) {
                View action = flow.find(r.panel,text);
                assertNotNull(text,action);
                assertTrue(text,action.isClickable());
                assertTrue(text,action.getHeight()>=a.dp(48) && action.getWidth()>=a.dp(48));
            }
        });
        flow.tap("Save good thing");
        flow.see("Remove saved good thing");
        assertTrue(flow.client.historyActions.isEmpty());
        List<String> sources = new ArrayList<>();
        IntentStubberRegistry.load(intent -> {
            if (!Intent.ACTION_VIEW.equals(intent.getAction()))return null;
            sources.add(intent.getDataString());
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        });
        try {
            flow.tap("Read at NASA");
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals(Collections.singletonList(story.url),sources);
        } finally { IntentStubberRegistry.reset(); }
        flow.tap("Remove saved good thing");
        flow.screen.onActivity(a -> {
            assertFalse(a.live.goods.saved(story));
            a.getOnBackPressedDispatcher().onBackPressed();
            assertNull(a.reading);
            assertNull(flow.find(a.content,story.title));
            assertTrue(flow.find(a.content,"Talk to someone").isFocusable());
            assertNotEquals(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS,a.scroll.getDescendantFocusability());
        });
    }

    @Test public void wisdomImageOnlyContainsThePublishedQuoteAndCredit() {
        flow.client.companion = true;
        flow.begin();
        DailyCard.Wisdom book = DailyCard.library(flow.app).evening(DailyCard.FIRST);
        List<Intent> exports = new ArrayList<>();
        IntentStubberRegistry.load(intent -> {
            if (intent.getComponent()==null ||
                    !ThoughtShare.class.getName().equals(intent.getComponent().getClassName()))return null;
            exports.add(intent);
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        });
        try {
            flow.tap("One wise line");
            flow.see(book.line);
            flow.see("See source");
            assertTrue(exports.isEmpty());
            flow.tap("Save or share wisdom image");
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals(1,exports.size());
            Intent image = exports.get(0);
            assertEquals(book.line+"\n\n"+book.origin()+" · "+book.reference+"\n"+book.translator,
                    image.getStringExtra("thought"));
            assertEquals(3,image.getIntExtra("slot",-1));
            assertEquals(3,image.getExtras().size());
            assertTrue(flow.client.historyActions.isEmpty());
        } finally { IntentStubberRegistry.reset(); }
    }

    @Test public void morningCanReverseIntoItsDoor() {
        flow.begin();
        // Enable only the reader's motion, leaving the idle home artwork still.
        flow.client.prefs.edit().putBoolean("motion",true).commit();
        flow.tap("One good thing");
        flow.see("Read at NASA");
        SystemClock.sleep(120);
        flow.screen.onActivity(a -> a.getOnBackPressedDispatcher().onBackPressed());
        SystemClock.sleep(1000);
        flow.screen.onActivity(a -> {
            assertNull(a.reading);
            assertNotNull(flow.find(a.content,"One good thing"));
        });
    }
}
