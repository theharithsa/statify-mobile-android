package com.statify.app;

import org.json.JSONException;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.ZoneId;

/** Fields shared by a live story and a standalone, server-supplied reflection. */
class EditionThought {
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
        if (slot < 0 || slot > 3 || !id.equals(date + "-" + slot) || window != expectedWindow)
            throw new JSONException("Wrong edition window");
        expiresMs = integer(data, "expiresMs");
        if (!(data.get("sensitive") instanceof Boolean)) throw new JSONException("Missing sensitivity");
        sensitive = data.getBoolean("sensitive");
        if (expiresMs <= System.currentTimeMillis()) throw new JSONException("Expired thought");
        thought = text(data, "thought", 320);
        String key = data.optString("thoughtId", "");
        thoughtId = validId(key) ? key : "";
    }

    static boolean validId(String key) {
        return key != null && key.matches("[a-z][a-z0-9-]{0,55}-[0-9]{3,6}");
    }

    boolean eligible() { return false; } // Only ordinary, eligible stories train a profile.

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
