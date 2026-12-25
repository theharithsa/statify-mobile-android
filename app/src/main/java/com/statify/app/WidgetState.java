package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;
import org.json.JSONException;
import org.json.JSONObject;

/** A local launcher snapshot. Rendering it never opens an edition or counts a visit. */
final class WidgetState {
    private static final WidgetState LOCKED = new WidgetState(false, false, null, 0, 0, false, false);
    final boolean ready, evening, preview, daily;
    final String thought;
    final int days;
    final long nextUpdateMillis;

    private WidgetState(boolean ready, boolean evening, String thought, int days, long nextUpdateMillis,
                        boolean preview, boolean daily) {
        this.ready = ready;
        this.evening = evening;
        this.thought = thought;
        this.days = days;
        this.nextUpdateMillis = nextUpdateMillis;
        this.preview = preview;
        this.daily = daily;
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
            OnlineLibrary.restore(client.app);
            Preview preview = preview(client, city, window, reader);
            long next = Edition.nextAt(local).toInstant().toEpochMilli();
            if (preview != null && preview.until <= now.toEpochMilli()) preview = null;
            if (preview != null) next = Math.min(next, preview.until);
            int days = Visits.count(prefs);
            // Reading assets can overlap sign-out, a new session or travel.
            City current = City.restore(prefs);
            if (!eligible(client) || !reader.equals(client.uid()) || current == null
                    || !city.id.equals(current.id) || !city.zone.equals(current.zone)) return LOCKED;
            return new WidgetState(true, Math.floorMod(window, 4) == 3,
                    preview == null ? null : preview.text, days, next,
                    preview != null && preview.localPreview, prefs.getBoolean(GoodThings.CHOICE, true));
        } catch (RuntimeException unavailable) {
            // Broken or still locked local storage must never leave the previous reader visible.
            return LOCKED;
        }
    }

    private static final class Preview {
        final String text;
        final long until;
        final boolean localPreview;
        Preview(String text, long until, boolean localPreview) {
            this.text = text;
            this.until = until;
            this.localPreview = localPreview;
        }
    }

    private static Preview preview(LiveClient client, City city, long window, String reader) {
        SharedPreferences prefs = client.prefs;
        String pin = VisibleThought.id(prefs, window);
        Set<String> categories = new EditionBook(prefs).categories();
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
        return until <= 0 || text == null ? null : new Preview(text, until, pin == null && raw == null);
    }
}
