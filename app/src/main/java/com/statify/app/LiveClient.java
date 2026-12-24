package com.statify.app;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.functions.HttpsCallableReference;
import com.google.firebase.messaging.FirebaseMessaging;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** One Google account per installation. No callable accepts a client-supplied UID. */
class LiveClient {
    static final Map<String,Object> EMPTY = Collections.emptyMap();
    static final String STORE = "statify-account";
    private final Context app;
    final SharedPreferences prefs;
    private FirebaseAuth auth;
    private FirebaseFunctions functions;
    private Task<?> tail = Tasks.forResult(null);
    private boolean sending, historySending;
    final PauseHistory history;

    static LiveClient get(Context context) {
        return ((StatifyApp) context.getApplicationContext()).client();
    }

    LiveClient(StatifyApp context) {
        app = context;
        prefs = app.getSharedPreferences(STORE, Context.MODE_PRIVATE);
        history = new PauseHistory(prefs);
    }

    boolean configured() {
        return BuildConfig.FIREBASE_CONFIGURED && !app.getString(R.string.default_web_client_id).isEmpty();
    }

    String uid() {
        FirebaseUser user = auth == null ? null : auth.getCurrentUser();
        if (user == null || user.isAnonymous()) return "";
        for (com.google.firebase.auth.UserInfo info : user.getProviderData()) {
            if (GoogleAuthProvider.PROVIDER_ID.equals(info.getProviderId())) return user.getUid();
        }
        return "";
    }

    boolean active() { return !uid().isEmpty() && uid().equals(prefs.getString("uid", "")); }
    boolean notifications() { return active() && prefs.getBoolean("notifications", false); }
    boolean learning() { return active() && prefs.getBoolean("learning", false); }
    boolean sync() { return active() && prefs.getBoolean("sync", false); }
    String thoughtStyle() { return sync() ? prefs.getString("style", "") : ""; }
    String name() {
        FirebaseUser user = auth == null ? null : auth.getCurrentUser();
        return user == null || user.getDisplayName() == null ? "Your account" : user.getDisplayName();
    }

    private void initialize() {
        if (functions != null) return;
        if (!configured() || FirebaseApp.initializeApp(app) == null)
            throw new IllegalStateException("Google sign-in is unavailable in this build.");
        CheckProvider.install();
        auth = FirebaseAuth.getInstance();
        functions = FirebaseFunctions.getInstance();
    }

    void resume() {
        if (!configured()) return;
        // An older installation may still have an anonymous session. Never use
        // those credentials for a Google account or inherit its private settings.
        if (!prefs.contains("uid")) return;
        initialize();
        if (!active()) {
            prefs.edit().clear().apply();
            auth.signOut();
        } else if (notifications()) {
            refreshToken();
        }
    }

    Task<Map<String,Object>> signIn(Activity activity) {
        if (!configured()) return failure("Google sign-in is unavailable in this build.");
        return GoogleLogin.choose(activity).onSuccessTask(credential -> {
            initialize();
            return FirebaseAppCheck.getInstance().getAppCheckToken(false)
                    .onSuccessTask(token -> auth.signInWithCredential(credential))
                    .onSuccessTask(login -> {
                        if (uid().isEmpty()) {
                            auth.signOut();
                            return failure("Google account required.");
                        }
                        if (!active()) prefs.edit().clear().putString("uid", uid()).apply();
                        return Tasks.forResult(EMPTY);
                    });
        });
    }

    private interface Operation { Task<Map<String,Object>> run(); }

    // Serialize account changes and writes. Validate the account again when
    // work starts, so a queued event can never follow a user across sign-out.
    private synchronized Task<Map<String,Object>> submit(Operation op) {
        String user = uid();
        Task<Map<String,Object>> result = tail.continueWithTask(previous -> {
            if (!active() || !uid().equals(user)) return failure("Sign in again.");
            return op.run();
        });
        tail = result.continueWith(ignored -> null);
        return result;
    }

    static Task<Map<String,Object>> failure(String message) {
        return Tasks.forException(new IllegalStateException(message));
    }

    static HttpsCallableReference configureTimeout(HttpsCallableReference target) {
        // Functions 23.0.1 withTimeout() copies the name and drops a custom URL.
        // Each request has its own reference, so configure that instance in place.
        target.setTimeout(120, TimeUnit.SECONDS);
        return target;
    }

    Task<Map<String,Object>> call(StatifyEndpoint endpoint, Map<String,Object> body) {
        return configureTimeout(functions.getHttpsCallableFromUrl(endpoint.url)).call(body)
                .onSuccessTask(result -> {
                    if (!(result.getData() instanceof Map)) return failure("Invalid response.");
                    Map<String,Object> parsed = new HashMap<>();
                    for (Map.Entry<?,?> field : ((Map<?,?>) result.getData()).entrySet()) {
                        if (field.getKey() instanceof String) parsed.put((String) field.getKey(), field.getValue());
                    }
                    return Tasks.forResult(parsed);
                });
    }

    Task<Map<String,Object>> getProfile() {
        return submit(() -> call(StatifyEndpoint.GET_PROFILE, EMPTY));
    }

    Task<Map<String,Object>> search(String text, String country) {
        Map<String,Object> query = new HashMap<>();
        query.put("query", text);
        if (!country.isEmpty()) query.put("country", country);
        return submit(() -> call(StatifyEndpoint.SEARCH_CITIES, query));
    }

    private static Map<String,Object> preferences(boolean sync, Set<String> topics, String style) {
        Map<String,Object> body = new HashMap<>();
        body.put("sync", sync);
        if (sync) {
            List<String> selected = new ArrayList<>();
            for (String name : topics) selected.add(name.toLowerCase(Locale.ROOT));
            body.put("topics", selected);
            if (!style.isEmpty()) body.put("thoughtStyle", style);
        }
        return body;
    }

    Task<Map<String,Object>> register(City city, boolean reminders, boolean sync,
                                       Set<String> topics, String style) {
        Map<String,Object> request = preferences(sync, topics, style);
        return submit(() -> register(city, reminders, request));
    }

    private Task<Map<String,Object>> register(City city, boolean reminders, Map<String,Object> body) {
        body.put("city", city.id);
        body.put("notifications", reminders);
        boolean previouslyEnabled = notifications();
        Task<Map<String,Object>> result;
        if (reminders) {
            if (!EditionMessagingService.permitted(app)) return failure("Allow notifications first.");
            EditionMessagingService.createChannel(app);
            result = FirebaseMessaging.getInstance().getToken().onSuccessTask(token -> {
                body.put("token", token);
                return call(StatifyEndpoint.REGISTER_DEVICE, body);
            });
        } else result = call(StatifyEndpoint.REGISTER_DEVICE, body);
        return result.onSuccessTask(reply -> {
            prefs.edit().putBoolean("notifications", reminders).apply();
            return previouslyEnabled && !reminders ? dropToken(reply) : Tasks.forResult(reply);
        });
    }

    Task<Map<String,Object>> updatePreferences(boolean enabled, Set<String> topics, String style) {
        Map<String,Object> body = preferences(enabled, topics, style);
        return submit(() -> call(StatifyEndpoint.UPDATE_PREFERENCES, body));
    }

    void refreshToken() {
        if (!notifications()) return;
        submit(() -> {
            City city = City.restore(prefs);
            if (!notifications() || city == null) return Tasks.forResult(EMPTY);
            return register(city, EditionMessagingService.permitted(app), new HashMap<>());
        });
    }

    Task<Map<String,Object>> requestTestNotification() {
        return submit(() -> notifications() && EditionMessagingService.permitted(app)
                ? call(StatifyEndpoint.REQUEST_TEST_NOTIFICATION, EMPTY) : failure("Enable edition notifications first."));
    }

    Task<Map<String,Object>> currentEdition() {
        return submit(() -> call(StatifyEndpoint.CURRENT_EDITION, EMPTY));
    }

    Task<Map<String,Object>> readArticle(String editionId) {
        return submit(() -> call(StatifyEndpoint.READ_ARTICLE, Collections.singletonMap("editionId", editionId)));
    }

    Task<Map<String,Object>> reportEdition(String editionId, String reason) {
        Map<String,Object> report = new HashMap<>();
        report.put("editionId", editionId);
        report.put("reason", reason);
        return submit(() -> call(StatifyEndpoint.REPORT_EDITION, report));
    }

    Task<Map<String,Object>> history(String op) {
        boolean destructive = op.equals("disable") || op.equals("clear");
        if (destructive) history.stop(op);
        else if (!history.removal().isEmpty()) return failure("Finish removing history first.");
        return submit(() -> call(StatifyEndpoint.PAUSE_HISTORY, Collections.singletonMap("op",op)).onSuccessTask(result -> {
            Object state = result.get("enabled");
            String grant = PauseHistory.parseGrant(result.get("grant"));
            if (!(state instanceof Boolean) || (Boolean)state != !grant.isEmpty() ||
                    (op.equals("enable") && grant.isEmpty()) || (op.equals("disable") && !grant.isEmpty()))
                return failure("History change unconfirmed.");
            if (destructive || history.removal().isEmpty()) history.restore(grant);
            return Tasks.forResult(result);
        }));
    }

    void remember(String edition, String action) {
        if (!active() || !history.enabled()) return;
        history.queue(edition, action);
        flushHistory();
    }

    private void flushHistory() {
        if (!active() || historySending) return;
        Map<String,Object> body = history.next();
        if (body == null) return;
        String user = uid();
        historySending = true;
        submit(() -> history.grant().equals(body.get("grant")) ? call(StatifyEndpoint.PAUSE_HISTORY, body)
                : failure("History changed.")).addOnCompleteListener(task -> {
            historySending = false;
            if (!active() || !user.equals(uid()) || !history.grant().equals(body.get("grant"))) return;
            if (task.isSuccessful()) {
                Map<String,Object> result = task.getResult();
                if (Boolean.FALSE.equals(result.get("enabled"))) { history.restore(null); return; }
                if (!Boolean.TRUE.equals(result.get("accepted")) || !history.grant().equals(result.get("grant"))) return;
            } else if (!EventError.permanent(task.getException())) return;
            history.acknowledge(body);
            flushHistory();
        });
    }

    Task<Map<String,Object>> consent(boolean enabled) {
        if (!enabled) {
            SharedPreferences.Editor clear = prefs.edit().remove("learning").remove("pending")
                    .putBoolean("withdrawing", true);
            for (String key : prefs.getAll().keySet()) {
                if (key.startsWith("shown.") || key.startsWith("queued.")) clear.remove(key);
            }
            clear.apply();
        }
        Map<String,Object> body = new HashMap<>();
        body.put("enabled", enabled);
        if (enabled) body.put("version", "v1");
        return submit(() -> call(StatifyEndpoint.SET_TRAINING_CONSENT, body).onSuccessTask(result -> {
            prefs.edit().putBoolean("learning", enabled).remove("withdrawing").apply();
            return Tasks.forResult(result);
        }));
    }

    // Durably queue only the slot and action, never a headline or location.
    // The server deduplicates retries and always receives the impression first.
    void event(String editionId, String action) {
        if (!learning() || editionId == null) return;
        Set<String> pending = new TreeSet<>(prefs.getStringSet("pending", Collections.emptySet()));
        String shown = editionId + ":0shown";
        if (!prefs.getBoolean("shown." + editionId, false)) pending.add(shown);
        if (!"shown".equals(action)) pending.add(editionId + ":1" + action);
        SharedPreferences.Editor edit = prefs.edit().putStringSet("pending", pending);
        if (!prefs.contains("queued." + editionId))
            edit.putLong("queued." + editionId, System.currentTimeMillis());
        edit.apply();
        flush();
    }

    void flush() {
        flushHistory();
        if (!active() || sending) return;
        if (prefs.getBoolean("withdrawing", false)) { consent(false); return; }
        if (!learning()) return;
        Set<String> pending = new TreeSet<>(prefs.getStringSet("pending", Collections.emptySet()));
        // A server edition expires after one day. Never accumulate local action history.
        long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1);
        SharedPreferences.Editor purge = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (!key.startsWith("queued.") || prefs.getLong(key, 0) > cutoff) continue;
            String expired = key.substring("queued.".length());
            purge.remove(key).remove("shown." + expired);
            pending.removeIf(action -> action.startsWith(expired + ":"));
        }
        purge.putStringSet("pending", pending).apply();
        if (pending.isEmpty()) return;
        String item = pending.iterator().next();
        String id = item.substring(0, item.indexOf(':'));
        String action = item.substring(item.indexOf(':') + 2);
        Map<String,Object> request = new HashMap<>();
        request.put("editionId", id);
        request.put("action", action);
        String user = uid();
        sending = true;
        submit(() -> learning() ? call(StatifyEndpoint.RECORD_EVENT, request) : failure("Personalisation off."))
                .addOnCompleteListener(task -> {
                    sending = false;
                    if (!learning() || !user.equals(uid())) return;
                    if (!task.isSuccessful() && !EventError.permanent(task.getException())) return;
                    Set<String> remaining = new TreeSet<>(prefs.getStringSet("pending", Collections.emptySet()));
                    remaining.remove(item);
                    SharedPreferences.Editor edit = prefs.edit().putStringSet("pending", remaining);
                    if (task.isSuccessful() && action.equals("shown")) edit.putBoolean("shown." + id, true);
                    edit.apply();
                    flush();
                });
    }

    private static final class EventError {
        static boolean permanent(Exception error) {
            if (!(error instanceof com.google.firebase.functions.FirebaseFunctionsException)) return false;
            switch (((com.google.firebase.functions.FirebaseFunctionsException)error).getCode()) {
                case NOT_FOUND: case FAILED_PRECONDITION: case PERMISSION_DENIED: case INVALID_ARGUMENT:
                    return true;
                default: return false;
            }
        }
    }

    private Task<Map<String,Object>> dropToken(Map<String,Object> result) {
        app.getSystemService(NotificationManager.class).cancel(EditionMessagingService.TAG, 0);
        return FirebaseMessaging.getInstance().deleteToken().continueWith(ignored -> result);
    }

    Task<Map<String,Object>> signOut() {
        return submit(() -> call(StatifyEndpoint.UNREGISTER_DEVICE, EMPTY).onSuccessTask(this::endSession));
    }

    Task<Map<String,Object>> deleteAccount(Activity activity) {
        String user = uid();
        return GoogleLogin.choose(activity).onSuccessTask(credential -> submit(() -> {
            FirebaseUser signedIn = auth.getCurrentUser();
            if (signedIn == null || !user.equals(uid())) return failure("Sign in again.");
            return signedIn.reauthenticate(credential)
                    .onSuccessTask(done -> signedIn.getIdToken(true))
                    .onSuccessTask(token -> call(StatifyEndpoint.DELETE_ACCOUNT, EMPTY))
                    .onSuccessTask(reply -> Boolean.TRUE.equals(reply.get("pending"))
                            ? endSession(reply) : failure("Account deletion was not confirmed."));
        }));
    }

    Task<Map<String,Object>> endSession(Map<String,Object> response) {
        boolean hadToken = notifications();
        prefs.edit().clear().apply();
        auth.signOut();
        GoogleLogin.clear(app);
        return hadToken ? dropToken(response) : Tasks.forResult(response);
    }
}
