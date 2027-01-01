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
import java.io.File;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** One Google account per installation. No callable accepts a client-supplied UID. */
class LiveClient {
    static final Map<String,Object> EMPTY = Collections.emptyMap();
    static final String STORE = "statify-account";
    final Context app;
    final SharedPreferences prefs;
    private final ProfilePhoto avatar = new ProfilePhoto();
    private FirebaseAuth auth;
    private FirebaseFunctions functions;
    private Task<?> tail = Tasks.forResult(null);
    private boolean historySending;
    volatile boolean ending;
    private boolean registrationPending;
    // A destroyed Activity may return in this process. The bundle gets a random
    // handle only. Never put the words, the item, or an Activity in saved state.
    private String resumeKey, resumeReader, resumeText;
    private PauseBook.Item resumeItem;

    String holdWriting(PauseBook.Item item, String draft) {
        forgetWriting();
        if (item == null || !active()) return null;
        resumeReader = uid();
        resumeItem = item;
        resumeText = draft;
        resumeKey = UUID.randomUUID().toString();
        return resumeKey;
    }

    void takeWriting(String key, LiveState state) {
        if (key == null || !key.equals(resumeKey)) return;
        if (active() && uid().equals(resumeReader) && state.writing == null) {
            state.writing = resumeItem;
            state.draft = resumeText;
        }
        forgetWriting();
    }

    void forgetWriting() {
        resumeKey = resumeReader = resumeText = null;
        resumeItem = null;
    }
    final PauseHistory history;
    final SavedSync saved;

    Task<Map<String,Object>> savedRequest(int token, Map<String,Object> body) {
        return submit(() -> saved.accepts(token,body) ? call(StatifyEndpoint.PAUSE_HISTORY,DeviceSync.request(app,uid(),body))
                : failure("Session changed."));
    }
    final WritingBackup writingBackup;
    Task<Map<String,Object>> backupRequest(String reader,String session,Map<String,Object> data){
        String generation=prefs.getString("writing.generation","");
        return submit(()->{
            boolean put="backupPut".equals(data.get("op"));
            if(!reader.equals(uid())||!Agreement.current(prefs)||!session.equals(prefs.getString("writing.session",null)))
                return failure("Session changed.");
            // The first read or encryption may have finished while a prior call held the queue.
            if(put&&!prefs.getBoolean(DeviceSync.WRITING,false))return Tasks.forException(new WritingBackup.Paused());
            if(put&&DeviceSync.blocked(prefs))return failure("Device sync paused.");
            if(put&&!generation.equals(prefs.getString("writing.generation","")))return failure("Writing changed.");
            return call(StatifyEndpoint.PAUSE_HISTORY,DeviceSync.request(app,uid(),data));
        });
    }

    static LiveClient get(Context context) {
        return ((StatifyApp) context.getApplicationContext()).client();
    }

    LiveClient(StatifyApp context) {
        app = context;
        prefs = app.getSharedPreferences(STORE, Context.MODE_PRIVATE);
        history = new PauseHistory(prefs);
        saved = new SavedSync(this);
        writingBackup=new WritingBackup(this);
    }

    boolean networkLibrary(){return configured();}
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
    // No Firebase callable, location, profile, authorization or reader identifier.
    java.time.LocalDate cardDate(java.time.LocalDate date) { return DailyCard.preview(date); }

    Task<GoodThing> goodThing(java.time.LocalDate date) {
        com.google.android.gms.tasks.TaskCompletionSource<GoodThing> answer =
                new com.google.android.gms.tasks.TaskCompletionSource<>();
        new Thread(() -> {
            try { answer.setResult(GoodThing.read(GoodThing.download(),date)); }
            catch (java.io.IOException | RuntimeException unavailable) { answer.setResult(null); }
        }, "Statify daily card").start();
        return answer.getTask();
    }

    boolean notifications() { return active() && prefs.getBoolean("notifications", false); }
    boolean learning() { return active() && prefs.getBoolean("learning", false); }
    boolean sync() { return active() && prefs.getBoolean("sync", false); }
    String thoughtStyle() { return sync() ? prefs.getString("style", "") : ""; }
    long createdAt(){
        FirebaseUser user=auth==null?null:auth.getCurrentUser();
        return user==null||user.getMetadata()==null?0:user.getMetadata().getCreationTimestamp();
    }
    String name() {
        FirebaseUser user = auth == null ? null : auth.getCurrentUser();
        String display = user == null ? null : user.getDisplayName();
        return display == null || display.trim().isEmpty() ? "Your account" : display.trim();
    }

    Task<android.graphics.Bitmap> profilePhoto() {
        FirebaseUser user = auth == null ? null : auth.getCurrentUser();
        if (user == null || !Agreement.current(prefs) || !active() || !user.getUid().equals(uid())) {
            avatar.clear();
            return Tasks.forResult(null);
        }
        // Prefer the linked Google identity. Do not fetch arbitrary profile URLs.
        for (com.google.firebase.auth.UserInfo profile : user.getProviderData()) {
            if (GoogleAuthProvider.PROVIDER_ID.equals(profile.getProviderId())) {
                android.net.Uri uri = profile.getPhotoUrl();
                if (uri == null) uri = user.getPhotoUrl();
                return avatar.get(user.getUid(),ProfilePhoto.trusted(uri == null ? null : uri.toString()));
            }
        }
        avatar.clear();
        return Tasks.forResult(null);
    }

    private void initialize() {
        if (functions != null) return;
        if (!configured() || FirebaseApp.initializeApp(app) == null)
            throw new IllegalStateException("Google sign-in is unavailable in this build.");
        CheckProvider.install();
        auth = FirebaseAuth.getInstance();
        auth.addAuthStateListener(current -> {
            if (active()) StatifyWidgets.refresh(app);
            else StatifyWidgets.redact(app);
        });
        functions = FirebaseFunctions.getInstance();
    }

    // After a refusal this runs only for a confirmed sign-out or delete. A stale
    // credential is not authorization to erase the local reader or their writing.
    boolean restoreAccount() {
        if (active()) return true;
        if (!configured() || !Agreement.existing(prefs)) return false;
        try { initialize(); } catch (IllegalStateException unavailable) { return false; }
        if (active()) return true;
        auth.signOut();
        return false;
    }

    // A widget update can start this process. Restore locally, but leave token
    // registration to the first foreground launch, once per process.
    void restoreAtStartup() {
        if (!Agreement.current(prefs) || !configured()) return;
        if (Agreement.existing(prefs)) registrationPending = restoreAccount() && notifications();
        else clearNoticesAndShares();
    }

    void refreshOnFirstOpen() {
        if (!registrationPending || !prefs.getBoolean(DeviceSync.TRUSTED,false)) return;
        registrationPending = false;
        refreshToken();
    }

    void resume() {
        restoreAtStartup();
        refreshOnFirstOpen();
    }

    // Authentication establishes the cloud identity. Reader access is granted only
    // after the server has admitted this installation. Never stage a foreign account.
    Task<Map<String,Object>> authenticate(Activity activity) {
        if (!Agreement.current(prefs) || !configured()) return failure("Sign in unavailable.");
        return GoogleLogin.choose(activity).onSuccessTask(credential -> {
            initialize();
            return FirebaseAppCheck.getInstance().getAppCheckToken(false)
                    .onSuccessTask(token -> auth.signInWithCredential(credential))
                    .onSuccessTask(login -> Tasks.forResult(EMPTY));
        });
    }
    void leaveUnapproved(){
        if(auth!=null)auth.signOut();
    }
    Task<Map<String,Object>> signIn(Activity activity) {
        return login(activity,null);
    }
    Task<Map<String,Object>> login(Activity activity,LinkEnvelope link) {
        return login(activity,link,false);
    }
    Task<String> chooseTransfer(Activity activity,String user){return PhoneMove.choose(activity,user);}
    Task<Void> saveTransfer(Activity activity,String user,String secret){return PhoneMove.save(activity,user,secret);}
    Task<Map<String,Object>> restorePhone(Activity activity){
        if(Agreement.existing(prefs)||!prefs.getBoolean(DeviceSync.SAVES,false)||!prefs.getBoolean(DeviceSync.WRITING,false))
            return failure("Enable sync before restoring.");
        return login(activity,null,true);
    }
    private Task<Map<String,Object>> login(Activity activity,LinkEnvelope link,boolean moving) {
        if(!Agreement.current(prefs)||ending||!configured())return failure("Sign in unavailable.");
        Task<Map<String,Object>> flow=authenticate(activity).onSuccessTask(done->{
            final String user=uid();
            if(!Agreement.current(prefs)||ending||user.isEmpty()||(Agreement.existing(prefs)&&!active()))
                return failure("Sign in again.");
            Task<String> handoff;
            if(moving)handoff=chooseTransfer(activity,user).onSuccessTask(secret->PhoneMove.restore(this,user,secret));
            else if(link==null)handoff=Tasks.forResult("");
            else {
                if(link.expired())return failure("Expired link.");
                Map<String,Object> body=new HashMap<>();
                body.put("op","linkClaim");
                body.put("challenge",link.challenge());
                handoff=call(StatifyEndpoint.PAUSE_HISTORY,DeviceSync.request(app,user,body))
                        .onSuccessTask(reply->Tasks.call(PhoneLink.IO,()->link.open(user,(String)reply.get("box"))));
            }
            return handoff.onSuccessTask(key->{
                if(!user.equals(uid())||ending||!Agreement.current(prefs))return failure("Session changed.");
                return profileFor(user).onSuccessTask(reply->{
                    if(!user.equals(uid())||ending||!Agreement.current(prefs))return failure("Session changed.");
                    if("link-required".equals(reply.get("admission"))){
                        new WritingReturn(app,user).forget();
                        leaveUnapproved();
                        return Tasks.forResult(reply);
                    }
                    if(!"full".equals(reply.get("admission"))&&(!"admitted".equals(reply.get("admission"))||
                            !Boolean.TRUE.equals(reply.get("linked"))||!Boolean.TRUE.equals(reply.get("deviceAllowed"))))
                        return failure("Check the device link.");
                    return completeGoogleSignIn().onSuccessTask(done2->{
                        if(!user.equals(uid())||!active()||ending||!Agreement.current(prefs))return failure("Session changed.");
                        if(!"admitted".equals(reply.get("admission")))return Tasks.forResult(reply);
                        DeviceSync.status(prefs,reply);
                        if(DeviceSync.blocked(prefs))return failure("Check the device link.");
                        WritingReturn returning=new WritingReturn(app,user);
                        if(!"enabled".equals(reply.get("writing"))||!DeviceSync.active(prefs,DeviceSync.WRITING)){
                            if("disabled".equals(reply.get("writing"))||"new".equals(reply.get("writing")))returning.forget();
                            return Tasks.forResult(reply);
                        }
                        if(WritingBackup.enabled(prefs))return Tasks.forResult(reply);
                        String recovery=link==null&&!moving?returning.read():key;
                        if(recovery.isEmpty())return Tasks.forResult(reply);
                        // Keep a completed link recoverable even if the first download is interrupted.
                        if(link!=null){
                            try{returning.save(recovery);}catch(Exception unavailable){ /* still try the live handoff */ }
                        }
                        return restoreLink(user,recovery,reply,true);
                    });
                });
            });
        });
        flow.addOnCompleteListener(done->{
            if(link!=null)link.close();
            if(!done.isSuccessful()&&!active())leaveUnapproved();
        });
        return flow;
    }

    // A transient read failure must not silently discard a completed handoff.
    // Try once more in memory. Never replace a conflicting local key.
    private Task<Map<String,Object>> restoreLink(String user,String key,Map<String,Object> reply,boolean retry){
        com.google.android.gms.tasks.TaskCompletionSource<Map<String,Object>> result=
                new com.google.android.gms.tasks.TaskCompletionSource<>();
        writingBackup.run("linked",key,message->{
            if(!user.equals(uid())||!active()||ending||!Agreement.current(prefs)){
                result.trySetException(new IllegalStateException());return;
            }
            if(writingBackup.keyAvailable()||!prefs.getBoolean(DeviceSync.WRITING,false)){
                result.trySetResult(reply);return;
            }
            if(retry&&!DeviceSync.blocked(prefs)&&!WritingBackup.enabled(prefs)){
                restoreLink(user,key,reply,false).addOnCompleteListener(next->{
                    if(next.isSuccessful())result.trySetResult(next.getResult());
                    else result.trySetException(new IllegalStateException());
                });
                return;
            }
            Map<String,Object> recovery=new HashMap<>(reply);
            recovery.put("writingRecovery",true);
            result.trySetResult(recovery);
        });
        return result.getTask();
    }

    Task<Map<String,Object>> completeGoogleSignIn() {
        if (!Agreement.current(prefs) || uid().isEmpty() || (Agreement.existing(prefs) && !active())) {
            if (auth != null) auth.signOut();
            return Tasks.forException(new com.google.firebase.auth.FirebaseAuthException(
                    "ERROR_USER_MISMATCH", "Use the Google account you signed in with."));
        }
        if (!Agreement.existing(prefs)) {
            // Carry only the pre-sign-in decision into the newly created local account.
            long acceptedAt = prefs.getLong(Agreement.DATE_KEY, 0);
            boolean saves=prefs.getBoolean(DeviceSync.SAVES,false), writing=prefs.getBoolean(DeviceSync.WRITING,false);
            clearReader(prefs.edit().clear().putString("uid", uid())
                    .putInt(Agreement.VERSION_KEY, Agreement.VERSION)
                    .putLong(Agreement.DATE_KEY, acceptedAt)
                    .putBoolean(DeviceSync.SAVES,saves).putBoolean(DeviceSync.WRITING,writing));
        } else if (notifications()) {
            refreshToken();
        }
        return Tasks.forResult(EMPTY);
    }

    void signOutLocally() {
        // Only reached after explicit sign-out confirmation when no matching
        // account can authorize unregisterDevice. Never claim remote deletion.
        String local=prefs.getString("uid","");
        if(!local.isEmpty())new WritingReturn(app,local).forget();
        clearReader();
        if (auth != null) auth.signOut();
    }

    interface Operation { Task<Map<String,Object>> run(); }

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

    static HttpsCallableReference configureTimeout(StatifyEndpoint endpoint, HttpsCallableReference target) {
        // Functions 23.0.1 withTimeout() copies the callable name and loses a custom
        // URL. Each request gets a fresh reference, so set the timeout in place.
        target.setTimeout(endpoint == StatifyEndpoint.PAUSE_PRESENCE ? 10 : 120, TimeUnit.SECONDS);
        return target;
    }

    Task<Map<String,Object>> call(StatifyEndpoint endpoint, Map<String,Object> body) {
        HttpsCallableReference target = configureTimeout(endpoint, functions.getHttpsCallableFromUrl(endpoint.url));
        return target.call(body)
                .onSuccessTask(result -> {
                    if (!(result.getData() instanceof Map)) return failure("Invalid response.");
                    Map<String,Object> parsed = new HashMap<>();
                    for (Map.Entry<?,?> field : ((Map<?,?>) result.getData()).entrySet()) {
                        if (field.getKey() instanceof String) parsed.put((String) field.getKey(), field.getValue());
                    }
                    return Tasks.forResult(parsed);
                });
    }

    Task<Map<String,Object>> readerDay(String day){
        return submit(()->call(StatifyEndpoint.CURRENT_EDITION,Collections.singletonMap("readerDay",day)));
    }
    Task<Map<String,Object>> readerReport(String id){
        return submit(()->call(StatifyEndpoint.REPORT_EDITION,Collections.singletonMap("readerReport",id)));
    }

    Task<Map<String,Object>> spaceCalendar(String day) {
        return submit(() -> call(StatifyEndpoint.CURRENT_EDITION, Collections.singletonMap("spaceDays",day)));
    }

    Task<Map<String,Object>> reportSpace(String id) {
        return submit(() -> call(StatifyEndpoint.REPORT_EDITION, Collections.singletonMap("spaceFact",id)));
    }

    Task<Map<String,Object>> getProfile() {
        return submit(()->profileFor(uid()));
    }
    private Task<Map<String,Object>> profileFor(String user){
        Map<String,Object> request=new HashMap<>();
        request.put("admission",true);
        request.put("linkVersion",1);
        return call(StatifyEndpoint.GET_PROFILE,DeviceSync.request(app,user,request));
    }

    Task<Map<String,Object>> devices(Activity activity,String op,String target) {
        String user=uid();
        Map<String,Object> request=new HashMap<>();
        request.put("op",op);
        if(target!=null)request.put("target",target);
        Operation operation=()->Agreement.current(prefs)&&user.equals(uid())&&!ending
                ?call(StatifyEndpoint.PAUSE_HISTORY,DeviceSync.request(app,uid(),request)):failure("Session changed.");
        if("syncDevices".equals(op))return submit(operation);
        if(!"syncRemove".equals(op))return failure("Unknown operation.");
        return verifiedChange(activity,user,operation);
    }
    Task<Map<String,Object>> offer(Activity activity,String user,String challenge,String box,String revision,boolean writing){
        if(!active()||!user.equals(uid())||ending||DeviceSync.blocked(prefs))return failure("Link unavailable.");
        return verifiedChange(activity,user,()->{
            if(!user.equals(uid())||!Agreement.current(prefs)||ending||DeviceSync.blocked(prefs)
                    ||writing!=DeviceSync.active(prefs,DeviceSync.WRITING)
                    ||(writing&&(!revision.equals(prefs.getString(WritingBackup.REV,""))||
                       writingBackup.pending()||!writingBackup.keyAvailable())))
                return failure("Retry linking.");
            Map<String,Object> request=new HashMap<>();
            request.put("revision",revision);request.put("op","linkOffer");request.put("challenge",challenge);request.put("box",box);
            return call(StatifyEndpoint.PAUSE_HISTORY,DeviceSync.request(app,user,request));
        });
    }
    Task<Map<String,Object>> verifiedChange(Activity activity,String user,Operation operation){
        return GoogleLogin.choose(activity).onSuccessTask(credential -> submit(() -> {
            FirebaseUser signedIn=auth.getCurrentUser();
            if(signedIn==null||!user.equals(uid()))return failure("Sign in again.");
            return signedIn.reauthenticate(credential)
                    .onSuccessTask(done->signedIn.getIdToken(true)).onSuccessTask(token->operation.run());
        }));
    }

    Task<Map<String,Object>> search(String text, String country) {
        Map<String,Object> query = new HashMap<>();
        query.put("query", text);
        if (!country.isEmpty()) query.put("country", country);
        return submit(() -> call(StatifyEndpoint.SEARCH_CITIES, query));
    }

    static Map<String,Object> preferences(boolean sync, Set<String> topics, String style) {
        Map<String,Object> body = new HashMap<>();
        body.put("sync", sync);
        body.put("topicMode", "categories");
        if (sync) {
            List<String> selected = new ArrayList<>();
            for (String slug : Edition.categories) if (topics.contains(slug)) selected.add(slug);
            if (topics.contains(SpaceFacts.TOPIC)) selected.add(SpaceFacts.TOPIC);
            for(String key:ReaderCatalog.IDS)if(topics.contains(key))selected.add(key);
            body.put("topics", selected);
            if (!style.isEmpty()) body.put("thoughtStyle", style);
        }
        return body;
    }

    Task<Map<String,Object>> register(City city, boolean reminders, boolean sync,
                                       Set<String> topics, String style) {
        // Only a calendar response from a capable server permits the new topic on the wire.
        Set<String> supported=new LinkedHashSet<>(topics);
        if(!prefs.getBoolean(SpaceFacts.OPEN,false)) supported.remove(SpaceFacts.TOPIC);
        Map<String,Object> request = preferences(sync, supported, style);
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
                return call(StatifyEndpoint.REGISTER_DEVICE, DeviceSync.request(app,uid(),body));
            });
        } else result = call(StatifyEndpoint.REGISTER_DEVICE, DeviceSync.request(app,uid(),body));
        return result.onSuccessTask(reply -> {
            prefs.edit().putBoolean("notifications", reminders).apply();
            return previouslyEnabled && !reminders ? dropToken(reply) : Tasks.forResult(reply);
        });
    }

    Task<Map<String,Object>> updatePreferences(boolean enabled, Set<String> topics, String style) {
        Set<String> supported=new LinkedHashSet<>(topics);
        if(!prefs.getBoolean(SpaceFacts.OPEN,false))supported.remove(SpaceFacts.TOPIC);
        Map<String,Object> body = preferences(enabled, supported, style);
        return submit(() -> call(StatifyEndpoint.UPDATE_PREFERENCES, body));
    }

    void refreshToken() {
        if (!Agreement.current(prefs) || !notifications()) return;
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

    Task<Map<String,Object>> pausePresence(boolean join, long window) {
        if (!Agreement.current(prefs)) return failure("Shared count unavailable.");
        // Never queue a request behind a slow edition fetch,
        // persist it with history or replay it on reconnect.
        City city = City.restore(prefs);
        if (!active() || city == null || EditionThought.now(java.time.ZoneId.of(city.zone)) != window)
            return failure("Edition changed.");
        Map<String,Object> body = new HashMap<>();
        body.put("join",join);
        body.put("editionId",Edition.id(window));
        return call(StatifyEndpoint.PAUSE_PRESENCE,body);
    }

    Task<Map<String,Object>> reportEdition(String kind,String itemId,int version,String reason) {
        Map<String,Object> report = new HashMap<>();
        report.put("kind",kind);
        report.put("itemId",itemId);
        report.put("contentVersion",version);
        report.put("appVersion",BuildConfig.VERSION_NAME);
        report.put("reason", reason);
        return submit(() -> call(StatifyEndpoint.REPORT_EDITION, report));
    }

    Task<Map<String,Object>> history(String op) {
        boolean destructive = op.equals("disable") || op.equals("clear");
        if (destructive) history.stop(op);
        else if (!history.removal().isEmpty()) return failure("Finish removing history first.");
        String owner=uid();
        Map<String,Object> request=Collections.singletonMap("op",op);
        return submit(() -> call(StatifyEndpoint.PAUSE_HISTORY, DeviceSync.request(app,owner,request)).onSuccessTask(result -> {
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
        City city = City.restore(prefs);
        if (city == null) return;
        long now = EditionThought.now(java.time.ZoneId.of(city.zone));
        if (Edition.id(now).equals(edition) && VisibleThought.local(prefs,now)) return;
        history.queue(edition, action);
        flushHistory();
    }

    private void flushHistory() {
        if (!active() || historySending || DeviceSync.blocked(prefs)) return;
        Map<String,Object> body = history.next();
        if (body == null) return;
        String user = uid();
        historySending = true;
        submit(() -> user.equals(uid())&&history.grant().equals(body.get("grant")) ? call(StatifyEndpoint.PAUSE_HISTORY, DeviceSync.request(app,user,body))
                : failure("History changed.")).addOnCompleteListener(task -> {
            historySending = false;
            if (!active() || !user.equals(uid()) || !history.grant().equals(body.get("grant"))) return;
            if (task.isSuccessful()) {
                Map<String,Object> result = task.getResult();
                if (Boolean.FALSE.equals(result.get("enabled"))) { history.restore(null); return; }
                if (!Boolean.TRUE.equals(result.get("accepted")) || !history.grant().equals(result.get("grant"))) return;
            } else {
                DeviceSync.failure(prefs,task.getException());
                if(DeviceSync.blocked(prefs)||!EventError.permanent(task.getException()))return;
            }
            history.acknowledge(body);
            flushHistory();
        });
    }

    // Preserve withdrawal for people who enabled the previous activity model.
    // This client never enables it or uploads old queued actions.
    Task<Map<String,Object>> withdrawLearning() {
        prefs.edit().remove("learning").putBoolean("withdrawing",true).apply();
        return submit(() -> call(StatifyEndpoint.SET_TRAINING_CONSENT, Collections.singletonMap("enabled",false))
                .onSuccessTask(result -> {
                    prefs.edit().remove("withdrawing").apply();
                    return Tasks.forResult(result);
                }));
    }

    void flush() {
        if (!active()) return;
        if (prefs.contains("pending")) {
            SharedPreferences.Editor clear = prefs.edit().remove("pending");
            for (String key : prefs.getAll().keySet())
                if (key.startsWith("shown.") || key.startsWith("queued.")) clear.remove(key);
            clear.apply();
        }
        flushHistory();
        if (saved.removing() || saved.pending()) saved.refresh();
        if (prefs.getBoolean("withdrawing", false)) withdrawLearning();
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

    boolean unsynced(){
        return active()&&Agreement.current(prefs)&&(saved.needsUpload()||writingBackup.needsUpload());
    }

    boolean moveReady(){
        return active()&&Agreement.current(prefs)&&!DeviceSync.blocked(prefs)&&!unsynced()
                &&!saved.loading()&&!saved.removing()&&!saved.hasLocalOnly()
                &&(saved.enabled()||new SavedShelf(this).existing().isEmpty())
                &&!writingBackup.waiting()&&!writingBackup.needsKey()
                &&(DeviceSync.active(prefs,DeviceSync.WRITING)&&writingBackup.keyAvailable()
                   ||!WritingBackup.enabled(prefs)&&!new PauseBook(prefs).hasWriting());
    }
    Task<Map<String,Object>> moveOut(Activity activity){
        if(!moveReady())return failure("Finish syncing first.");
        String reader=uid();
        return verifiedChange(activity,reader,()->{
            if(!reader.equals(uid())||!moveReady())return failure("Session changed.");
            final PhoneMove.Offer offer;
            try{
                boolean writing=writingBackup.keyAvailable();
                offer=new PhoneMove.Offer(reader,writing?prefs.getString(WritingBackup.REV,""):"",
                    writing?writingBackup.recoveryKey():"");
            }catch(Exception failed){return failure("Can’t prepare the backup.");}
            return saveTransfer(activity,reader,offer.secret).onSuccessTask(done->{
                if(!reader.equals(uid())||!moveReady()||
                        !offer.revision.equals(writingBackup.keyAvailable()?prefs.getString(WritingBackup.REV,""):""))
                    return failure("Backup changed.");
                // Keep the ordinary same-phone recovery path until the move succeeds.
                if(writingBackup.keyAvailable())new WritingReturn(app,reader).save(writingBackup.recoveryKey());
                return call(StatifyEndpoint.UNREGISTER_DEVICE,DeviceSync.request(app,reader,
                    Collections.singletonMap("move",offer.wire)));
            }).onSuccessTask(reply->{
                if(!Boolean.TRUE.equals(reply.get("moveReady"))||!reader.equals(uid())||!moveReady())
                    return failure("Move not confirmed.");
                return endSession(reply);
            });
        });
    }

    Task<Map<String,Object>> signOut() {
        if(unsynced())return failure("Wait for Saved to finish syncing.");
        String reader=uid();
        return submit(() -> call(StatifyEndpoint.UNREGISTER_DEVICE, DeviceSync.request(app,uid(),EMPTY))
                .addOnFailureListener(error->{if(reader.equals(uid())&&active())DeviceSync.failure(prefs,error);})
                .onSuccessTask(response->{
                    if(!active()||!reader.equals(uid()))return failure("Session changed.");
                    if(unsynced())return failure("Wait for Saved to finish syncing.");
                    if(DeviceSync.active(prefs,DeviceSync.WRITING)&&writingBackup.keyAvailable()){
                        try{new WritingReturn(app,reader).save(writingBackup.recoveryKey());}
                        catch(Exception unavailable){return failure("Couldn’t protect your writing key. Please try again.");}
                    }
                    return endSession(response);
                }));
    }

    Task<Map<String,Object>> deleteAccount(Activity activity) {
        String user = uid();
        return GoogleLogin.choose(activity).onSuccessTask(credential -> submit(() -> {
            FirebaseUser signedIn = auth.getCurrentUser();
            if (signedIn == null || !user.equals(uid())) return failure("Sign in again.");
            return signedIn.reauthenticate(credential)
                    .onSuccessTask(done -> signedIn.getIdToken(true))
                    .onSuccessTask(token -> call(StatifyEndpoint.DELETE_ACCOUNT, EMPTY))
                    .onSuccessTask(reply -> {
                        if(!Boolean.TRUE.equals(reply.get("pending")))return failure("Account deletion was not confirmed.");
                        new WritingReturn(app,user).forget();
                        return endSession(reply);
                    });
        }));
    }

    private void clearNoticesAndShares() {
        // Includes background FCM notifications with system-generated tags.
        app.getSystemService(NotificationManager.class).cancelAll();
        File[] exports = new File(app.getCacheDir(), "thoughts").listFiles();
        if (exports != null) for (File file : exports) if (file.isFile()) file.delete();
    }

    void clearReader() { clearReader(prefs.edit().clear()); }

    private synchronized void clearReader(SharedPreferences.Editor boundary) {
        avatar.clear();
        saved.reset();
        writingBackup.reset();
        forgetWriting();
        registrationPending = false;
        // Finish the account boundary before showing sign-in, even on immediate process exit.
        WritingKeys.forgetLocal(prefs);
        boolean erased = boundary.commit();
        StatifyWidgets.redact(app);
        clearNoticesAndShares();
        historySending = false;
        if (!erased) throw new IllegalStateException("Couldn’t clear this device. Please try again.");
    }

    Task<Map<String,Object>> endSession(Map<String,Object> response) {
        boolean hadToken = notifications();
        clearReader();
        auth.signOut();
        GoogleLogin.clear(app);
        return hadToken ? dropToken(response) : Tasks.forResult(response);
    }
}
