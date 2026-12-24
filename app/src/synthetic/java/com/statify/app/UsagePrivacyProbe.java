package com.statify.app;

import android.app.Application;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import com.dynatrace.android.agent.Dynatrace;
import com.dynatrace.android.agent.conf.DataCollectionLevel;
import com.dynatrace.android.agent.conf.UserPrivacyOptions;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Manual SDK check on a disposable emulator. Never change device connectivity here.
 * Start offline with -e privacyProbe true. The harness toggles the network on each marker.
 */
public final class UsagePrivacyProbe {
    private static final boolean GOOGLE = BuildConfig.FIREBASE_CONFIGURED;

    private static final class TestApp extends StatifyApp {
        private final UsageSdk sink;
        TestApp(Application app) {
            attachBaseContext(app);
            sink = new UsageSdk(app, true);
        }
        @Override Usage.Sink usageSink() { return sink; }
    }

    private void awaitNetwork(Application app, UsageSdk sink, boolean online, boolean granted, String marker) {
        Bundle status = new Bundle();
        status.putString("stream", marker + "\n");
        InstrumentationRegistry.getInstrumentation().sendStatus(0, status);
        ConnectivityManager connectivity = app.getSystemService(ConnectivityManager.class);
        long deadline = SystemClock.elapsedRealtime() + 25000;
        while (SystemClock.elapsedRealtime() < deadline) {
            Network network = connectivity.getActiveNetwork();
            boolean validated = network != null &&
                    UsageSdk.validated(connectivity.getNetworkCapabilities(network));
            if (validated == online && (sink.begin(Usage.Action.SYNTHETIC_CHECK) != null) == granted)
                return;
            SystemClock.sleep(100);
        }
        fail("Timed out waiting for " + marker);
    }

    private void checkProvider(Application app, boolean collecting) throws Exception {
        if (GOOGLE) {
            // Never log or tag any app instance. Denied analytics storage must return null.
            boolean present = Tasks.await(FirebaseAnalytics.getInstance(app).getAppInstanceId(),
                    5, TimeUnit.SECONDS) != null;
            assertEquals(collecting, present);
            return;
        }
        UserPrivacyOptions state = Dynatrace.getUserPrivacyOptions();
        assertEquals(collecting ? DataCollectionLevel.PERFORMANCE : DataCollectionLevel.OFF,
                state.getDataCollectionLevel());
        assertFalse(state.isCrashReportingOptedIn());
        assertFalse(state.isCrashReplayOptedIn());
        assertFalse(Boolean.TRUE.equals(state.isScreenRecordOptedIn()));
    }

    @Test(timeout = 110000) public void dropAcrossLossAndWithdrawal() throws Exception {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("privacyProbe")));
        Application app = ApplicationProvider.getApplicationContext();
        assertTrue(BuildConfig.DEBUG && android.os.Build.MODEL.contains("sdk_gphone"));
        assertEquals(GOOGLE ? "com.theharithsa.statify" : "com.theharithsa.statify.synthetic", app.getPackageName());
        assertEquals(1, Settings.Global.getInt(app.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0));
        assertNull(app.getSystemService(ConnectivityManager.class).getActiveNetwork());
        assertTrue(FirebaseApp.getApps(app).isEmpty());
        if (GOOGLE) assertNotNull(FirebaseApp.initializeApp(app));
        TestApp fixture = new TestApp(app);
        OfflineClient client = new OfflineClient(fixture);
        try {
            client.restoreUsage();
            assertTrue(client.usage.enabled());
            assertNull(fixture.sink.begin(Usage.Action.SYNTHETIC_CHECK));
            awaitNetwork(app, fixture.sink, true, true, "CONNECT_FOR_CHECK");
            checkProvider(app, true);
            Usage.Completion pending = fixture.sink.begin(Usage.Action.SYNTHETIC_CHECK);
            assertNotNull(pending);
            awaitNetwork(app, fixture.sink, false, false, "DISCONNECT_FOR_CHECK");
            checkProvider(app, false);
            client.setUsage(false);
            awaitNetwork(app, fixture.sink, true, false, "RECONNECT_WHILE_OFF");
            checkProvider(app, false);
            client.setUsage(true);
            checkProvider(app, true);
            pending.finish(Usage.Result.OK); // The old grant must not produce an event.
            client.setUsage(false);
            checkProvider(app, false);
            for (String reader : new String[]{"fixture-a", "fixture-b", "fixture-a"}) {
                OfflineClient account = new OfflineClient(fixture);
                account.restoreUsage();
                assertFalse(account.usage.enabled());
                account.reader = reader;
                Tasks.await(account.signIn(null), 2, TimeUnit.SECONDS);
                assertTrue(account.active());
                assertFalse(account.usage.enabled());
                account.usage.event(Usage.Action.SYNTHETIC_CHECK);
                assertNull(fixture.sink.begin(Usage.Action.SYNTHETIC_CHECK));
                Tasks.await(account.endSession(LiveClient.EMPTY), 2, TimeUnit.SECONDS);
                assertFalse(account.active());
                assertFalse(account.usage.enabled());
                checkProvider(app, false);
            }
        } finally {
            client.setUsage(false);
        }
    }
}
