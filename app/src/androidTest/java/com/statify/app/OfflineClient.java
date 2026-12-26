package com.statify.app;

import android.app.Activity;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.tasks.TaskCompletionSource;
import java.time.*;
import java.util.*;

/** Instrumentation only. Neither the app nor its debug variant contains this client. */
final class OfflineClient extends LiveClient {
    final List<String> historyActions = new ArrayList<>();
    String historyGrant;
    TaskCompletionSource<Map<String,Object>> pendingHistoryList;
    boolean failHistory;
    final List<Boolean> presenceRequests = new ArrayList<>();
    boolean cancelled, empty, sensitive, unregistered, returning, failReport, failEdition, full;
    boolean failPresence, oldProfile, admissionFull;
    String reader = "offline-test";
    String simulatedCredential;
    TaskCompletionSource<Map<String,Object>> pendingPresence;
    int editionRequests;
    int goodRequests;
    byte[] publicFile;
    TaskCompletionSource<GoodThing> pendingGood;
    @Override Task<GoodThing> goodThing(LocalDate date) {
        goodRequests++;
        return pendingGood != null ? pendingGood.getTask() : Tasks.forResult(GoodThing.read(publicFile,date));
    }
    Integer count;
    Map<String,Object> report, registration;
    TaskCompletionSource<Map<String,Object>> pending;
    boolean companion;
    LocalDate fixtureDate;
    @Override LocalDate cardDate(LocalDate edition){return fixtureDate==null?edition:fixtureDate;}
    // life-004 is an evening thought. Keep the synthetic edition eligible on every CI clock.
    static String zoneAtHour(int hour) {
        int utc=ZonedDateTime.now(ZoneOffset.UTC).getHour();
        return ZoneOffset.ofHours(Math.floorMod(hour-utc+12,24)-12).getId();
    }
    static final String REFLECTION = "The quietest hour can hold a question without needing an answer.";

    OfflineClient(StatifyApp context) { super(context); }
    @Override boolean restoreAccount() { return active(); }
    @Override void refreshToken() {}
    @Override boolean networkLibrary(){ return false; }
    @Override boolean configured() { return true; }
    @Override String uid() { return simulatedCredential == null ? prefs.getString("uid", "") : simulatedCredential; }
    @Override String name() { return "Alex"; }
    Task<android.graphics.Bitmap> syntheticPhoto;
    @Override Task<android.graphics.Bitmap> profilePhoto() {
        return syntheticPhoto == null ? super.profilePhoto() : syntheticPhoto;
    }
    @Override Task<Map<String,Object>> signIn(Activity activity) {
        if (cancelled) return Tasks.forException(new androidx.credentials.exceptions.GetCredentialCancellationException());
        if (simulatedCredential != null) {
            simulatedCredential = reader;
            return completeGoogleSignIn();
        }
        prefs.edit().putString("uid",reader).apply();
        return Tasks.forResult(EMPTY);
    }
    @Override Task<Map<String,Object>> deleteAccount(Activity activity) {
        if (cancelled) return Tasks.forException(new androidx.credentials.exceptions.GetCredentialCancellationException());
        return endSession(EMPTY);
    }
    @Override Task<Map<String,Object>> endSession(Map<String,Object> result) {
        clearReader();
        return Tasks.forResult(result);
    }
    java.util.function.Function<Map<String,Object>,Task<Map<String,Object>>> backupTransport;
    java.util.function.Function<Map<String,Object>,Task<Map<String,Object>>> savedTransport;
    @Override Task<Map<String,Object>> call(StatifyEndpoint endpoint, Map<String,Object> body) {
        if(endpoint==StatifyEndpoint.PAUSE_HISTORY&&savedTransport!=null&&
                String.valueOf(body.get("op")).startsWith("saved"))return savedTransport.apply(body);
        if(endpoint==StatifyEndpoint.PAUSE_HISTORY&&backupTransport!=null&&
                String.valueOf(body.get("op")).startsWith("backup"))return backupTransport.apply(body);
        Map<String,Object> reply = new HashMap<>();
        switch (endpoint) {
            case GET_PROFILE:
                if(!Integer.valueOf(1).equals(body.get("linkVersion"))||!Boolean.TRUE.equals(body.get("admission"))||!DeviceSync.device(app,uid()).equals(body.get("device")))
                    throw new AssertionError("Missing admission check");
                reply.put("admission",admissionFull?"full":"admitted");
                reply.put("devices",0);reply.put("limit",4);reply.put("linked",false);
                reply.put("deviceAllowed",true);reply.put("removed",false);reply.put("writing","new");
                Map<String,Object> profile=new HashMap<>();
                profile.put("city","London");profile.put("country","GB");profile.put("region","England");
                profile.put("zone","Europe/London");profile.put("id","london");profile.put("sync",true);
                profile.put("historyEnabled",historyGrant!=null);
                profile.put("historyGrant",historyGrant);
                profile.put("topicMode",oldProfile?"interests":"categories");
                profile.put("topics",Collections.singletonList(oldProfile?"business":"emotions"));
                profile.put("thoughtStyle","practical");profile.put("notifications",true);
                reply.put("profile", returning ? profile : null); break;
            case SEARCH_CITIES:
                Map<String,Object> record = new HashMap<>();
                if ("London".equals(body.get("query"))) {
                    record.put("city","London");record.put("country","GB");
                    record.put("zone","Europe/London");record.put("id","london");
                } else {
                    record.put("city","Bengaluru");record.put("country","IN");
                    record.put("zone",companion?zoneAtHour(20):fixtureDate!=null?zoneAtHour(10):"Asia/Kolkata");record.put("id","bengaluru");
                }
                reply.put("cities", Collections.singletonList(record)); break;
            case CURRENT_EDITION:
                editionRequests++;
                if (pending != null) return pending.getTask();
                if (failEdition) return Tasks.forException(new java.io.IOException("Offline"));
                reply.put("edition", null);
                if(!empty)reply.put("reflection",edition(sensitive));
                reply.put("newsStatus","quiet");
                break;
            case PAUSE_PRESENCE:
                if (body.size()!=2 || !(body.get("join") instanceof Boolean) ||
                        !Edition.id(EditionThought.now(ZoneId.of(City.restore(prefs).zone))).equals(body.get("editionId")))
                    throw new AssertionError("Expected only join and this city's current editionId");
                presenceRequests.add((Boolean)body.get("join"));
                if (pendingPresence != null) return pendingPresence.getTask();
                if (failPresence) return Tasks.forException(new java.io.IOException("Offline"));
                reply.put("count",count);
                break;
            case PAUSE_HISTORY:
                if("syncDevices".equals(body.get("op"))){
                    if(!DeviceSync.device(app,uid()).equals(body.get("device")))throw new AssertionError("Missing device");
                    Map<String,Object> phone=new HashMap<>();
                    phone.put("id",UUID.randomUUID().toString());phone.put("addedAt",1740000000000L);
                    phone.put("primary",true);phone.put("current",true);
                    reply.put("devices",Collections.singletonList(phone));
                    reply.put("limit",4);reply.put("linked",true);reply.put("removed",false);
                    reply.put("deviceAllowed",true);break;
                }
                if("savedEnable".equals(body.get("op"))&&Boolean.TRUE.equals(body.get("automatic"))){
                    // Most fixtures are established accounts with a prior opt-out.
                    reply.put("enabled",false);reply.put("grant",null);reply.put("items",Collections.emptyList());
                    break;
                }
                if("backupRead".equals(body.get("op"))){reply.put("revision","");reply.put("frame","");break;}
                if("backupPut".equals(body.get("op"))){reply.put("revision",body.get("revision"));break;}
                if(failHistory)return Tasks.forException(new java.io.IOException("Offline"));
                String op=(String)body.get("op");
                {
                    body=new HashMap<>(body);
                    if(!DeviceSync.device(app,uid()).equals(body.remove("device")))throw new AssertionError("Missing device");
                }
                if("record".equals(op)){
                    assertNoWriting(body);
                    boolean allowed=historyGrant!=null&&historyGrant.equals(body.get("grant"));
                    reply.put("accepted",allowed);
                    if(!allowed){reply.put("enabled",false);reply.put("grant",null);return Tasks.forResult(reply);}
                    historyActions.add((String)body.get("action"));
                }else{
                    if(body.size()!=1)throw new AssertionError("Unexpected history field");
                    if("clear".equals(op)||"enable".equals(op))historyGrant=UUID.randomUUID().toString();
                    else if("disable".equals(op))historyGrant=null;
                    else if(!"list".equals(op))throw new AssertionError("Unknown operation");
                    if("list".equals(op)&&pendingHistoryList!=null)return pendingHistoryList.getTask();
                    reply.put("days",Collections.emptyList());
                }
                reply.put("enabled",historyGrant!=null);
                reply.put("grant",historyGrant);
                break;
            case REPORT_EDITION:
                if (failReport) return Tasks.forException(new java.io.IOException("Offline"));
                report = new HashMap<>(body);reply.put("accepted", true);break;
            case REGISTER_DEVICE:
                registration=new HashMap<>(body);
                if(full)return Tasks.forException(new com.google.firebase.functions.FirebaseFunctionsException(
                        "Statify is full for now.",com.google.firebase.functions.FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED,null));
                if (body.containsKey("token") || Boolean.TRUE.equals(body.get("notifications")))
                    throw new AssertionError("Unexpected token registration");
                break;
            case UNREGISTER_DEVICE: unregistered = true; break;
            case SET_TRAINING_CONSENT:
                if(!Collections.singletonMap("enabled",false).equals(body))
                    throw new AssertionError("Legacy controls can only remove consent");
                break;
            default: throw new AssertionError(endpoint);
        }
        return Tasks.forResult(reply);
    }

    private void assertNoWriting(Map<String,Object> body){
        if(!body.equals(PauseHistory.record((String)body.get("grant"),
                (String)body.get("editionId"),(String)body.get("action"))))
            throw new AssertionError("Only action metadata can leave the phone");
    }

    Map<String,Object> edition(boolean sensitive) {
        Map<String,Object> item = new HashMap<>();
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of(prefs.getString("zone","Asia/Kolkata")));
        int slot = Edition.slot(now.getHour());
        item.put("localDate", Edition.dateAt(now).toString());
        item.put("slot", slot);
        item.put("thoughtId", sensitive?"gentle-003":companion?"life-004":"life-001");
        item.put("editionId", Edition.dateAt(now)+"-"+slot);
        item.put("zone", now.getZone().getId());
        item.put("city", prefs.getString("city","Bengaluru"));
        item.put("country", prefs.getString("country","IN"));
        item.put("sensitive", sensitive);
        item.put("thought", sensitive ? "This hour asks nothing of you." : companion?ThoughtLibrary.text(app,"life-004"):REFLECTION);
        item.put("expiresMs", System.currentTimeMillis() + 3600000);
        return item;
    }
}
