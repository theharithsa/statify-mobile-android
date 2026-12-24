package com.statify.app;

import android.app.Activity;
import android.content.SharedPreferences;
import androidx.credentials.exceptions.*;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.functions.FirebaseFunctionsException;
import org.json.JSONObject;
import java.util.*;

/** Session-bound state survives activity recreation. No Activity is stored here. */
public final class LiveState extends ViewModel {
    LiveClient client;
    SharedPreferences prefs;
    boolean busy, loading, failed, sync, learning, reminders, automatic, locating;
    String style = "", message = "", query = "";
    City chosen;
    final Set<String> selected = new LinkedHashSet<>();
    final List<City> results = new ArrayList<>();
    enum Destination { HOME, WELCOME, CITY, REVIEW, TOPICS, SETUP }
    Destination destination;
    LiveEdition current, reportTarget;
    String reportReason = "";
    boolean reported;
    private Runnable listener;
    private boolean dirty;
    private long requested = -1;
    private int generation;

    void bind(LiveClient transport) {
        if (client != null) return;
        client = transport;
        prefs = client.prefs;
        restore();
    }

    void restore() {
        chosen = City.restore(prefs);
        automatic = prefs.getBoolean("automatic", false);
        selected.clear();
        selected.addAll(new EditionBook(prefs).interests());
        sync = client.sync();
        style = client.thoughtStyle();
        reminders = client.notifications();
        learning = client.learning();
        results.clear();
        query = "";
        message = "";
    }

    void listen(Runnable callback) {
        listener = callback;
        if (dirty && listener != null) changed();
    }

    void changed() {
        dirty = listener == null;
        if (listener != null) listener.run();
    }

    private void begin() {
        message = "";
        busy = true;
        changed();
    }

    private void clear() {
        generation++;
        requested = -1;
        current = null;
        chooseReport(null);
        loading = failed = false;
    }

    private void finish(Destination target) {
        busy = false;
        destination = target;
        changed();
    }

    private void failure(Exception error) {
        if (error instanceof GetCredentialCancellationException) message = "";
        else if (error instanceof NoCredentialException)
            message = "Add a Google account in Android settings, then try again.";
        else if (error instanceof GetCredentialException)
            message = "Google sign-in is unavailable. Check Google Play services and try again.";
        else if (error instanceof FirebaseAuthUserCollisionException ||
                (error instanceof com.google.firebase.auth.FirebaseAuthException &&
                        "ERROR_USER_MISMATCH".equals(((com.google.firebase.auth.FirebaseAuthException) error).getErrorCode())))
            message = "Use the Google account you signed in with.";
        else if (error instanceof com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException)
            message = "For your security, verify your Google account again.";
        else if (error instanceof FirebaseFunctionsException) {
            switch (((FirebaseFunctionsException)error).getCode()) {
                case UNAUTHENTICATED: message = "Please sign in again to continue."; break;
                case PERMISSION_DENIED: message = "Unable to verify this app or account. Check your installation."; break;
                case FAILED_PRECONDITION: message = "This change isn’t available yet. Check your settings."; break;
                case INVALID_ARGUMENT: message = "Check your city and interests, then try again."; break;
                default: message = "The service is unavailable. Check your connection and retry.";
            }
        } else message = "Couldn’t connect. Check your internet connection and try again.";
        finish(null);
    }

    void signIn(Activity activity) {
        if (!client.configured()) {
            message = "Google sign-in hasn’t been configured for this build.";
            changed();
            return;
        }
        begin();
        client.signIn(activity).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            loadProfile();
        });
    }

    void loadProfile() {
        begin();
        client.getProfile().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            Object data = task.getResult().get("profile");
            if (data == null) {
                restore();
                finish(Destination.CITY);
                return;
            }
            try {
                Map<?, ?> profile = (Map<?, ?>) data;
                chosen = City.read(profile);
                sync = Boolean.TRUE.equals(profile.get("sync"));
                learning = Boolean.TRUE.equals(profile.get("learning")) && !prefs.getBoolean("withdrawing", false);
                style = profile.get("thoughtStyle") instanceof String ? (String)profile.get("thoughtStyle") : "";
                selected.clear();
                if (profile.get("topics") instanceof List) {
                    for (Object item : (List<?>) profile.get("topics")) {
                        for (String topic : Edition.topics) if (topic.equalsIgnoreCase(String.valueOf(item))) selected.add(topic);
                    }
                }
                // Device permission and an FCM token never carry over between installations.
                reminders = client.notifications() && Boolean.TRUE.equals(profile.get("notifications"));
                client.register(chosen, reminders, sync, selected, style).addOnCompleteListener(registration -> {
                    if (!registration.isSuccessful()) { failure(registration.getException()); return; }
                    persist();
                    prefs.edit().putBoolean("learning", learning).apply();
                    clear();
                    finish(Destination.HOME);
                });
            } catch (RuntimeException invalid) {
                message = "Couldn’t load your settings. Please try again.";
                finish(null);
            }
        });
    }

    void search(String term, String country, boolean travelling) {
        if (travelling) restore();
        query = term;
        results.clear();
        if (term.length() > 100 || term.isEmpty() || (term.length() == 1 &&
                Character.UnicodeScript.of(term.charAt(0)) != Character.UnicodeScript.HAN)) {
            message = "Enter at least two letters of the city name.";
            changed();
            return;
        }
        begin();
        client.search(term, country).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            Object cities = task.getResult().get("cities");
            if (cities instanceof List) {
                for (Object item : (List<?>)cities) {
                    try { results.add(City.read((Map<?,?>)item)); }
                    catch (RuntimeException invalid) { /* Skip a malformed match. */ }
                }
            }
            City match = automatic ? City.exact(results, term, country) : null;
            if (match != null) {
                chosen = match;
                if (travelling) {
                    City prior = City.restore(prefs);
                    if (prior == null || !prefs.getBoolean("automatic", false) || prior.id.equals(match.id)) {
                        finish(null);
                        return;
                    }
                    busy = false;
                    save(true);
                } else finish(City.restore(prefs) == null ? Destination.TOPICS : Destination.SETUP);
                return;
            }
            if (results.isEmpty()) message = "No matches. Try another spelling or a nearby city.";
            else if (automatic) message = "Choose your city from these nearby matches.";
            finish(travelling ? Destination.REVIEW : null);
        });
    }

    private void persist() {
        City previous = City.restore(prefs);
        if (previous != null && !previous.id.equals(chosen.id)) new EditionBook(prefs).clearHistory();
        SharedPreferences.Editor edit = prefs.edit().putBoolean("automatic", automatic)
                .putBoolean("notifications", reminders).putBoolean("sync", sync)
                .putString("style", sync ? style : "")
                .putStringSet("interests", sync ? new LinkedHashSet<>(selected) : Collections.emptySet());
        chosen.write(edit);
        edit.apply();
    }

    void save() { save(false); }

    private void save(boolean moved) {
        if (chosen == null || busy) return;
        begin();
        client.register(chosen, reminders, sync, selected, style).onSuccessTask(response -> {
            persist();
            return (learning != client.learning() || prefs.getBoolean("withdrawing", false))
                    ? client.consent(learning) : Tasks.forResult(response);
        }).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            clear();
            restore();
            if (moved) message = "Your editions now follow " + chosen.display() + ". Tap the city to change it.";
            finish(Destination.HOME);
        });
    }

    void changeLearning(boolean enabled) {
        begin();
        client.consent(enabled).addOnCompleteListener(task -> {
            learning = client.learning();
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            finish(null);
        });
    }

    void end(Activity activity, boolean delete) {
        begin();
        // A deletion request retires consent on the server in the same transaction.
        Task<Map<String,Object>> cleanup = !delete && prefs.getBoolean("withdrawing", false)
                ? client.consent(false) : Tasks.forResult(LiveClient.EMPTY);
        cleanup.onSuccessTask(done -> delete ? client.deleteAccount(activity) : client.signOut())
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) { failure(task.getException()); return; }
                    clear();
                    restore();
                    if (delete) message = "Account deletion requested. You’re signed out and local history is cleared.";
                    finish(Destination.WELCOME);
                });
    }

    LiveEdition get(long window) {
        if (current != null && (current.window != window || current.expiresMs <= System.currentTimeMillis()))
            current = null;
        if (!client.active()) return null;
        if (requested == window) return current;
        requested = window;
        current = LiveEdition.cached(prefs, window);
        loading = true;
        failed = false;
        int request = ++generation;
        client.currentEdition().addOnCompleteListener(task -> {
            if (request != generation || !client.active()) return;
            loading = false;
            if (!task.isSuccessful()) failed = true;
            else {
                try {
                    Object value = task.getResult().get("edition");
                    if (value == null) {
                        current = null;
                        prefs.edit().remove(LiveEdition.CACHE + window).apply();
                    } else {
                        LiveEdition next = new LiveEdition(new JSONObject((Map<?,?>)value), window);
                        City saved = City.restore(prefs);
                        if (saved == null || !saved.city.equals(next.city) || !saved.country.equals(next.country))
                            throw new IllegalArgumentException("City changed");
                        current = next;
                        current.cache(prefs);
                    }
                } catch (Exception invalid) {
                    current = null;
                    failed = true;
                    prefs.edit().remove(LiveEdition.CACHE + window).apply();
                }
            }
            changed();
        });
        return current;
    }

    void chooseReport(LiveEdition target) {
        reportTarget = target;
        reportReason = "";
        reported = false;
    }

    void report() {
        if (busy || reported || reportTarget == null || reportReason.isEmpty()) return;
        if (reportTarget.expiresMs <= System.currentTimeMillis()) {
            chooseReport(null);
            changed();
            return;
        }
        begin();
        client.reportEdition(reportTarget.id, reportReason).addOnCompleteListener(task -> {
            if (task.isSuccessful() && Boolean.TRUE.equals(task.getResult().get("accepted"))) {
                reported = true;
            } else if (task.getException() instanceof FirebaseFunctionsException &&
                    ((FirebaseFunctionsException)task.getException()).getCode() == FirebaseFunctionsException.Code.NOT_FOUND) {
                chooseReport(null);
            } else {
                message = "We couldn’t send the report. Please try again.";
            }
            finish(null);
        });
    }

    void testPush() {
        if (busy || !client.notifications()) return;
        begin();
        client.requestTestNotification().addOnCompleteListener(task -> {
            if (task.isSuccessful() && Boolean.TRUE.equals(task.getResult().get("queued")))
                message = "Test reminder queued.";
            else message = "Already sent or unavailable for this edition.";
            finish(null);
        });
    }

    void refresh() { if (!busy) clear(); }
    void retry() { refresh(); changed(); }
}
