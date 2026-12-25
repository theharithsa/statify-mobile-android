package com.statify.app;

import org.json.JSONException;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import android.content.SharedPreferences;
import java.util.*;

/** Only thought fields survive a network response or an upgrade from an older cache. */
final class EditionThought {
    static final String CACHE = "edition.cached.";
    static long now(ZoneId zone) { return Edition.windowAt(ZonedDateTime.now(zone)); }

    final String id, city, country, date, thought, thoughtId;
    final int slot;
    final ZoneId zone;
    final long expiresMs, window;
    final boolean sensitive;

    EditionThought(JSONObject data, long expectedWindow) throws JSONException {
        slot = Math.toIntExact(integer(data, "slot"));
        date = text(data, "localDate", 10);
        window = EditionBook.window(LocalDate.parse(date), slot);
        id = text(data, "editionId", 12);
        city = text(data, "city", 128);
        country = text(data, "country", 2);
        zone = ZoneId.of(text(data, "zone", 80));
        if ((slot != 1 && slot != 3) || !id.equals(date + "-" + slot) || window != expectedWindow)
            throw new JSONException("Wrong edition window");
        expiresMs = integer(data, "expiresMs");
        if (!(data.get("sensitive") instanceof Boolean)) throw new JSONException("Missing sensitivity");
        sensitive = data.getBoolean("sensitive");
        if (expiresMs <= System.currentTimeMillis()) throw new JSONException("Expired thought");
        String original = text(data, "thought", 320);
        String key = data.optString("thoughtId", "");
        if (!validId(key)) throw new JSONException("Invalid thought");
        thoughtId = key;
        thought=OnlineLibrary.resolve(key,original);
        if(thought==null)throw new JSONException("Withdrawn");
    }

    static boolean validId(String key) {
        return key != null && key.matches("[a-z][a-z0-9-]{0,55}-[0-9]{3,6}");
    }

    String json() throws JSONException {
        return new JSONObject().put("localDate", date).put("slot", slot).put("editionId", id)
                .put("thoughtId", thoughtId).put("thought", thought).put("sensitive", sensitive)
                .put("city", city).put("country", country).put("zone", zone.getId())
                .put("expiresMs", expiresMs).toString();
    }

    void cache(SharedPreferences prefs) {
        if (!prefs.getBoolean("remember", true)) return;
        try { prefs.edit().putString(CACHE + window, json()).apply(); }
        catch (JSONException invalid) { /* Skip malformed records. */ }
    }

    static EditionThought cached(SharedPreferences prefs, long window) {
        String key = CACHE + window;
        String raw = prefs.getString(key, null);
        if (raw == null) return null;
        try {
            if (prefs.getBoolean("remember", true)) {
                EditionThought item = new EditionThought(new JSONObject(raw), window);
                if (item.matches(City.restore(prefs))) {
                    if (!raw.equals(item.json())) item.cache(prefs);
                    return item;
                }
            }
        } catch (JSONException | RuntimeException invalid) { /* Purge expired and malformed entries. */ }
        prefs.edit().remove(key).apply();
        return null;
    }

    static List<EditionThought> earlier(SharedPreferences prefs, long current) {
        List<EditionThought> result = new ArrayList<>();
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (!key.startsWith(CACHE) && !key.startsWith("edition.vote.")) continue;
            try {
                long window = Long.parseLong(key.substring(key.lastIndexOf('.') + 1));
                if (window < current - EditionBook.LIMIT || window > current) edit.remove(key);
                else if (window < current && key.startsWith(CACHE)) {
                    EditionThought item = cached(prefs, window);
                    if (item != null) result.add(item);
                }
            } catch (NumberFormatException invalid) { edit.remove(key); }
        }
        edit.apply();
        result.sort((left, right) -> Long.compare(right.window, left.window));
        return result;
    }

    boolean matches(City saved) {
        return saved != null && city.equals(saved.city) && country.equals(saved.country)
                && zone.getId().equals(saved.zone);
    }

    static String text(JSONObject object, String key, int limit) throws JSONException {
        Object value = object.get(key);
        if (!(value instanceof String) || ((String)value).trim().isEmpty() ||
                ((String)value).length() > limit) throw new JSONException("Invalid edition field");
        return (String)value;
    }

    static long integer(JSONObject object, String key) throws JSONException {
        Object value = object.get(key);
        if (!(value instanceof Number) || ((Number)value).longValue() != ((Number)value).doubleValue())
            throw new JSONException("Invalid edition number");
        return ((Number)value).longValue();
    }
}
