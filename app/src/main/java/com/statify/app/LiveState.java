package com.statify.app;

import android.content.SharedPreferences;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.google.firebase.functions.FirebaseFunctionsException;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.*;

/** Holds in-flight work across rotation, without retaining an Activity after onStop. */
public final class LiveState extends ViewModel {
    LiveClient client;
    SharedPreferences profile;
    LiveEdition current;
    boolean busy, loading, updatePending, failed;
    boolean reminders, sync, staleDeletion;
    String style = "", message;
    enum Destination { HOME, SIGN_OUT, SETTINGS }
    Destination destination;
    private long requested = -1;
    private int generation;
    private Runnable redraw;
    private boolean dirty;

    void bind(LiveClient api, SharedPreferences prefs) {
        client = api;
        if (profile == prefs) return;
        profile = prefs;
        clear();
        resetForm();
    }

    void resetForm() {
        reminders = client.active() && client.notifications();
        sync = client.active() && client.sync();
        style = sync ? client.thoughtStyle() : "";
    }

    void clear() {
        generation++;
        current = null;
        requested = -1;
        failed = loading = updatePending = false;
    }

    void listen(Runnable listener) {
        redraw = listener;
        if (listener != null && dirty) changed();
    }

    private void changed() {
        dirty = redraw == null;
        if (redraw != null) redraw.run();
    }

    private Task<Map<String,Object>> preferences(boolean enabled, String selectedStyle) {
        Map<String,Double> weights = enabled ? new EditionBook(profile).summary() : Collections.emptyMap();
        return client.updatePreferences(enabled, new ArrayList<>(weights.keySet()), weights,
                enabled ? selectedStyle : "");
    }

    void save() {
        if (busy) return;
        busy = true;
        changed();
        Task<Map<String,Object>> registration = client.active()
                ? client.updateNotifications(reminders) : client.connect(reminders);
        registration.onSuccessTask(result -> preferences(sync, style)).addOnCompleteListener(task -> {
            busy = false;
            if (client.active()) resetForm();
            if (task.isSuccessful()) {
                clear();
                destination = Destination.HOME;
            } else {
                destination = Destination.SETTINGS;
                message = client.active() ? "Some choices couldn’t be saved. Check your settings and try again."
                        : "Couldn’t connect. Check your connection and try again.";
            }
            changed();
        });
    }

    void updateSummary() {
        if (!client.active() || !client.sync()) return;
        if (busy) { updatePending = true; return; }
        busy = true;
        preferences(true, client.thoughtStyle()).addOnCompleteListener(task -> {
            busy = false;
            if (!task.isSuccessful()) message = "Saved on your phone. Retry sync in Live editions.";
            if (updatePending) {
                updatePending = false;
                updateSummary();
            }
            changed();
        });
    }

    void disconnect(boolean signOut) {
        endAccess(signOut, false);
    }

    void deleteAccount() {
        endAccess(false, true);
    }

    private void endAccess(boolean signOut, boolean delete) {
        if (busy) return;
        busy = true;
        staleDeletion = false;
        changed();
        Task<Map<String,Object>> request = delete ? client.deleteAccount() : client.disconnect();
        request.addOnCompleteListener(task -> {
            busy = false;
            if (task.isSuccessful()) {
                clear();
                SharedPreferences.Editor remove = profile.edit();
                for (String key : profile.getAll().keySet())
                    if (key.startsWith(delete ? "pilot." : LiveEdition.CACHE)) remove.remove(key);
                remove.apply();
                resetForm();
                if (delete) message = "Account deletion requested";
                destination = signOut ? Destination.SIGN_OUT : Destination.HOME;
            } else {
                resetForm();
                if (delete && task.getException() instanceof FirebaseFunctionsException &&
                        ((FirebaseFunctionsException)task.getException()).getCode() ==
                                FirebaseFunctionsException.Code.UNAUTHENTICATED) {
                    staleDeletion = true;
                } else {
                    message = delete ? "Couldn’t request deletion. Stay signed in and retry."
                            : "Disconnect incomplete. Check your connection and try again.";
                }
            }
            changed();
        });
    }

    LiveEdition get(long window) {
        if (current != null && (current.window != window || current.expiresMs <= System.currentTimeMillis()))
            current = null;
        if (!client.active()) return null;
        if (requested == window) return current;
        requested = window;
        current = LiveEdition.cached(profile, window);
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
                        profile.edit().remove(LiveEdition.CACHE + window).apply();
                    } else {
                        current = new LiveEdition(new JSONObject((Map<?,?>)value), window);
                        current.cache(profile);
                    }
                } catch (JSONException | RuntimeException invalid) {
                    current = null;
                    failed = true;
                    profile.edit().remove(LiveEdition.CACHE + window).apply();
                }
            }
            changed();
        });
        return current;
    }

    void testPush() {
        if (busy || !client.notifications()) return;
        busy = true;
        changed();
        client.requestTestNotification().addOnCompleteListener(task -> {
            busy = false;
            if (task.isSuccessful() && Boolean.TRUE.equals(task.getResult().get("queued"))) {
                message = "Test reminder queued";
            } else if (task.getException() instanceof FirebaseFunctionsException &&
                    ((FirebaseFunctionsException) task.getException()).getCode() ==
                            FirebaseFunctionsException.Code.FAILED_PRECONDITION) {
                message = "Already sent or unavailable for this edition.";
            } else {
                message = "Test unavailable. Check your connection and try again.";
            }
            changed();
        });
    }

    void refresh() {
        if (!loading && !busy) requested = -1;
    }

    void retry() {
        refresh();
        changed();
    }
}
