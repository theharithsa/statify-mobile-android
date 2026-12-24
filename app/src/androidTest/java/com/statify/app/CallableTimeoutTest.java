package com.statify.app;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.functions.HttpsCallableReference;
import org.junit.Test;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

/** Exercise the installed SDK without signing in or invoking a function. */
public class CallableTimeoutTest {
    @Test public void timeoutPreservesEveryUrlReference() {
        Context context = ApplicationProvider.getApplicationContext();
        FirebaseOptions options = new FirebaseOptions.Builder()
                .setApplicationId("statify-callable-test")
                .setProjectId("demo-statify")
                .setApiKey("local-fixture-only")
                .build();
        FirebaseApp fixture = FirebaseApp.initializeApp(context, options, "offline-callables");
        try {
            FirebaseFunctions functions = FirebaseFunctions.getInstance(fixture);
            HttpsCallableReference control = functions.getHttpsCallableFromUrl(StatifyEndpoint.GET_PROFILE.url);
            long original = control.getTimeout();
            for (StatifyEndpoint endpoint : StatifyEndpoint.values()) {
                HttpsCallableReference target = functions.getHttpsCallableFromUrl(endpoint.url);
                HttpsCallableReference configured = LiveClient.configureTimeout(endpoint, target);
                assertSame(endpoint.name(), target, configured);
                assertEquals(endpoint.name(), TimeUnit.SECONDS.toMillis(endpoint == StatifyEndpoint.PAUSE_PRESENCE ? 10 : 120), configured.getTimeout());
                assertEquals("Other requests must keep their own timeout", original, control.getTimeout());
            }
        } finally {
            fixture.delete();
        }
    }
}
