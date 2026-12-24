package com.statify.app;

import com.google.android.gms.tasks.Task;
import com.google.firebase.functions.FirebaseFunctionsException;
import com.google.firebase.functions.FirebaseFunctionsException.Code;
import java.util.Locale;

/**
 * The only entry point for optional usage measurement. Callers cannot supply
 * attributes, screen text, URLs, account identifiers or exception details.
 */
final class Usage {
    enum Action {
        SCREEN_WELCOME, SCREEN_CITY, SCREEN_INTRO, SCREEN_TODAY, SCREEN_SETTINGS, SCREEN_PROFILE, SCREEN_SAVED, SCREEN_APPEARANCE,
        SCREEN_PRIVACY, SCREEN_NOTIFICATIONS, SCREEN_SHARE,
        SIGN_IN, SEARCH_CITY, CHOOSE_CITY, LOAD_EDITION, LOAD_PROFILE, SAVE_SETTINGS,
        REGISTER_DEVICE, SIGN_OUT, DELETE_ACCOUNT, OPEN_PRIVACY_NOTICE, OPEN_ATTRIBUTION,
        TEST_REMINDER, POST_REMINDER, OPEN_REMINDER, CHANGE_REMINDERS, OPEN_SYSTEM_SETTINGS,
        SAVE_THOUGHT, REMOVE_BOOKMARK, OPEN_ARCHIVE, OLDER_EDITION, NEWER_EDITION, RETURN_TODAY,
        LOAD_BOOKMARKS, SHOW_EARLIER, CLEAR_ARCHIVE,
        CHANGE_THEME, CHANGE_MOTION, CHANGE_ARCHIVE, CHANGE_CLOUD_HISTORY, CHANGE_FORMAT,
        INVERT_CARD, OPEN_SHARE_CHOOSER, SAVE_IMAGE, RETRY_EDITION, SYNTHETIC_CHECK;

        final String id = name().toLowerCase(Locale.ROOT);

        // Allowlist, never derive event names from an endpoint or request body.
        static Action request(StatifyEndpoint endpoint) {
            switch (endpoint) {
                case SEARCH_CITIES: return SEARCH_CITY;
                case CURRENT_EDITION: return LOAD_EDITION;
                case GET_PROFILE: return LOAD_PROFILE;
                case REGISTER_DEVICE: return REGISTER_DEVICE;
                case UPDATE_PREFERENCES: return SAVE_SETTINGS;
                case REQUEST_TEST_NOTIFICATION: return TEST_REMINDER;
                case UNREGISTER_DEVICE: return SIGN_OUT;
                case DELETE_ACCOUNT: return DELETE_ACCOUNT;
                default: return null;
            }
        }
    }

    enum Result {
        OK, FAILED, CANCELLED, NETWORK, TIMEOUT, DENIED, INVALID, RATE_LIMITED;

        static Result failure(Exception error) {
            if (error instanceof java.net.SocketTimeoutException) return TIMEOUT;
            if (error instanceof java.io.IOException) return NETWORK;
            if (!(error instanceof FirebaseFunctionsException)) return FAILED;
            Code code = ((FirebaseFunctionsException) error).getCode();
            if (code == Code.CANCELLED) return CANCELLED;
            if (code == Code.UNAVAILABLE) return NETWORK;
            if (code == Code.DEADLINE_EXCEEDED) return TIMEOUT;
            if (code == Code.PERMISSION_DENIED || code == Code.UNAUTHENTICATED) return DENIED;
            if (code == Code.INVALID_ARGUMENT || code == Code.FAILED_PRECONDITION) return INVALID;
            if (code == Code.RESOURCE_EXHAUSTED) return RATE_LIMITED;
            return FAILED;
        }
    }
    interface Completion { void finish(Result result); }
    interface Sink {
        void consent(boolean allow);
        default void firebaseReady() {}
        default void endSession() {}
        Completion begin(Action action);
    }

    private final Sink sink;
    private boolean enabled;
    private long grant;

    Usage(Sink sink) { this.sink = sink; }
    synchronized boolean enabled() { return enabled; }

    synchronized void firebaseReady() {
        try { sink.firebaseReady(); } catch (RuntimeException ignored) {}
    }

    synchronized void endSession() {
        grant++;
        if (!enabled) return;
        try { sink.endSession(); } catch (RuntimeException ignored) {}
    }

    synchronized void consent(boolean allow) {
        if (enabled == allow) return;
        // Close the gate before revoking at the SDKs, including for asynchronous results.
        enabled = false;
        grant++;
        try {
            sink.consent(allow);
            enabled = allow;
        } catch (RuntimeException unavailable) {
            // Analytics cannot prevent a sign-out, deletion, or any app operation.
            try { sink.consent(false); } catch (RuntimeException ignored) {}
        }
    }

    void event(Action action) { begin(action).finish(Result.OK); }

    synchronized Span begin(Action action) {
        Completion completion = null;
        if (enabled && action != null) {
            try { completion = sink.begin(action); } catch (RuntimeException ignored) {}
        }
        return new Span(completion, grant);
    }

    final class Span {
        private Completion completion;
        private final long startedWith;

        private Span(Completion completion, long startedWith) {
            this.completion = completion;
            this.startedWith = startedWith;
        }

        void finish(Result result) {
            synchronized (Usage.this) {
                Completion callback = completion;
                completion = null;
                if (!enabled || startedWith != grant || callback == null) return;
                try { callback.finish(result); } catch (RuntimeException ignored) {}
            }
        }

        <T> Task<T> observe(Task<T> task) {
            if (completion != null) task.addOnCompleteListener(done ->
                    finish(done.isCanceled() ? Result.CANCELLED : done.isSuccessful() ? Result.OK : Result.failure(done.getException())));
            return task;
        }
    }
}
