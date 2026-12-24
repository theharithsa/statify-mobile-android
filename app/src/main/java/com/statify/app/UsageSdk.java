package com.statify.app;

import android.app.Application;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import com.dynatrace.agent.api.UserAction;
import com.dynatrace.agent.api.UserActionConfiguration;
import com.dynatrace.android.agent.DTXAction;
import com.dynatrace.android.agent.Dynatrace;
import com.dynatrace.android.agent.conf.DataCollectionLevel;
import com.dynatrace.android.agent.conf.DynatraceConfigurationBuilder;
import com.dynatrace.android.agent.conf.UserPrivacyOptions;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.analytics.FirebaseAnalytics.ConsentStatus;
import com.google.firebase.analytics.FirebaseAnalytics.ConsentType;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Locale;
import okhttp3.OkHttpClient;
import org.json.JSONException;
import org.json.JSONObject;

/** SDK boundary. Honor the device's local choice before any SDK call. */
final class UsageSdk implements Usage.Sink {
    private final Application app;
    private FirebaseAnalytics analytics;
    private final ConnectivityManager connectivity;
    private final boolean synthetic;
    private boolean allowed, watching, firebaseReady, mobileInitialized;
    private volatile Network active;
    private long epoch;
    private OkHttpClient sender;

    private final ConnectivityManager.NetworkCallback changes = new ConnectivityManager.NetworkCallback() {
        @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
            reconcile();
        }
        @Override public void onLost(Network network) {
            synchronized (UsageSdk.this) {
                if (network.equals(active)) pause();
            }
        }
    };

    UsageSdk(Application app) { this(app, false); }

    UsageSdk(Application app, boolean synthetic) {
        this.app = app;
        this.synthetic = BuildConfig.DEBUG && synthetic;
        connectivity = app.getSystemService(ConnectivityManager.class);
    }

    static boolean validated(NetworkCapabilities caps) {
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                && (android.os.Build.VERSION.SDK_INT < 28 ||
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED));
    }

    private Network online() {
        try {
            Network candidate = connectivity.getActiveNetwork();
            return candidate != null && validated(connectivity.getNetworkCapabilities(candidate))
                    ? candidate : null;
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    // Transport dedicated to mobile monitoring. Never intercept app or Firebase requests.
    private OkHttpClient createSender() {
        return new OkHttpClient.Builder().addInterceptor(chain -> {
            Network network = active;
            if (network == null || !network.equals(online()) || network != active)
                throw new IOException("Usage transmission disabled");
            return chain.proceed(chain.request());
        }).retryOnConnectionFailure(false).build();
    }

    private static void privacy(DataCollectionLevel level) {
        Dynatrace.applyUserPrivacyOptions(UserPrivacyOptions.builder()
                .withDataCollectionLevel(level)
                .withCrashReportingOptedIn(false)
                .withScreenRecordOptedIn(false)
                .withCrashReplayOptedIn(false).build());
    }

    private static EnumMap<ConsentType, ConsentStatus> permissions(boolean allow) {
        EnumMap<ConsentType, ConsentStatus> consent = new EnumMap<>(ConsentType.class);
        for (ConsentType type : ConsentType.values()) consent.put(type, ConsentStatus.DENIED);
        if (allow) consent.put(ConsentType.ANALYTICS_STORAGE, ConsentStatus.GRANTED);
        return consent;
    }

    @Override public synchronized void firebaseReady() {
        if ((BuildConfig.DEBUG && !synthetic) || !BuildConfig.FIREBASE_CONFIGURED) return;
        firebaseReady = true;
        // Firebase retains its last collection override across restarts. Revoke
        // that override on offline launches too, before accepting any usage.
        analytics = FirebaseAnalytics.getInstance(app);
        if (allowed && active != null && active.equals(online())) {
            analytics.setConsent(permissions(true));
            analytics.setAnalyticsCollectionEnabled(true);
        } else disableAnalytics();
    }

    // A provider failure must not crash a network callback or skip the
    // independent revocation steps for the other provider.
    static void bestEffort(Runnable operation) {
        try { operation.run(); } catch (RuntimeException unavailable) {}
    }

    private void disableAnalytics() {
        FirebaseAnalytics previous = analytics;
        analytics = null;
        if (previous == null) return;
        bestEffort(() -> previous.setAnalyticsCollectionEnabled(false));
        bestEffort(() -> previous.setConsent(permissions(false)));
        bestEffort(previous::resetAnalyticsData);
    }

    @Override public synchronized void endSession() {
        epoch++;
        if (analytics != null) bestEffort(analytics::resetAnalyticsData);
        if (mobileInitialized && active != null) {
            try {
                privacy(DataCollectionLevel.OFF);
                if (allowed && active.equals(online())) privacy(DataCollectionLevel.PERFORMANCE);
                else pause();
            } catch (RuntimeException unavailable) { pause(); }
        }
    }

    @Override public synchronized void consent(boolean allow) {
        if ((BuildConfig.DEBUG || !BuildConfig.FIREBASE_CONFIGURED) && !synthetic) return;
        allowed = allow;
        if (!allow) {
            pause();
            if (watching) {
                watching = false;
                bestEffort(() -> connectivity.unregisterNetworkCallback(changes));
            }
            return;
        }
        if (!watching) {
            connectivity.registerDefaultNetworkCallback(changes, new Handler(app.getMainLooper()));
            watching = true;
        }
        reconcile();
    }

    private void pause() {
        active = null;
        epoch++;
        if (sender != null) bestEffort(() -> sender.dispatcher().cancelAll());
        disableAnalytics();
        // Shutdown flushes queued events and is deprecated. Change the
        // running agent's privacy setting with its supported API instead.
        if (mobileInitialized) bestEffort(() -> privacy(DataCollectionLevel.OFF));
    }

    private synchronized void reconcile() {
        if (!allowed) return;
        Network network = online();
        if (active != null && active.equals(network)) return;
        try {
            if (active != null) pause();
            if (network == null) return;
            active = network;
            if (synthetic && BuildConfig.FIREBASE_CONFIGURED) {
                firebaseReady();
                return;
            }
            if (!mobileInitialized) {
                sender = createSender();
                Dynatrace.startup(app, new DynatraceConfigurationBuilder(BuildConfig.MOBILE_APP_ID,
                        BuildConfig.MOBILE_BEACON).withUserOptIn(true).withStartupWithGrailEnabled(true)
                        .withOkHttpClient(sender).withActivityMonitoring(false).withAnrReporting(false)
                        .withCrashReporting(false).withNativeCrashReporting(false).buildConfiguration());
                mobileInitialized = true;
                Dynatrace.setAutomaticUserActionDetection(false);
            }
            privacy(DataCollectionLevel.PERFORMANCE);
            if (firebaseReady) firebaseReady();
        } catch (RuntimeException unavailable) {
            pause();
        }
    }

    @Override public synchronized Usage.Completion begin(Usage.Action action) {
        if (!allowed || (synthetic && action != Usage.Action.SYNTHETIC_CHECK)) return null;
        reconcile();
        if (active == null) return null;
        long token = epoch;
        long start = SystemClock.elapsedRealtime();
        return result -> finish(token, start, action, result);
    }

    private synchronized void finish(long token, long start, Usage.Action action, Usage.Result result) {
        if (!allowed || token != epoch || active == null) return;
        if (!active.equals(online())) {
            pause();
            return;
        }
        // Create SDK events only after an operation completes under the same
        // connected grant. No SDK action can remain open across a lost network.
        long duration = Math.min(120000L, Math.max(0L, SystemClock.elapsedRealtime() - start));
        String outcome = result.name().toLowerCase(Locale.ROOT);
        if (mobileInitialized) {
            String name = "statify." + action.id;
            try {
                if (action.id.startsWith("screen_")) Dynatrace.startView(action.id.substring(7));
                UserAction interaction = Dynatrace.createUserAction(
                        new UserActionConfiguration(name).withCompleteAutomatically(false));
                try {
                    interaction.addEventProperty("event_properties.outcome", outcome);
                    interaction.addEventProperty("event_properties.duration_ms", duration);
                } finally { interaction.complete(); }
            } catch (RuntimeException ignored) {}
            try {
                DTXAction span = Dynatrace.enterAction(name);
                if (span != null) {
                    try {
                        span.reportValue("outcome", outcome);
                        span.reportValue("duration_ms", duration);
                    } finally { span.leaveAction(); }
                }
            } catch (RuntimeException ignored) {}
            try {
                Dynatrace.sendBizEvent("com.statify.mobile." + action.id, payload(action, result, duration));
            } catch (JSONException | RuntimeException ignored) {}
        }
        reportAnalytics(action, outcome, duration);
    }

    private void reportAnalytics(Usage.Action action, String outcome, long duration) {
        if (analytics == null) return;
        Bundle parameters = new Bundle();
        parameters.putString("outcome", outcome);
        parameters.putLong("duration_ms", duration);
        parameters.putString("platform_name", "android");
        parameters.putLong("schema_version", 1);
        analytics.logEvent("statify_" + action.id, parameters);
    }

    static JSONObject payload(Usage.Action action, Usage.Result result, long duration) throws JSONException {
        return new JSONObject()
                .put("service.namespace", "statify")
                .put("service.name", "statify-mobile-android")
                .put("service.version", BuildConfig.VERSION_NAME)
                .put("deployment.environment.name", BuildConfig.DEBUG ? "synthetic" : "production")
                .put("schema.version", 1)
                .put("statify.platform", "android")
                .put("event.authority", "client-observed")
                .put("statify.operation", action.id)
                .put("statify.outcome", result.name().toLowerCase(Locale.ROOT))
                .put("statify.duration_ms", duration);
    }
}
