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
    boolean failHistory;
    final List<String> events = new ArrayList<>();
    boolean nearby, cancelled, noStory, sensitive, archiveCapture, unregistered, returning, failReport, failEdition;
    Map<String,Object> report;
    TaskCompletionSource<Map<String,Object>> pending;
    String newsStatus;
    boolean noArticle, failArticle, embeddedArticle;
    String articleStatus;
    int articleRequests;
    TaskCompletionSource<Map<String,Object>> pendingArticle;
    private final long publishedMs = System.currentTimeMillis() - 900000;
    // Fictional reporting for the isolated Android reader journeys.
    static final String SUMMARY = "A 1.4 km loop now connects the State Central Library and the bandstand in Cubbon Park. "
            + "A new 180-metre stretch lets walkers finish the circuit without crossing a road. "
            + "A turn marked halfway along the path shortens the walk to 800 metres.";
    static final String NEARBY_SUMMARY = "A 1.4 km walking circuit in Mysuru follows the river and returns through a grove of rain trees. A shorter path is open near the entrance.";
    static final String SOURCE = "https://news.example/garden?story=24&lang=en";
    static final String READ_ON = "Read on City Journal  ↗";
    static final String REFLECTION = "A pause can be a place to start.";

    OfflineClient(StatifyApp context) { super(context); }
    @Override void resume() {}
    @Override boolean configured() { return true; }
    @Override String uid() { return prefs.getString("uid", ""); }
    @Override String name() { return "Alex"; }
    @Override Task<Map<String,Object>> signIn(Activity activity) {
        if (cancelled) return Tasks.forException(new androidx.credentials.exceptions.GetCredentialCancellationException());
        prefs.edit().putString("uid", "offline-test").apply();
        return Tasks.forResult(EMPTY);
    }
    @Override Task<Map<String,Object>> deleteAccount(Activity activity) {
        if (cancelled) return Tasks.forException(new androidx.credentials.exceptions.GetCredentialCancellationException());
        return endSession(EMPTY);
    }
    @Override Task<Map<String,Object>> endSession(Map<String,Object> result) {
        prefs.edit().clear().apply();
        return Tasks.forResult(result);
    }
    @Override Task<Map<String,Object>> call(StatifyEndpoint endpoint, Map<String,Object> body) {
        Map<String,Object> reply = new HashMap<>();
        switch (endpoint) {
            case GET_PROFILE:
                Map<String,Object> profile=new HashMap<>();
                profile.put("city","London");profile.put("country","GB");profile.put("region","England");
                profile.put("zone","Europe/London");profile.put("id","london");profile.put("sync",true);
                profile.put("historyEnabled",historyGrant!=null);
                profile.put("historyGrant",historyGrant);
                profile.put("topics",Collections.singletonList("culture"));
                profile.put("thoughtStyle","practical");profile.put("notifications",true);
                reply.put("profile", returning ? profile : null); break;
            case SEARCH_CITIES:
                Map<String,Object> record = new HashMap<>();
                if ("London".equals(body.get("query"))) {
                    record.put("city","London");record.put("country","GB");
                    record.put("zone","Europe/London");record.put("id","london");
                } else {
                    record.put("city","Bengaluru");record.put("country","IN");
                    record.put("zone","Asia/Kolkata");record.put("id","bengaluru");
                }
                reply.put("cities", Collections.singletonList(record)); break;
            case CURRENT_EDITION:
                if (pending != null) return pending.getTask();
                if (failEdition) return Tasks.forException(new java.io.IOException("Offline"));
                reply.put("edition", noStory ? null : edition(sensitive));
                if (newsStatus != null) {
                    Map<String,Object> reflection = edition(sensitive);
                    reflection.keySet().retainAll(Arrays.asList("localDate", "slot", "editionId", "city",
                            "country", "zone", "expiresMs", "sensitive", "thoughtId"));
                    reflection.put("thought", REFLECTION);
                    reply.put("reflection", reflection);
                    reply.put("newsStatus", newsStatus);
                }
                break;
            case PAUSE_HISTORY:
                if(failHistory)return Tasks.forException(new java.io.IOException("Offline"));
                String op=(String)body.get("op");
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
                    reply.put("days",Collections.emptyList());
                }
                reply.put("enabled",historyGrant!=null);
                reply.put("grant",historyGrant);
                break;
            case READ_ARTICLE:
                if (body.size() != 1 || !(body.get("editionId") instanceof String))
                    throw new AssertionError("Only the requested edition ID may leave the phone");
                articleRequests++;
                if (pendingArticle != null) return pendingArticle.getTask();
                if (failArticle) return Tasks.forException(new java.io.IOException("Offline"));
                if (noArticle || articleStatus != null || archiveCapture) {
                    reply.put("article", null);
                    reply.put("status", articleStatus == null ? "unavailable" : articleStatus);
                } else {
                    reply.put("article", article());
                }
                break;
            case REPORT_EDITION:
                if (failReport) return Tasks.forException(new java.io.IOException("Offline"));
                report = new HashMap<>(body);reply.put("accepted", true);break;
            case RECORD_EVENT:
                events.add((String)body.get("action"));reply.put("accepted", true);break;
            case REGISTER_DEVICE:
                if (body.containsKey("token") || Boolean.TRUE.equals(body.get("notifications")))
                    throw new AssertionError("Unexpected token registration");
                break;
            case UNREGISTER_DEVICE: unregistered = true; break;
            case SET_TRAINING_CONSENT: break;
            default: throw new AssertionError(endpoint);
        }
        return Tasks.forResult(reply);
    }

    private void assertNoWriting(Map<String,Object> body){
        if(!body.equals(PauseHistory.record((String)body.get("grant"),
                (String)body.get("editionId"),(String)body.get("action"))))
            throw new AssertionError("Only action metadata can leave the phone");
    }

    private Map<String,Object> article() {
        Map<String,Object> article = new HashMap<>();
        article.put("url", SOURCE);
        article.put("summary", nearby ? NEARBY_SUMMARY : SUMMARY);
        return article;
    }

    Map<String,Object> edition(boolean sensitive) {
        Map<String,Object> item = new HashMap<>();
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of(prefs.getString("zone","Asia/Kolkata")));
        int slot = Edition.slot(now.getHour());
        item.put("localDate", Edition.dateAt(now).toString());
        item.put("slot", slot);
        item.put("thoughtId", sensitive?"gentle-001":"life-001");
        item.put("editionId", Edition.dateAt(now)+"-"+slot);
        item.put("zone", now.getZone().getId());
        item.put("city", prefs.getString("city","Bengaluru"));
        item.put("country", prefs.getString("country","IN"));
        item.put("topic", "nature");item.put("sensitive", sensitive);
        item.put("headline", "A new walking trail winds beneath Cubbon Park’s rain trees");
        item.put("thought", "Take the long way if it gives you room to think.");
        item.put("publisher", "City Journal");item.put("url", SOURCE);
        item.put("publishedMs", publishedMs);
        item.put("expiresMs", System.currentTimeMillis() + 3600000);
        Map<String,Object> weather = new HashMap<>();
        weather.put("category", "mist");weather.put("temperatureC", 21);
        item.put("weather", weather);
        if (nearby) {
            item.put("scope", "region");
            item.put("storyCity", "Mysuru");
            item.put("distanceKm", 128);
            item.put("headline", "Mysuru opens a riverside trail");
        }
        if (embeddedArticle && !archiveCapture) item.put("article", article());
        if (archiveCapture) {
            // Prior Android live capture, rendered offline solely for product screenshots.
            item.put("topic", "culture");
            item.put("publisher", "Press Information Bureau, Bengaluru");
            item.put("headline", "Tribes Art Fest (TAF) 2026 Inaugurated at NGMA Bengaluru to Celebrate India’s Indigenous Artistic Heritage");
            item.put("thought", "A quiet afternoon offers time to explore traditional crafts nearby.");
            item.put("url", "https://www.pib.gov.in/PressReleasePage.aspx?PRID=2353761&lang=1&reg=20");
            item.put("publishedMs", Instant.parse("2026-12-23T10:07:00Z").toEpochMilli());
            weather.put("category", "cloudy");
            weather.put("temperatureC", 26);
        }
        return item;
    }
}
