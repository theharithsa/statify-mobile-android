package com.statify.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import java.util.concurrent.FutureTask;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Offline public fixtures. Only the preview is opened. No image is saved or sent. */
public final class ThoughtTouchTest {
    private static final String SHARE = "Share thought";
    private enum Place { HOME, READING, EDITOR }
    private final AppFlows flow = new AppFlows();
    private final Instrumentation input = InstrumentationRegistry.getInstrumentation();
    private String thought;

    @Before public void start() { flow.start(); }

    @After public void close() {
        input.runOnMainSync(() -> {
            for (Activity a : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
                if (a instanceof ThoughtShare) a.finish();
            }
        });
        flow.close();
    }

    @Test public void unpairedThoughtOpensAndSharesFromBothSurfaces() throws Exception {
        flow.withHeldReflection("life-001", () -> {
            try { exercise(false); }
            catch (Exception e) { throw new AssertionError(e); }
        });
    }

    @Test public void pairedThoughtOpensAndSharesFromBothSurfaces() throws Exception {
        exercise(true);
    }

    private void exercise(boolean paired) throws Exception {
        flow.client.fixtureDate = DailyCard.FIRST;
        flow.client.companion = paired;
        flow.client.prefs.edit().putBoolean("motion", !paired).apply();
        flow.begin();
        thought = ThoughtLibrary.text(flow.app, paired ? "life-004" : "life-001");
        assertNotNull(thought);
        assertEquals(paired, Reflection.find(flow.app, thought) != null);
        String title = paired ? "Reflection" : "Thought";
        String hint = paired ? "Stay with this thought" : "Open thought";
        String close = paired ? "Close reflection" : "Close thought";

        preview(Place.HOME);
        for (String label : new String[]{thought, hint}) {
            tap(Place.HOME, label);
            visible(Place.READING, SHARE);
            flow.screen.onActivity(a -> {
                assertEquals(title, ViewCompat.getAccessibilityPaneTitle(a.reading.panel));
                assertNotNull(flow.find(a.reading.panel, thought));
                assertNull(a.live.writing);
            });
            if (label.equals(thought)) preview(Place.READING);
            tap(Place.READING, close);
            visible(Place.HOME, SHARE);
        }
        assertTrue(flow.client.historyActions.isEmpty());
    }

    private void preview(Place from) throws Exception {
        tap(from, SHARE);
        // Only Close is ever tapped inside the real editor.
        tap(Place.EDITOR, "Close");
        visible(from, SHARE);
    }

    private void tap(Place place, String label) throws Exception {
        Rect box = visible(place, label);
        long down = SystemClock.uptimeMillis();
        pointer(box, down, MotionEvent.ACTION_DOWN);
        SystemClock.sleep(45);
        pointer(box, down, MotionEvent.ACTION_UP);
    }

    private void pointer(Rect box, long down, int action) {
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                box.exactCenterX(), box.exactCenterY(), 0);
        event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try { input.sendPointerSync(event); } finally { event.recycle(); }
    }

    // Bounds must settle after the splash, scroll, layer transition or activity switch.
    // Do not fall through to the identically named Home control behind the reader.
    private Rect visible(Place place, String label) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 8500;
        Rect last = null;
        int stable = 0;
        while (SystemClock.uptimeMillis() < deadline) {
            FutureTask<Rect> check = new FutureTask<>(() -> bounds(place, label));
            input.runOnMainSync(check);
            Rect now = check.get();
            if (now != null && now.equals(last)) {
                if (++stable >= 3) return now;
            } else stable = 0;
            last = now;
            SystemClock.sleep(45);
        }
        throw new AssertionError("No settled, visible 48dp target on " + place + " for " + label);
    }

    private Rect bounds(Place place, String label) {
        for (Activity activity : ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)) {
            if (!activity.hasWindowFocus() || activity.isFinishing()) continue;
            View root;
            if (place == Place.EDITOR) {
                if (!(activity instanceof ThoughtShare)) continue;
                root = activity.getWindow().getDecorView();
                assertEquals(thought, activity.getIntent().getStringExtra("thought"));
                assertFalse(activity.getIntent().hasExtra("source"));
                View preview = flow.find(root, thought);
                if (!(preview instanceof ImageView) || ((ImageView)preview).getDrawable() == null
                        || !preview.isShown()) continue;
            } else {
                if (!(activity instanceof MainActivity)) continue;
                MainActivity a = (MainActivity)activity;
                if (!MainActivity.HOME.equals(a.page) || (a.reading != null) != (place == Place.READING)) continue;
                ViewGroup frame = a.findViewById(android.R.id.content);
                for (int i = 0; i < frame.getChildCount(); i++)
                    if (frame.getChildAt(i) instanceof Splash) return null;
                root = place == Place.HOME ? a.content : a.reading.panel;
            }
            View target = flow.find(root, label);
            if (target == null) continue;
            while (target != root && !target.isClickable() && target.getParent() instanceof View)
                target = (View)target.getParent();
            if (target == root || !target.isClickable() || !target.isEnabled() || !target.isShown()) continue;
            for (View v = target; v != null; v = v.getParent() instanceof View ? (View)v.getParent() : null)
                if (v.getAlpha() < .99f) return null;
            int min = Math.round(48 * activity.getResources().getDisplayMetrics().density);
            Rect box = new Rect();
            if (!target.getGlobalVisibleRect(box) || box.width() < min || box.height() < min) {
                target.requestRectangleOnScreen(new Rect(0, 0, target.getWidth(), target.getHeight()), true);
                return null;
            }
            if (place == Place.HOME && SHARE.equals(label)) {
                View text = flow.find(target, "Share");
                assertTrue("Share needs a visible label", text instanceof TextView && text.isShown()
                        && text.getAlpha() >= .99f && text.getGlobalVisibleRect(new Rect()));
            }
            int[] offset = new int[2];
            root.getRootView().getLocationOnScreen(offset);
            box.offset(offset[0], offset[1]);
            return box;
        }
        return null;
    }
}
