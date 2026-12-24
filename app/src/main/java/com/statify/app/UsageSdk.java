package com.statify.app;

import android.app.Application;
import android.os.Bundle;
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
import java.util.EnumMap;
import java.util.Locale;
import org.json.JSONException;
import org.json.JSONObject;

/** SDK boundary. Honor the device's local choice before any SDK call. */
final class UsageSdk implements Usage.Sink {
    private final Application app;
    private FirebaseAnalytics analytics;
    private boolean started, firebaseReady, mobileInitialized;
    private final boolean synthetic;

    UsageSdk(Application app) { this(app, false); }

    UsageSdk(Application app, boolean synthetic) {
        this.app = app;
        this.synthetic = BuildConfig.DEBUG && synthetic;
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

    @Override public void firebaseReady() {
        if ((BuildConfig.DEBUG && !synthetic) || !BuildConfig.FIREBASE_CONFIGURED) return;
        firebaseReady = true;
        analytics = FirebaseAnalytics.getInstance(app);
        analytics.setConsent(permissions(started));
        analytics.setAnalyticsCollectionEnabled(started);
    }

    @Override public void endSession() {
        // Keep the device preference, discard the previous account's analytics session.
        if (analytics != null) analytics.resetAnalyticsData();
        if (mobileInitialized) {
            privacy(DataCollectionLevel.OFF);
            privacy(DataCollectionLevel.PERFORMANCE);
        }
    }

    @Override public void consent(boolean allow) {
        // Only the isolated instrumentation fixture can open this path on debug.
        if ((BuildConfig.DEBUG || !BuildConfig.FIREBASE_CONFIGURED) && !synthetic) return;
        if (!allow) {
            try {
                if (analytics != null) {
                    analytics.setAnalyticsCollectionEnabled(false);
                    analytics.setConsent(permissions(false));
                    analytics.resetAnalyticsData();
                    analytics = null;
                }
            } finally {
                started = false;
                if (mobileInitialized) privacy(DataCollectionLevel.OFF);
            }
            return;
        }
        if (synthetic && BuildConfig.FIREBASE_CONFIGURED) {
            // Exercise the Analytics stream independently of mobile monitoring.
            started = true;
            firebaseReady();
            return;
        }
        if (!mobileInitialized) {
            Dynatrace.startup(app, new DynatraceConfigurationBuilder(BuildConfig.MOBILE_APP_ID,
                    BuildConfig.MOBILE_BEACON).withUserOptIn(true).withStartupWithGrailEnabled(true)
                    .withActivityMonitoring(false).withAnrReporting(false)
                    .withCrashReporting(false).withNativeCrashReporting(false).buildConfiguration());
            mobileInitialized = true;
            Dynatrace.setAutomaticUserActionDetection(false);
        }
        started = true;
        // Session-level monitoring. Never tag a person or enable replay.
        privacy(DataCollectionLevel.PERFORMANCE);
        if (firebaseReady) firebaseReady();
    }

    @Override public Usage.Completion begin(Usage.Action action) {
        if (!started) return null;
        if (synthetic && action != Usage.Action.SYNTHETIC_CHECK) return null;
        if (synthetic && BuildConfig.FIREBASE_CONFIGURED)
            return result -> reportAnalytics(action, result.name().toLowerCase(Locale.ROOT), 0L);
        if (action.id.startsWith("screen_")) Dynatrace.startView(action.id.substring(7));
        // The SDK exposes different APIs for Grail and Classic sessions.
        String name = "statify." + action.id;
        UserAction interaction = Dynatrace.createUserAction(
                new UserActionConfiguration(name).withCompleteAutomatically(false));
        DTXAction span = Dynatrace.enterAction(name);
        long start = SystemClock.elapsedRealtime();
        return result -> {
            long duration = Math.min(120000L, Math.max(0L, SystemClock.elapsedRealtime() - start));
            String outcome = result.name().toLowerCase(Locale.ROOT);
            try {
                try {
                    interaction.addEventProperty("event_properties.outcome", outcome);
                    interaction.addEventProperty("event_properties.duration_ms", duration);
                } finally { interaction.complete(); }
            } catch (RuntimeException ignored) {}
            try {
                if (span != null) {
                    try { span.reportValue("outcome", outcome); } finally { span.leaveAction(); }
                }
            } catch (RuntimeException ignored) {}
            // Business events can be independent of session privacy. Only Usage
            // can invoke this callback, checking the same grant again at completion.
            try {
                Dynatrace.sendBizEvent("com.statify.mobile." + action.id, payload(action, result, duration));
            } catch (JSONException | RuntimeException ignored) {}
            reportAnalytics(action, outcome, duration);
        };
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
