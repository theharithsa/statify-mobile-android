package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;
import java.util.Collections;
import java.time.temporal.ChronoUnit;
import org.json.JSONException;
import org.json.JSONObject;

/** A local launcher snapshot. Rendering it never opens an edition or counts a visit. */
final class WidgetState {
    private static final WidgetState LOCKED = new WidgetState(null, null, 0, false, 0, null);
    final SpaceScene scene;
    final boolean ready, evening, preview, visitedToday;
    final String thought, thoughtId, account;
    final int days, editionHour;
    final long nextUpdateMillis, window;

    private WidgetState(ZonedDateTime local, Preview line, int days, boolean visited, long next, String account) {
        this.ready = local != null && days > 0;
        this.evening = ready && Edition.slot(local.getHour()) == 3;
        this.window = ready ? Edition.windowAt(local) : 0;
        this.editionHour = ready ? Math.floorMod(local.getHour() - 6, 12) : 0;
        this.scene=line==null?null:line.scene;
        this.thought = line == null ? null : line.text;
        this.thoughtId = line == null ? "" : line.id;
        this.days = days;
        this.nextUpdateMillis = next;
        this.preview = line != null && line.localPreview;
        this.visitedToday = visited;
        this.account = account;
    }

    static WidgetState neutral() { return LOCKED; }

    static WidgetState read(Context context) {
        return read(context, Instant.now());
    }

    private static boolean eligible(LiveClient client) {
        return !client.ending && Agreement.current(client.prefs)
                && Usage.answered(client.prefs) && client.active();
    }

    // Run on a worker. The first snapshot may need to parse the last approved library.
    static WidgetState read(Context context, Instant now) {
        try {
            LiveClient client = LiveClient.get(context);
            SharedPreferences prefs = client.prefs;
            if (!eligible(client)) return LOCKED;
            String reader = client.uid();
            City city = City.restore(prefs);
            if (city == null) return LOCKED;
            ZonedDateTime local = now.atZone(ZoneId.of(city.zone));
            long window = Edition.windowAt(local);
            Set<String> visits = prefs.getStringSet(Visits.KEY, Collections.emptySet());
            if (visits.isEmpty()) return LOCKED;
            boolean today = visits.contains(Visits.date(window).toString());
            String account = WidgetTap.session(client);
            OnlineLibrary.restore(client.app);
            Preview preview = preview(client, city, window, reader);
            long next = Edition.nextAt(local).toInstant().toEpochMilli();
            if (preview != null && preview.until <= now.toEpochMilli()) preview = null;
            if (preview != null) {
                long hourly = local.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant().toEpochMilli();
                next = Math.min(hourly, Math.min(next, preview.until));
            }
            // Reading assets can overlap sign-out, a new session or travel.
            City current = City.restore(prefs);
            if (!eligible(client) || !reader.equals(client.uid()) || current == null
                    || !city.id.equals(current.id) || !city.zone.equals(current.zone)) return LOCKED;
            if (!account.equals(WidgetTap.session(client))) return LOCKED;
            return new WidgetState(local, preview, visits.size(), today, next, account);
        } catch (RuntimeException unavailable) {
            // Broken or still locked local storage must never leave the previous reader visible.
            return LOCKED;
        }
    }

    private static final class Preview {
        final SpaceScene scene;
        final String id, text;
        final long until;
        final boolean localPreview;
        Preview(String id, String text, long until, boolean localPreview) {
            this(id,text,until,localPreview,null);
        }
        Preview(String id,String text,long until,boolean localPreview,SpaceScene scene) {
            this.scene=scene;
            this.id = id;
            this.text = text;
            this.until = until;
            this.localPreview = localPreview;
        }
    }

    private static Preview preview(LiveClient client, City city, long window, String reader) {
        SharedPreferences prefs = client.prefs;
        String pin = VisibleThought.id(prefs, window);
        Set<String> categories = new EditionBook(prefs).categories();
        ReaderCatalog.Entry entry=ReaderCatalog.get(client.app).current(categories,window);
        if(entry!=null)return new Preview(entry.id,entry.text,prefs.getLong(ReaderCatalog.UNTIL,0),false);
        if(SpaceFacts.only(categories)||SpaceFacts.mixed(categories,window)){
            SpaceFacts book=new SpaceFacts(client.app,prefs);
            SpaceFacts.Fact fact=book.forWindow(window,false);
            if(fact!=null&&book.forWindow(window,true)!=null)
                return new Preview(fact.id,fact.text,Long.MAX_VALUE,false,fact.scene);
        }
        String raw = prefs.getString(EditionThought.CACHE + window, null);
        String id;
        long expiry = Long.MAX_VALUE;
        if (raw != null) {
            // EditionThought.cached() repairs and removes entries. Widgets must do neither.
            if (!prefs.getBoolean("remember", true)) return null;
            try {
                EditionThought issued = new EditionThought(new JSONObject(raw), window);
                id = issued.thoughtId;
                expiry = issued.expiresMs;
                if (issued.sensitive || !issued.matches(city) || (pin != null && !pin.equals(id))
                        || !issued.thought.equals(ThoughtLibrary.text(client.app, id))) return null;
            } catch (JSONException | RuntimeException invalid) {
                return null;
            }
        } else if (pin != null) {
            // The current pin can carry positive eligibility even when history is disabled.
            id = pin;
        } else {
            // Preview the offline choice without pinning, marking it seen, or affecting the
            // server's opportunity to supply the edition when Statify is actually opened.
            id = prefs.getString("rotation.last", "");
            if (prefs.getLong("rotation.window", -1) != window || !ThoughtLibrary.allowed(id, categories)
                    || !ThoughtLibrary.matches(client.app, id, window)) {
                ThoughtLibrary library = ThoughtLibrary.load(client.app);
                if (library == null) return null;
                ThoughtLibrary.Line line = library.pick(window, client.thoughtStyle(), categories,
                        ThoughtLibrary.recent(prefs, window), reader);
                if (line == null) return null;
                id = line.id;
            }
        }
        if (!ThoughtLibrary.allowed(id, categories) || !ThoughtLibrary.matches(client.app, id, window)
                || OnlineLibrary.widgetHidden(client.app, id)) return null;
        long until = Math.min(expiry, VisibleThought.widgetUntil(prefs, window, id, raw != null));
        String text = ThoughtLibrary.text(client.app, id);
        return until <= 0 || text == null ? null : new Preview(id, text, until, pin == null && raw == null);
    }
}
