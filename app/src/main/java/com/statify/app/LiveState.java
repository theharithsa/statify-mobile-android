package com.statify.app;

import android.app.Activity;
import android.content.SharedPreferences;
import androidx.credentials.exceptions.*;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.functions.FirebaseFunctionsException;
import android.os.SystemClock;
import java.util.*;

/** Session-bound state survives activity recreation. No Activity is stored here. */
public final class LiveState extends ViewModel {
    LiveClient client;
    Usage usage;
    GoodThings goods;
    SharedPreferences prefs;
    boolean busy, loading, waiting, failed, sync, reminders, automatic, locating, ending;
    String style = "", message = "", query = "";
    City chosen;
    CityLocator.Issue cityIssue;
    final Set<String> selected = new LinkedHashSet<>();
    final List<City> results = new ArrayList<>();
    enum Destination { FIRST_READING, HOME, WELCOME, AUTHENTICATED, CITY, REVIEW, TOPICS, SETUP }
    Destination destination;
    EditionThought current;
    private long presenceWindow = -1;
    private int presenceRequest;
    private String presenceCity;
    boolean joining, joined, joinFailed;
    Integer count;
    String reportTarget,reportKind,reportTitle;
    int reportVersion;
    long backgroundAt=-1;
    java.time.LocalDate drawVisit;
    void visit(long window){
        if(Visits.record(prefs,window))drawVisit=Visits.date(window);
    }
    void libraryChanged(){
        if(!busy){clear();goods.reset();}
    }
    PauseBook.Item writing;
    String draft, pausedDate;
    final Map<String,String> syncedSaves = new HashMap<>();
    private long lastCheck;
    String reportReason = "";
    boolean reported;
    private Runnable listener, presenceListener;
    private boolean dirty;
    private long requested = -1;
    private int generation;

    void bind(LiveClient transport) {
        if (client != null) return;
        client = transport;
        prefs = client.prefs;
        usage = new Usage((StatifyApp) client.app, prefs);
        goods = new GoodThings(client);
        restore();
    }

    void restore() {
        chosen = City.restore(prefs);
        automatic = prefs.getBoolean("automatic", false);
        if (!automatic) cityIssue = null;
        selected.clear();
        selected.addAll(new EditionBook(prefs).categories());
        sync = client.sync();
        style = client.thoughtStyle();
        reminders = client.notifications();
        results.clear();
        query = "";
        message = "";
    }

    void listen(Runnable callback, Runnable onPresence) {
        listener = callback;
        presenceListener = onPresence;
        if (dirty && listener != null) changed();
        if (presenceListener != null) presenceListener.run();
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
        lastCheck = 0;
        chooseReport(null);
        loading = waiting = failed = false;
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
                case RESOURCE_EXHAUSTED: message = FULL; break;
                case UNAUTHENTICATED: message = "Please sign in again to continue."; break;
                case PERMISSION_DENIED: message = "Unable to verify this app or account. Check your installation."; break;
                case FAILED_PRECONDITION: message = "This change isn’t available yet. Check your settings."; break;
                case INVALID_ARGUMENT: message = "Check your city and categories, then try again."; break;
                default: message = "The service is unavailable. Check your connection and retry.";
            }
        } else message = "Couldn’t connect. Check your internet connection and try again.";
        finish(null);
    }

    static final String FULL="Statify is full for now. Thank you for coming. Please try again another day.";
    private Map<String,Object> admitted;
    private String acceptedFor;
    boolean waitingForAdmission(){
        return (City.restore(prefs)==null||(!prefs.getBoolean(DeviceSync.TRUSTED,false)&&client.networkLibrary()))
                &&!client.uid().equals(acceptedFor);
    }
    private boolean admitted(Map<String,Object> reply){
        if("link-required".equals(reply.get("admission"))){
            prefs.edit().remove(DeviceSync.TRUSTED).apply();
            client.leaveUnapproved();
            message="Choose Restore from backup if you prepared a move. To add a phone, choose Link device and scan its code with a linked phone.";
            finish(null);return false;
        }
        if("full".equals(reply.get("admission"))){message=FULL;finish(null);return false;}
        try{
            if(!"admitted".equals(reply.get("admission")))throw new IllegalArgumentException();
            DeviceSync.status(prefs,reply);
            acceptedFor=client.uid();
            prefs.edit().putBoolean(DeviceSync.TRUSTED,true).apply();
            client.refreshOnFirstOpen();
            return true;
        }catch(IllegalArgumentException invalid){
            message="Couldn’t check your place. Please try again.";finish(null);return false;
        }
    }

    void signIn(Activity activity) { signIn(activity,null); }
    void signIn(Activity activity,LinkEnvelope link) { signIn(activity,link,false); }
    void restorePhone(Activity activity){signIn(activity,null,true);}
    private void signIn(Activity activity,LinkEnvelope link,boolean moving) {
        if (!Agreement.current(prefs) || busy) { if(link!=null)link.close(); return; }
        if (!client.configured()) {
            if(link!=null)link.close();
            message = "Google sign-in hasn’t been configured for this build.";
            changed();
            return;
        }
        begin();
        admitted=null;acceptedFor=null;
        Task<Map<String,Object>> access=moving?client.restorePhone(activity):link==null?client.signIn(activity):client.login(activity,link);
        access.onSuccessTask(reply->reply.containsKey("admission")?Tasks.forResult(reply):client.getProfile()).addOnCompleteListener(task -> {
            if(moving&&!task.isSuccessful()){
                message="Couldn’t restore. Check the account and saved transfer credential. If the connection dropped, try signing in normally. Otherwise prepare a new move on your old phone.";
                finish(null);return;
            }
            if(link!=null&&!task.isSuccessful()){
                message="Couldn’t link this phone. Scan a fresh code, approve it, then use the same Google account.";
                finish(null);return;
            }
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            if(!admitted(task.getResult()))return;
            if(City.restore(prefs)==null)admitted=task.getResult();
            restore();
            if(Boolean.TRUE.equals(task.getResult().get("writingRecovery"))&&activity instanceof MainActivity)
                ((MainActivity)activity).toast("Writing couldn’t be restored yet. Reconnect and reopen Saved. In Saved & sync, choose Writing & backup → Restore with a key.");
            finish(Destination.AUTHENTICATED);
        });
    }

    void loadProfile() {
        begin();
        Map<String,Object> cached=admitted;
        admitted=null;
        String user=client.uid();
        (cached==null?client.getProfile():Tasks.forResult(cached)).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            if(!client.active()||!user.equals(client.uid())){finish(null);return;}
            if(!admitted(task.getResult()))return;
            if(!usage.answered()||City.restore(prefs)!=null){admitted=task.getResult();finish(Destination.AUTHENTICATED);return;}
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
                boolean learning = Boolean.TRUE.equals(profile.get("learning")) && !prefs.getBoolean("withdrawing", false);
                style = profile.get("thoughtStyle") instanceof String ? (String)profile.get("thoughtStyle") : "";
                selected.clear();
                if ("categories".equals(profile.get("topicMode")) && profile.get("topics") instanceof List) {
                    for (Object item : (List<?>) profile.get("topics")) {
                        if (Arrays.asList(Edition.categories).contains(item) || ReaderCatalog.IDS.contains(item) || SpaceFacts.TOPIC.equals(item)) selected.add((String)item);
                    }
                }
                // Device permission and an FCM token never carry over between installations.
                reminders = client.notifications() && Boolean.TRUE.equals(profile.get("notifications"));
                client.register(chosen, reminders, sync, selected, style).addOnCompleteListener(registration -> {
                    if (!registration.isSuccessful()) { failure(registration.getException()); return; }
                    persist();
                    prefs.edit().putBoolean("learning", learning).apply();
                    if (client.history.removal().isEmpty())
                        client.history.restore(Boolean.TRUE.equals(profile.get("historyEnabled"))
                                ? profile.get("historyGrant") : null);
                    clear();
                    finish(Destination.HOME);
                });
            } catch (RuntimeException invalid) {
                message = "Couldn’t load your settings. Please try again.";
                finish(null);
            }
        });
    }

    // Only the approved directory ID is needed for registration. Resolve
    // duplicate names by location instead of a second, network-based search.
    void nearby(NearbyCity.Match match, boolean travelling) {
        if (busy || ending || !client.active()) return;
        if (travelling) {
            City previous = City.restore(prefs);
            if (previous == null || !prefs.getBoolean("automatic",false) || previous.id.equals(match.city.id)) return;
            if (!match.clear && match.alternative != null && previous.id.equals(match.alternative.id)) return;
            if (match.nearbyHub != null && previous.id.equals(match.nearbyHub.id)) return;
            restore();
            if (match.clear) {
                chosen = match.city;
                // Revoking alerts in Android settings must not block a city change.
                reminders = reminders && EditionMessagingService.permitted(client.app);
                save(true);
                return;
            }
        }
        automatic = true;
        query = "";
        results.clear();
        results.add(match.city);
        if (match.alternative != null) results.add(match.alternative);
        if (match.nearbyHub != null && (match.alternative == null || !match.nearbyHub.id.equals(match.alternative.id)))
            results.add(match.nearbyHub);
        message = "";
        finish(travelling ? Destination.REVIEW : null);
    }

    void search(String term, String country, boolean travelling) {
        if (travelling) restore();
        cityIssue = null;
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
        SharedPreferences.Editor edit = prefs.edit().putBoolean("automatic", automatic)
                .putBoolean("notifications", reminders).putBoolean("sync", sync)
                .putString("style", sync ? style : "")
                .remove("interests").putStringSet("categories", sync ? new LinkedHashSet<>(selected) : Collections.emptySet());
        if (previous != null && (!previous.id.equals(chosen.id) || !previous.zone.equals(chosen.zone)))
            new EditionBook(prefs).changeCity(edit);
        cityIssue = null;
        chosen.write(edit);
        edit.apply();
    }

    void save() { save(false); }

    private void save(boolean moved) {
        if (chosen == null || busy) return;
        boolean firstSetup = !moved && City.restore(prefs) == null;
        begin();
        client.register(chosen, reminders, sync, selected, style).onSuccessTask(response -> {
            persist();
            return prefs.getBoolean("withdrawing", false) ? client.withdrawLearning() : Tasks.forResult(response);
        }).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Exception e = task.getException();
                if (City.restore(prefs) == null && e instanceof FirebaseFunctionsException &&
                        ((FirebaseFunctionsException)e).getCode() == FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED) {
                    message = FULL;
                    finish(null);
                } else failure(e);
                return;
            }
            clear();
            restore();
            if (moved) message = "Your editions now follow " + chosen.display() + ". To change it, open Your city in Settings.";
            finish(firstSetup ? Destination.FIRST_READING : Destination.HOME);
        });
    }

    void withdrawLearning() {
        begin();
        client.withdrawLearning().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            message = "Past learned preferences removed.";
            finish(null);
        });
    }

    boolean listFailed;
    private int bookmarkRequest;

    // Keep device-only saves usable while remote history loads.
    void refreshBookmarks() {
        int request = ++bookmarkRequest;
        String user = client.uid();
        listFailed = false;
        client.history("list").addOnCompleteListener(task -> {
            if (request != bookmarkRequest || !client.active() || !user.equals(client.uid())) return;
            listFailed = !task.isSuccessful();
            if(listFailed)DeviceSync.failure(prefs,task.getException());
            if (!listFailed) {
                syncedSaves.clear();
                syncedSaves.putAll(client.history.deviceBookmarks(task.getResult().get("days")));
            }
            changed();
        });
    }

    void history(String op) {
        if (busy) return;
        begin();
        bookmarkRequest++;
        listFailed = false;
        client.history(op).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { failure(task.getException()); return; }
            syncedSaves.clear();
            syncedSaves.putAll(client.history.deviceBookmarks(task.getResult().get("days")));
            if (op.equals("disable")) message = "Cloud history is off. Your device saves are unchanged.";
            if (op.equals("clear")) message = "Cloud history cleared. New pauses can still sync.";
            finish(null);
        });
    }

    void end(Activity activity,boolean delete){
        end(activity,delete,false);
    }

    void end(Activity activity,boolean delete,boolean acknowledgedRemoteRemoval){
        end(activity,delete,acknowledgedRemoteRemoval,false);
    }
    void moveOut(Activity activity){end(activity,false,false,true);}
    private void end(Activity activity,boolean delete,boolean acknowledgedRemoteRemoval,boolean moving){
        if (busy) return;
        // Starting teardown invalidates ordinary sync callbacks. Leave this session
        // intact until every pending mutation has an acknowledged cloud copy.
        if(!delete&&client.unsynced()){
            client.saved.connect();
            client.writingBackup.refresh();
            message="You’re still signed in. Some changes are only on this phone. Check Saved & sync, then sign out after syncing.";
            changed();
            return;
        }
        if(moving&&(!client.restoreAccount()||!client.moveReady())){
            message="You’re still signed in. Check Saved & sync and finish uploading before moving.";
            changed();return;
        }
        boolean leaveCloud=acknowledgedRemoteRemoval&&client.saved.removing()&&DeviceSync.blocked(prefs);
        usage.stop();
        if ((!delete&&prefs.getBoolean(DeviceSync.REMOVED,false))||!client.restoreAccount()) {
            if(moving){message="Sign in again before moving.";changed();return;}
            if (delete) {
                // Signing in with a new credential could create an account before agreement.
                message = "Your session has expired. Nothing was deleted. Verify deletion by email using your original Google account.";
                changed();
            } else {
                client.signOutLocally();
                finishExit("Signed out on this phone. Cloud data is unchanged. Reminders may still arrive.");
            }
            return;
        }
        client.ending = ending = true;
        StatifyWidgets.redact(client.app);
        begin();
        bookmarkRequest++;
        // A deletion request retires consent on the server in the same transaction.
        Task<Map<String,Object>> cleanup = !delete && prefs.getBoolean("withdrawing", false)
                ? client.withdrawLearning() : Tasks.forResult(LiveClient.EMPTY);
        cleanup.onSuccessTask(done -> !delete && !client.history.removal().isEmpty()
                        ? client.history(client.history.removal()) : Tasks.forResult(done))
                .onSuccessTask(done -> delete||leaveCloud ? Tasks.forResult(done) : client.saved.beforeSignOut())
                .onSuccessTask(done -> delete ? client.deleteAccount(activity) : moving ? client.moveOut(activity) : client.signOut())
                .addOnCompleteListener(task -> {
                    client.ending = ending = false;
                    StatifyWidgets.refresh(client.app);
                    if(moving&&!task.isSuccessful()){
                        message="Move not confirmed. Check Saved & sync, then save a new transfer credential and try again.";
                        finish(null);return;
                    }
                    if(moving){finishExit("On your new phone, choose Restore from backup. Signing back in here cancels the transfer.");return;}
                    if(!task.isSuccessful()&&!delete&&prefs.getBoolean(DeviceSync.REMOVED,false)){
                        message="This phone can’t sync. Sign out again to clear only this phone.";finish(null);return;
                    }
                    if (!task.isSuccessful()) { failure(task.getException()); return; }
                    finishExit(delete ? "Account deletion requested. You’re signed out and local history is cleared." : "");
                });
    }

    private void clearPresence() {
        presenceWindow = -1;
        presenceCity = null;
        presenceRequest++;
        joined = joining = joinFailed = false;
        count = null;
    }

    private void finishExit(String notice) {
        admitted=null;acceptedFor=null;
        clearPresence();
        clear();
        syncedSaves.clear();
        listFailed = false;
        writing = null;
        draft = pausedDate = null;
        goods.clearSession();
        restore();
        message = notice;
        finish(Destination.WELCOME);
    }

    private boolean valid(EditionThought item, City city, long window) {
        return item.window == window && item.matches(city) && item.expiresMs > System.currentTimeMillis();
    }

    boolean needsRefresh(long window) {
        City city = City.restore(prefs);
        return current != null && !valid(current, city, window);
    }

    void returning() {
        // Check again on a later foreground visit. No background polls or new alarms.
        if (!busy && !loading && (failed || current == null) && lastCheck != 0 &&
                SystemClock.elapsedRealtime() - lastCheck >= (failed ? 60000L : 600000L)) retry();
    }

    private boolean sameWindow(City origin, long window) {
        City city = City.restore(prefs);
        return origin != null && city != null && origin.id.equals(city.id) && origin.zone.equals(city.zone)
                && EditionThought.now(java.time.ZoneId.of(city.zone)) == window;
    }

    private boolean claimEdition(EditionThought issued) {
        return ThoughtLibrary.accepts(client.app,issued) && !ThoughtLibrary.repeatsPrevious(client,issued)
                && VisibleThought.claimIssued(client,issued);
    }

    EditionThought get(long window) {
        if (!client.active()) return null;
        if (needsRefresh(window) || (requested != -1 && requested != window)) clear();
        if (requested == window || busy) return current;
        requested = window;
        if (current == null) current = EditionThought.cached(prefs, window);
        if (current != null && !claimEdition(current)) {
            prefs.edit().remove(EditionThought.CACHE + window).apply();
            current = null;
        }
        if (VisibleThought.local(prefs,window)) {
            prefs.edit().remove(EditionThought.CACHE + window).apply();
            current = null;
            return null;
        }
        loading = true;
        failed = false;
        int request = ++generation;
        String owner = client.uid();
        City origin = City.restore(prefs);
        // Give a fast response a chance before showing the first thought. Once visible,
        // the local thought stays on this device for the rest of the window.
        waiting = current == null;
        if (waiting) new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (request == generation && waiting && client.active() && owner.equals(client.uid())) {
                if (!sameWindow(origin,window)) clear();
                else waiting = false;
                changed();
            }
        }, 900);
        client.currentEdition().addOnCompleteListener(task -> {
            if (request != generation || !client.active() || !owner.equals(client.uid())) return;
            // A new-window alert can arrive while Today is stopped and its boundary
            // timer is paused. Recheck the clock before mutating the pin or rotation.
            if (!sameWindow(origin,window)) {
                clear();
                changed();
                return;
            }
            loading = waiting = false;
            lastCheck = SystemClock.elapsedRealtime();
            if (VisibleThought.local(prefs,window)) return;
            if (!task.isSuccessful()) failed = true;
            else {
                try {
                    EditionResult result = new EditionResult(task.getResult(), City.restore(prefs), window);
                    EditionThought received = result.thought;
                    if (received != null && (current == null || current.thought.equals(received.thought))
                            && claimEdition(received)) {
                        current = received;
                        current.cache(prefs);
                        ThoughtLibrary.record(client.app,prefs,window,current.thoughtId);
                    } else if (current == null || received != null) {
                        // A cached, formerly issued thought now disagrees with the service.
                        // Keep its visible line, but retire every server-backed control.
                        if (current != null)
                            VisibleThought.claim(prefs,window,current.thoughtId,VisibleThought.Source.LOCAL);
                        current = null;
                        chooseReport(null);
                        prefs.edit().remove(EditionThought.CACHE + window).apply();
                    }
                } catch (org.json.JSONException | RuntimeException invalid) {
                    failed = true;
                }
            }
            changed();
        });
        return current;
    }

    static Integer visibleCount(Object value) {
        if (!(value instanceof Number)) return null;
        double n = ((Number)value).doubleValue();
        return n >= 3 && n <= Integer.MAX_VALUE && Math.rint(n) == n ? (int)n : null;
    }

    // The service uses an expiring account marker to deduplicate different devices.
    // A failed foreground attempt may retry on the next open. There is no offline queue.
    void countOpening(long window,boolean returning) {
        if (!Agreement.current(prefs) || !client.active() || busy || !usage.answered()) return;
        City origin = City.restore(prefs);
        if (!sameWindow(origin,window)) return;
        if (presenceWindow != window || !origin.id.equals(presenceCity)) {
            clearPresence();
            presenceWindow = window;
            presenceCity = origin.id;
        }
        if (joining || joined || (joinFailed && !returning)) return;
        int request = ++presenceRequest;
        String owner = client.uid();
        joining = true;
        joinFailed = false;
        client.pausePresence(true,window).addOnCompleteListener(task -> {
            if (request != presenceRequest || !client.active() || !owner.equals(client.uid())) return;
            joining = false;
            if (!sameWindow(origin,window) || !Agreement.current(prefs)) {
                joined = false;
                count = null;
                if (presenceListener != null) presenceListener.run();
                return;
            }
            Map<String,Object> result = task.isSuccessful() ? task.getResult() : null;
            count = visibleCount(result == null ? null : result.get("count"));
            joined = result != null && result.containsKey("count") &&
                    (result.get("count")==null || org.json.JSONObject.NULL.equals(result.get("count")) || count != null);
            joinFailed = !joined;
            if (presenceListener != null) presenceListener.run();
        });
    }

    void chooseReport(EditionThought target) {
        chooseReport("thought",target==null?null:target.thoughtId,target==null?null:target.thought);
    }

    void chooseReport(String kind,String id,String title) {
        reportKind=kind; reportTarget=id; reportTitle=title;
        reportVersion=OnlineLibrary.version();
        reportReason="";reported=false;
    }

    void report() {
        if (busy || reported || reportTarget == null || reportReason.isEmpty()) return;
        String key=reportKind+":"+reportTarget;
        begin();
        client.reportEdition(reportKind,reportTarget,reportVersion,reportReason).addOnCompleteListener(task -> {
            if (task.isSuccessful() && Boolean.TRUE.equals(task.getResult().get("accepted"))) {
                if(Boolean.TRUE.equals(task.getResult().get("hidden")))OnlineLibrary.hold(client.app,key);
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

    void refresh() {
        if (!busy && !loading) requested = -1;
    }

    void retry() {
        if (busy || loading) return;
        refresh();
        changed();
    }
}
