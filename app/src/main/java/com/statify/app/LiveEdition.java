package com.statify.app;

import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;
import java.net.URI;
import java.time.*;
import java.util.*;

/** Only verified display fields are cached, scoped to the signed-in local profile. */
final class LiveEdition {
    static final String CACHE = "edition.cached.";
    final String publisher, url, weather, id, city, country;
    final boolean regional, general;
    final ZoneId zone;
    final long publishedMs, expiresMs, window;
    final boolean sensitive;
    final Edition.Story story;
    final String json;

    static long now(ZoneId zone) {
        LocalDateTime local = LocalDateTime.now(zone);
        return EditionBook.window(local.toLocalDate(), Edition.slot(local.getHour()));
    }

    private static String text(JSONObject object, String key, int limit) throws JSONException {
        Object value = object.get(key);
        if (!(value instanceof String) || ((String)value).trim().isEmpty() ||
                ((String)value).length() > limit) throw new JSONException("Invalid edition field");
        return (String)value;
    }

    private static long integer(JSONObject object, String key) throws JSONException {
        Object value = object.get(key);
        if (!(value instanceof Number) || ((Number)value).longValue() != ((Number)value).doubleValue())
            throw new JSONException("Invalid edition number");
        return ((Number)value).longValue();
    }

    LiveEdition(JSONObject data, long expectedWindow) throws JSONException {
        int slot = Math.toIntExact(integer(data, "slot"));
        String date = text(data, "localDate", 10);
        window = EditionBook.window(LocalDate.parse(date), slot);
        id = text(data, "editionId", 12);
        city = text(data, "city", 128);
        country = text(data, "country", 2);
        zone = ZoneId.of(text(data, "zone", 80));
        regional = "region".equals(data.optString("scope"));
        general = "city-general".equals(data.optString("scope"));
        if (slot < 0 || slot > 3 || !id.equals(date + "-" + slot) || window != expectedWindow)
            throw new JSONException("Wrong edition window");
        expiresMs = integer(data, "expiresMs");
        publishedMs = integer(data, "publishedMs");
        if (expiresMs <= System.currentTimeMillis() || publishedMs <= 0 || publishedMs >= expiresMs)
            throw new JSONException("Expired edition");
        publisher = text(data, "publisher", 100);
        url = text(data, "url", 2048);
        URI link = URI.create(url);
        if (!"https".equalsIgnoreCase(link.getScheme()) || link.getHost() == null ||
                link.getUserInfo() != null || link.getPort() != -1) throw new JSONException("Invalid link");
        if (!(data.get("sensitive") instanceof Boolean)) throw new JSONException("Missing sensitivity");
        sensitive = data.getBoolean("sensitive");
        String topic = text(data, "topic", 32);
        int index = -1;
        for (int i = 0; i < Edition.topics.length; i++)
            if (topic.equalsIgnoreCase(Edition.topics[i])) index = i;
        if (index < 0) throw new JSONException("Unknown topic");
        story = new Edition.Story(index, text(data, "headline", 220), text(data, "thought", 320));
        JSONObject saved = new JSONObject().put("localDate", date).put("slot", slot).put("editionId", id)
                .put("topic", topic).put("headline", story.headline).put("thought", story.thought)
                .put("sensitive", sensitive).put("publishedMs", publishedMs).put("expiresMs", expiresMs)
                .put("publisher", publisher).put("url", url);
        saved.put("city", city).put("country", country).put("zone", zone.getId())
                .put("scope", regional ? "region" : general ? "city-general" : "city");
        String report = "";
        JSONObject conditions = data.optJSONObject("weather");
        if (conditions != null) {
            String category = conditions.optString("category", "");
            double temperature = conditions.optDouble("temperatureC", Double.NaN);
            if (category.matches("clear|cloudy|rain|snow|mist|wind|storm|heat") &&
                    temperature >= -90 && temperature <= 65) {
                report = Math.round(temperature) + "°  " + Character.toUpperCase(category.charAt(0)) + category.substring(1);
                saved.put("weather", new JSONObject().put("category", category).put("temperatureC", temperature));
            }
        }
        weather = report;
        json = saved.toString();
    }

    boolean eligible() {
        String topic = Edition.topics[story.topic];
        return !sensitive && !topic.equals("Politics") && !topic.equals("Wellness");
    }

    void cache(SharedPreferences prefs) {
        if (prefs.getBoolean("remember", true)) prefs.edit().putString(CACHE + window, json).apply();
    }

    static LiveEdition cached(SharedPreferences prefs, long window) {
        String key = CACHE + window;
        String saved = prefs.getString(key, null);
        if (saved == null) return null;
        try {
            if (prefs.getBoolean("remember", true)) return new LiveEdition(new JSONObject(saved), window);
        } catch (JSONException | RuntimeException ignored) { /* Discard corrupt or expired records. */ }
        prefs.edit().remove(key).apply();
        return null;
    }

    static List<EditionBook.Entry> earlier(SharedPreferences prefs, long current) {
        List<EditionBook.Entry> records = new ArrayList<>();
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (!key.startsWith(CACHE) && !key.startsWith("edition.vote.")) continue;
            try {
                long window = Long.parseLong(key.substring(key.lastIndexOf('.') + 1));
                if (window < current - EditionBook.LIMIT || window > current) edit.remove(key);
                else if (window < current && key.startsWith(CACHE)) {
                    LiveEdition entry = cached(prefs, window);
                    if (entry != null) records.add(new EditionBook.Entry(entry));
                }
            } catch (NumberFormatException ignored) { edit.remove(key); }
        }
        edit.apply();
        records.sort((left, right) -> Long.compare(right.window, left.window));
        return records;
    }
}
