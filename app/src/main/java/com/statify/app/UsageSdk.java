package com.statify.app;

import android.app.Application;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import com.dynatrace.agent.api.UserActionConfiguration;
import com.dynatrace.android.agent.Dynatrace;
import com.dynatrace.android.agent.conf.DataCollectionLevel;
import com.dynatrace.android.agent.conf.DynatraceConfigurationBuilder;
import com.dynatrace.android.agent.conf.UserPrivacyOptions;
import java.io.IOException;
import okhttp3.OkHttpClient;
import org.json.JSONException;
import org.json.JSONObject;

/** A process-wide transport so revocation after rotation also closes the original sender. */
final class UsageSdk implements Usage.Sink {
    private static UsageSdk instance;
    private final Application app;
    private boolean started;
    private volatile boolean recording;
    private OkHttpClient sender;

    static synchronized UsageSdk shared(Application app) {
        if (instance == null) instance = new UsageSdk(app);
        return instance;
    }

    private UsageSdk(Application app) { this.app = app; }

    private boolean online() {
        try {
            ConnectivityManager cm = app.getSystemService(ConnectivityManager.class);
            NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        } catch (RuntimeException unavailable) { return false; }
    }

    private static void privacy(DataCollectionLevel level) {
        Dynatrace.applyUserPrivacyOptions(UserPrivacyOptions.builder()
                .withDataCollectionLevel(level).withCrashReportingOptedIn(false)
                .withScreenRecordOptedIn(false).withCrashReplayOptedIn(false).build());
    }

    @Override public synchronized boolean start() {
        if (BuildConfig.DEBUG || !BuildConfig.USAGE_CONFIGURED || !online()) return false;
        if (recording) return true;
        try {
            if (!started) {
                // Dedicated to OneAgent. Never intercept Firebase or reader requests.
                sender = new OkHttpClient.Builder().retryOnConnectionFailure(false)
                        .addInterceptor(chain -> {
                            if (!recording || !online()) throw new IOException("Usage transmission disabled");
                            return chain.proceed(chain.request());
                        }).build();
                recording = true;
                Dynatrace.startup(app, new DynatraceConfigurationBuilder(BuildConfig.MOBILE_APP_ID,
                        BuildConfig.MOBILE_BEACON).withUserOptIn(true).withStartupWithGrailEnabled(true)
                        .withOkHttpClient(sender).withActivityMonitoring(false).withHybridMonitoring(false)
                        .withAnrReporting(false).withCrashReporting(false).withNativeCrashReporting(false)
                        .buildConfiguration());
                started = true;
                Dynatrace.setAutomaticUserActionDetection(false);
            }
            recording = true;
            privacy(DataCollectionLevel.PERFORMANCE);
            return true;
        } catch (RuntimeException unavailable) {
            stop();
            return false;
        }
    }

    @Override public synchronized void count(int days) {
        if (!recording || days < 1 || days > 7) return;
        try {
            Dynatrace.sendBizEvent("com.statify.mobile.days_opened", new JSONObject().put("days_opened", days));
        } catch (JSONException | RuntimeException unavailable) { /* Do not persist or retry. */ }
    }

    @Override public synchronized void record(Usage.Action action) {
        if (!recording) return;
        try {
            Dynatrace.createUserAction(new UserActionConfiguration(action.name)
                    .withCompleteAutomatically(false)).complete();
        } catch (RuntimeException unavailable) { /* Never interrupt a pause. */ }
        try {
            Dynatrace.sendBizEvent("com.statify.mobile.action",new JSONObject()
                    .put("action",action.name).put("platform","android").put("build",BuildConfig.VERSION_CODE));
        } catch (JSONException | RuntimeException unavailable) { /* No persistence or retry. */ }
    }

    @Override public synchronized void stop() {
        recording = false;
        if (sender != null) {
            try { sender.dispatcher().cancelAll(); } catch (RuntimeException ignored) {}
        }
        // Do not flush or call shutdown. Already accepted batches may still be delivered.
        if (started) {
            try { privacy(DataCollectionLevel.OFF); } catch (RuntimeException ignored) {}
        }
    }
}
