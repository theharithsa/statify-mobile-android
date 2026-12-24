package com.statify.app;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** One opted-in local profile and one anonymous identity per installation. */
final class LiveClient {
    private static final Map<String,Object> EMPTY = Collections.emptyMap();
    private final Context app;
    private final SharedPreferences session, settings;
    private Task<?> tail = Tasks.forResult(null);
    private FirebaseAuth auth;
    private FirebaseFunctions functions;

    static LiveClient get(Context context) {
        return ((StatifyApp) context.getApplicationContext()).client();
    }

    LiveClient(StatifyApp context) {
        app = context;
        session = app.getSharedPreferences("session", Context.MODE_PRIVATE);
        settings = app.getSharedPreferences("statify-live", Context.MODE_PRIVATE);
    }

    private String profile() { return session.getString("profile", ""); }
    boolean configured() { return BuildConfig.FIREBASE_CONFIGURED; }
    boolean active() {
        String selected = profile();
        return configured() && !selected.isEmpty() && selected.equals(settings.getString("profile", ""));
    }
    boolean notifications() { return active() && settings.getBoolean("notifications", false); }
    boolean training() { return active() && settings.getBoolean("training", false); }
    boolean sync() { return active() && settings.getBoolean("sync", false); }
    String thoughtStyle() { return sync() ? settings.getString("style", "") : ""; }

    private void initialize() {
        if (functions != null) return;
        if (!configured() || FirebaseApp.initializeApp(app) == null) {
            throw new IllegalStateException("Cloud configuration is unavailable.");
        }
        CheckProvider.install();
        auth = FirebaseAuth.getInstance();
        functions = FirebaseFunctions.getInstance("us-central1");
    }

    void resume() {
        if (!active()) return;
        initialize();
        if (notifications()) refreshToken();
    }

    private interface Operation {
        Task<Map<String,Object>> run();
    }

    // Serialize token changes, feedback, consent and sign-out. The next operation runs
    // even on failure. Recheck the profile and session at execution time.
    private synchronized Task<Map<String,Object>> submit(boolean joining, Operation operation) {
        String selected = profile();
        Task<Map<String,Object>> result = tail.continueWithTask(previous -> {
            if (!configured() || selected.isEmpty() || !selected.equals(profile())) {
                return failure("Select a profile with the pilot enabled.");
            }
            if (joining) {
                if (settings.contains("profile")) return failure("Disconnect the active profile first.");
                initialize();
            } else if (!active() || auth == null || auth.getCurrentUser() == null ||
                    !auth.getCurrentUser().getUid().equals(settings.getString("uid", ""))) {
                return failure("The current pilot session is unavailable.");
            }
            return operation.run();
        });
        tail = result.continueWith(ignored -> null);
        return result;
    }

    private static Task<Map<String,Object>> failure(String message) {
        return Tasks.forException(new IllegalStateException(message));
    }

    private Task<Map<String,Object>> call(String method, Map<String,Object> body) {
        return functions.getHttpsCallable(method).withTimeout(120, TimeUnit.SECONDS).call(body)
                .onSuccessTask(response -> {
                    Object raw = response.getData();
                    if (!(raw instanceof Map)) return failure("Unexpected cloud response.");
                    Map<String,Object> parsed = new HashMap<>();
                    for (Map.Entry<?,?> pair : ((Map<?,?>) raw).entrySet()) {
                        if (pair.getKey() instanceof String) parsed.put((String) pair.getKey(), pair.getValue());
                    }
                    return Tasks.forResult(parsed);
                });
    }

    Task<Map<String,Object>> connect(boolean notifications) {
        String selected = profile();
        return submit(true, () -> {
            if (notifications && !EditionMessagingService.permitted(app)) {
                return failure("Allow Statify notifications first.");
            }
            if (auth.getCurrentUser() != null) auth.signOut();
            // Fail before provisioning an anonymous user if attestation is unavailable.
            return FirebaseAppCheck.getInstance().getAppCheckToken(false)
                    .onSuccessTask(attestation -> auth.signInAnonymously()).onSuccessTask(login -> {
                if (!selected.equals(profile())) return failure("The local profile changed.");
                return register(notifications).onSuccessTask(response -> {
                    settings.edit().putString("profile", selected)
                            .putString("uid", login.getUser().getUid())
                            .putBoolean("notifications", notifications).apply();
                    return Tasks.forResult(response);
                });
            }).addOnFailureListener(error -> auth.signOut());
        });
    }

    private Task<Map<String,Object>> register(boolean enabled) {
        Map<String,Object> request = new HashMap<>();
        request.put("city", "bengaluru");
        request.put("notifications", enabled);
        if (!enabled) return call("registerDevice", request);
        if (!EditionMessagingService.permitted(app)) return failure("Allow Statify notifications first.");
        EditionMessagingService.createChannel(app);
        return FirebaseMessaging.getInstance().getToken().onSuccessTask(token -> {
            request.put("token", token);
            return call("registerDevice", request);
        });
    }

    void refreshToken() {
        if (!notifications()) return;
        submit(false, () -> {
            if (!notifications()) return Tasks.forResult(EMPTY);
            // On process start this also repairs a token refresh that failed while offline.
            return changeNotifications(EditionMessagingService.permitted(app));
        });
    }

    private Task<Map<String,Object>> changeNotifications(boolean enabled) {
        boolean hadToken = notifications();
        return register(enabled).onSuccessTask(response -> {
            settings.edit().putBoolean("notifications", enabled).apply();
            if (hadToken && !enabled) return dropToken(response);
            return Tasks.forResult(response);
        });
    }

    private Task<Map<String,Object>> dropToken(Map<String,Object> response) {
        app.getSystemService(NotificationManager.class).cancel(EditionMessagingService.TAG, 0);
        // Server-side unregister is authoritative even if local FCM cleanup goes offline.
        return FirebaseMessaging.getInstance().deleteToken().continueWith(ignored -> response);
    }

    Task<Map<String,Object>> updateNotifications(boolean enabled) {
        return submit(false, () -> changeNotifications(enabled));
    }

    Task<Map<String,Object>> requestTestNotification() {
        return submit(false, () -> notifications() && EditionMessagingService.permitted(app)
                ? call("requestTestNotification", EMPTY) : failure("Enable edition notifications first."));
    }

    Task<Map<String,Object>> currentEdition() {
        return submit(false, () -> call("currentEdition", EMPTY));
    }

    Task<Map<String,Object>> updatePreferences(boolean enabled, List<String> topics,
                                                Map<String,Double> scores) {
        return updatePreferences(enabled, topics, scores, thoughtStyle());
    }

    Task<Map<String,Object>> updatePreferences(boolean enabled, List<String> topics,
                                                Map<String,Double> scores, String style) {
        Map<String,Object> request = new HashMap<>();
        request.put("sync", enabled);
        String selectedStyle = enabled && style != null ? style : "";
        if (enabled) {
            if (topics != null) request.put("topics", new ArrayList<>(topics));
            if (scores != null) request.put("preferences", new HashMap<>(scores));
            if (!selectedStyle.isEmpty()) request.put("thoughtStyle", selectedStyle);
        }
        return submit(false, () -> call("updatePreferences", request).onSuccessTask(response -> {
            settings.edit().putBoolean("sync", enabled).putString("style", selectedStyle).apply();
            return Tasks.forResult(response);
        }));
    }

    private Task<Map<String,Object>> consent(boolean enabled) {
        Map<String,Object> request = new HashMap<>();
        request.put("enabled", enabled);
        if (enabled) request.put("version", "v1");
        return call("setTrainingConsent", request).onSuccessTask(response -> {
            settings.edit().putBoolean("training", enabled).apply();
            return Tasks.forResult(response);
        });
    }

    Task<Map<String,Object>> setTrainingConsent(boolean enabled) {
        return submit(false, () -> consent(enabled));
    }

    Task<Map<String,Object>> recordEvent(String editionId, String action) {
        if (!training()) return failure("Shared training is off.");
        return submit(false, () -> {
            if (!training()) return failure("Shared training is off.");
            Map<String,Object> request = new HashMap<>();
            request.put("editionId", editionId);
            request.put("action", action);
            return call("recordEvent", request);
        });
    }

    Task<Map<String,Object>> disconnect() {
        return submit(false, () -> consent(false)
                .onSuccessTask(result -> {
                    if (!sync()) return Tasks.forResult(EMPTY);
                    return call("updatePreferences", Collections.singletonMap("sync", false))
                            .onSuccessTask(reply -> {
                                settings.edit().remove("sync").remove("style").apply();
                                return Tasks.forResult(reply);
                            });
                })
                .onSuccessTask(result -> call("unregisterDevice", EMPTY))
                .onSuccessTask(this::endSession));
    }

    Task<Map<String,Object>> deleteAccount() {
        // The server enforces recent sign-in and revokes training and delivery atomically.
        return submit(false, () -> call("deleteAccount", EMPTY).onSuccessTask(this::endSession));
    }

    private Task<Map<String,Object>> endSession(Map<String,Object> response) {
        boolean hadToken = notifications();
        settings.edit().clear().apply();
        auth.signOut();
        return hadToken ? dropToken(response) : Tasks.forResult(response);
    }
}
