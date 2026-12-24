package com.statify.app;

import android.app.Application;
import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import com.dynatrace.android.agent.Dynatrace;
import com.google.firebase.FirebaseApp;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import static org.junit.Assert.*;

/** Manual, isolated SDK transport check. No UI actions, credentials or user data. */
public final class SyntheticUsage {
    @Test public void oneSyntheticOperation() {
        assertTrue(BuildConfig.DEBUG);
        assertTrue(android.os.Build.FINGERPRINT.contains("generic") ||
                android.os.Build.MODEL.contains("sdk_gphone"));
        Application app = ApplicationProvider.getApplicationContext();
        boolean google = BuildConfig.FIREBASE_CONFIGURED;
        assertEquals(google ? "com.theharithsa.statify" : "com.theharithsa.statify.synthetic", app.getPackageName());
        assertTrue(FirebaseApp.getApps(app).isEmpty());
        if (google) assertNotNull(FirebaseApp.initializeApp(app));
        UsageSdk sdk = new UsageSdk(app, true);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> sdk.consent(true));
        // Exercise the mobile action with a foreground window. The app itself
        // uses the in-memory runner and a blank, signed-out profile.
        try (ActivityScenario<MainActivity> screen = google ? null : ActivityScenario.launch(MainActivity.class)) {
            SystemClock.sleep(5000);
            if (screen != null) screen.onActivity(activity -> Dynatrace.startView("synthetic_check"));
            SystemClock.sleep(500);
            AtomicReference<Usage.Completion> span = new AtomicReference<>();
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                    span.set(sdk.begin(Usage.Action.SYNTHETIC_CHECK)));
            assertNotNull(span.get());
            SystemClock.sleep(250);
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> span.get().finish(Usage.Result.OK));
            // Receipt has to be verified separately in the environment.
            if (!google) Dynatrace.flushEvents();
            SystemClock.sleep(35000);
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> sdk.consent(false));
        }
        if (!google) assertTrue(FirebaseApp.getApps(app).isEmpty());
    }
}
