package com.statify.app;

import android.content.SharedPreferences;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

/** Main-thread, per-device consent for public bookmarks. Separate from history and key-based backup. */
final class SavedSync {
    private static final String PREFIX = "saved.v1.", GRANT = PREFIX+"grant", REMOVE = PREFIX+"removing";
    private static final String QUEUE = PREFIX+"queue.", KNOWN = PREFIX+"known.", LOCAL = PREFIX+"local.";
    private static final int BATCH = 100, LIMIT = 4096;
    private final LiveClient client;
    private final SharedPreferences prefs;
    private int session;
    private boolean sending, partial;
    boolean enrolling, failed;
    private boolean automatic;
    Runnable listener;

    SavedSync(LiveClient client) {
        this.client = client;
        prefs = client.prefs;
    }

    private String grant() { return PauseHistory.parseGrant(prefs.getString(GRANT,"")); }
    private String removal() { return PauseHistory.parseGrant(prefs.getString(REMOVE,"")); }
    private boolean current() { return client.active() && Agreement.current(prefs); }
    boolean enabled() { return current() && DeviceSync.active(prefs,DeviceSync.SAVES) && !grant().isEmpty() && !removing(); }
    boolean removing() { return !removal().isEmpty(); }
    boolean pending() { return hasKeys(QUEUE); }
    boolean loading(){return sending||enrolling;}

    // Before enrollment the marks themselves are the outbox. An acknowledged
    // skip is local-only. Refresh cannot upload it once it has left QUEUE.
    boolean needsUpload(){
        if(!DeviceSync.active(prefs,DeviceSync.SAVES)||removing())return false;
        return pending()||(!enabled()&&!new SavedShelf(client).existing().isEmpty());
    }
    boolean hasLocalOnly() { return hasKeys(LOCAL); }
    boolean missingCloudItems() { return partial; }
    private boolean hasKeys(String prefix) {
        for (String key : prefs.getAll().keySet()) if (key.startsWith(prefix)) return true;
        return false;
    }
    private void changed() { if (listener != null) listener.run(); }

    void reset() {
        session++;
        sending = enrolling = failed = partial = false;
    }

    private SharedPreferences.Editor forget() {
        reset();
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : prefs.getAll().keySet()) if (key.startsWith(PREFIX)) edit.remove(key);
        return edit;
    }

    // Validate both at dispatch and on completion, including same-account re-login.
    boolean accepts(int token, Map<String,Object> request) {
        if (!current() || token != session) return false;
        if ("savedDisable".equals(request.get("op")))
            return removing() && removal().equals(request.get("grant"));
        if (client.ending || removing() || DeviceSync.blocked(prefs)) return false;
        if ("savedEnable".equals(request.get("op"))) return enrolling && !enabled();
        return enabled() && grant().equals(request.get("grant"));
    }

    void connect() {
        if(removing()||enabled()){refresh();return;}
        if(DeviceSync.active(prefs,DeviceSync.SAVES))enable(true);
    }

    void enable() { enable(false); }
    private void enable(boolean byDefault) {
        if (!current() || client.ending || enabled() || enrolling || removing() || DeviceSync.blocked(prefs)) return;
        automatic=byDefault;
        reset();
        enrolling = true;
        send("savedEnable",Collections.emptyList());
        changed();
    }

    void disable() {
        if (!enabled() || client.ending) return;
        String revoke = grant();
        // Stop immediately. An in-flight response cannot restore this grant or any queued add.
        forget().putString(REMOVE,revoke).putBoolean(DeviceSync.SAVES,false).apply();
        refresh();
        changed();
    }

    // Sign-out must not discard a requested cloud deletion without trying to complete it.
    Task<Map<String,Object>> beforeSignOut() {
        if (!removing()) return Tasks.forResult(LiveClient.EMPTY);
        session++;
        sending = false;
        int token = session;
        Map<String,Object> request = new HashMap<>();
        request.put("op","savedDisable");
        request.put("grant",removal());
        return client.savedRequest(token,request).addOnFailureListener(error->{
            if(token==session&&current())DeviceSync.failure(prefs,error);
        }).onSuccessTask(result -> {
            if (!accepts(token,request) || !disabled(result)) return LiveClient.failure("Removal pending.");
            forget().apply();
            return Tasks.forResult(result);
        });
    }

    void change(SharedPreferences.Editor edit, SavedBookmark ref) {
        boolean queue = ref != null && enabled() && !client.ending;
        if (queue) edit.putString(QUEUE+ref.key(),ref.encode()).remove(LOCAL+ref.key());
        edit.apply();
        if (queue) refresh();
    }

    // The same edition may have originated offline on one device and online on another.
    // A public save mark is not proof of an issued edition or permission to send a history event.
    boolean marked(PauseBook.Item item) {
        if (!enabled()) return item.saved;
        SavedBookmark ref = SavedShelf.reference(client,item);
        if (ref == null) return item.saved;
        SavedBookmark queued = SavedBookmark.decode(prefs.getString(QUEUE+ref.key(),""));
        return queued != null ? queued.saved : item.saved || prefs.contains(KNOWN+ref.key());
    }

    void refresh() {
        if (!current() || client.ending || sending || enrolling) return;
        if (removing()) send("savedDisable",Collections.emptyList());
        else if (enabled()) {
            List<SavedBookmark> batch = batch();
            send(batch.isEmpty() ? "savedList" : "savedPatch",batch);
        }
    }

    private List<SavedBookmark> batch() {
        List<SavedBookmark> pending = new ArrayList<>();
        for (Map.Entry<String,?> entry : prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith(QUEUE)) continue;
            SavedBookmark ref = SavedBookmark.decode(entry.getValue());
            if (ref != null && entry.getKey().equals(QUEUE+ref.key())) pending.add(ref);
        }
        pending.sort(Comparator.comparing((SavedBookmark ref) -> ref.saved).thenComparing(SavedBookmark::key));
        return pending.subList(0,Math.min(BATCH,pending.size()));
    }

    private void send(String op, List<SavedBookmark> batch) {
        int token = session;
        String user = client.uid();
        Map<String,Object> request = new HashMap<>();
        request.put("op",op);
        if ("savedEnable".equals(op)){
            request.put("notice",Agreement.VERSION);
            if(automatic)request.put("automatic",true);
        }
        else request.put("grant",removing() ? removal() : grant());
        if (!batch.isEmpty()) {
            List<Map<String,Object>> changes = new ArrayList<>();
            for (SavedBookmark ref : batch) changes.add(ref.wire());
            request.put("changes",changes);
        }
        sending = true;
        client.savedRequest(token,request).addOnCompleteListener(task -> {
            if (token != session) return;
            sending = false;
            if (!user.equals(client.uid()) || !accepts(token,request)) {
                enrolling = false;
                return;
            }
            try {
                if (!task.isSuccessful()) {
                    DeviceSync.failure(prefs,task.getException());
                    throw new IllegalStateException();
                }
                Map<String,Object> result = task.getResult();
                if ((!enrolling||automatic) && disabled(result)) forget().putBoolean(DeviceSync.SAVES,false).apply();
                else merge(result,batch);
                failed = false;
            } catch (RuntimeException invalid) {
                // Keep the entire pending batch on transport, validation or local keystore failure.
                failed = true;
            }
            enrolling = false;
            if (!failed && enabled() && pending()) {
                List<SavedBookmark> next = batch();
                if (!next.isEmpty()) send("savedPatch",next);
            }
            changed();
        });
    }

    private static boolean disabled(Map<String,Object> reply) {
        return Boolean.FALSE.equals(reply.get("enabled")) && reply.containsKey("grant")
                && reply.get("grant") == null && Collections.emptyList().equals(reply.get("items"));
    }

    private static Map<String,SavedBookmark> rows(Object raw, Map<String,GoodThing> stories, int limit) {
        if (!(raw instanceof List) || ((List<?>)raw).size() > limit) throw new IllegalArgumentException();
        Map<String,SavedBookmark> result = new HashMap<>();
        for (Object value : (List<?>)raw) {
            if (!(value instanceof Map)) throw new IllegalArgumentException();
            Map<?,?> row = (Map<?,?>)value;
            SavedBookmark ref = SavedBookmark.from(row);
            if (ref == null || result.put(ref.key(),ref) != null) throw new IllegalArgumentException();
            if (row.containsKey("story")) {
                if (stories == null || !"news".equals(ref.kind) || !(row.get("story") instanceof Map))
                    throw new IllegalArgumentException();
                String copy = "{\"enabled\":true,\"items\":["+new JSONObject((Map<?,?>)row.get("story"))+"]}";
                GoodThing item = GoodThing.read(copy.getBytes(StandardCharsets.UTF_8),null);
                if (item == null || !ref.id.equals(item.id)) throw new IllegalArgumentException();
                stories.put(ref.key(),item);
            }
        }
        return result;
    }

    private void merge(Map<String,Object> result, List<SavedBookmark> batch) {
        String nextGrant = PauseHistory.parseGrant(result.get("grant"));
        if (removing() || !Boolean.TRUE.equals(result.get("enabled")) || nextGrant.isEmpty()
                || (!enrolling && !grant().equals(nextGrant))) throw new IllegalStateException();
        Map<String,GoodThing> stories = new HashMap<>();
        Map<String,SavedBookmark> cloud = rows(result.get("items"),stories,LIMIT);
        Map<String,SavedBookmark> skipped = rows(result.getOrDefault("skipped",Collections.emptyList()),null,BATCH);
        SharedPreferences.Editor edit = prefs.edit().putString(GRANT,nextGrant).putBoolean(DeviceSync.SAVES,true);
        Set<String> acknowledged = new HashSet<>();
        for (SavedBookmark ref : batch) {
            String key = ref.key();
            boolean localOnly = skipped.remove(key) != null;
            if ((localOnly && (!ref.saved || cloud.containsKey(key)))
                    || (!localOnly && cloud.containsKey(key) != ref.saved)) throw new IllegalStateException();
            if (!ref.encode().equals(prefs.getString(QUEUE+key,""))) continue;
            acknowledged.add(key);
            edit.remove(QUEUE+key);
            if (localOnly) edit.putBoolean(LOCAL+key,true).remove(KNOWN+key);
            else edit.remove(LOCAL+key);
        }
        if (!skipped.isEmpty()) throw new IllegalStateException();

        SavedShelf shelf = new SavedShelf(client);
        if (enrolling) {
            for (SavedBookmark ref : shelf.existing().values()) {
                SavedBookmark remote = cloud.get(ref.key());
                if (remote == null || (ref.quoteOnly && !remote.quoteOnly))
                    edit.putString(QUEUE+ref.key(),ref.encode());
            }
        }
        // A newer local tap always wins over an earlier response. Only remove bookmarks
        // actually present in a prior snapshot. Unverified local saves are independent.
        for (Map.Entry<String,?> entry : prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith(KNOWN)) continue;
            String key = entry.getKey().substring(KNOWN.length());
            if (cloud.containsKey(key) || (!acknowledged.contains(key) && prefs.contains(QUEUE+key))) continue;
            SavedBookmark old = SavedBookmark.decode(entry.getValue());
            if (old != null && key.equals(old.key()) && !prefs.contains(LOCAL+key)
                    && !localOnly(batch,key,cloud)) shelf.project(edit,old,null,false);
            edit.remove(KNOWN+key);
        }
        boolean unavailable = false;
        for (SavedBookmark ref : cloud.values()) {
            String key = ref.key();
            if (!acknowledged.contains(key) && prefs.contains(QUEUE+key)) continue;
            if (!shelf.project(edit,ref,stories.get(key),true)) unavailable = true;
            edit.putString(KNOWN+key,ref.encode()).remove(LOCAL+key);
        }
        edit.apply();
        partial = unavailable;
    }

    private static boolean localOnly(List<SavedBookmark> batch, String key, Map<String,SavedBookmark> cloud) {
        for (SavedBookmark ref : batch) if (ref.saved && ref.key().equals(key)) return !cloud.containsKey(key);
        return false;
    }
}
