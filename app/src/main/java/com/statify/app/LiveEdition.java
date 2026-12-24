package com.statify.app;

import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;
import java.net.URI;
import java.time.*;
import java.util.*;

/** Only verified display fields are cached, scoped to the signed-in local profile. */
final class LiveEdition extends EditionThought {
    static final String CACHE = "edition.cached.";
    final String publisher, url, weather;
    final boolean regional, general;
    final long publishedMs;
    final Edition.Story story;
    final String json;

    static long now(ZoneId zone) {
        LocalDateTime local = LocalDateTime.now(zone);
        return EditionBook.window(local.toLocalDate(), Edition.slot(local.getHour()));
    }

    LiveEdition(JSONObject data, long expectedWindow) throws JSONException {
        super(data, expectedWindow);
        String scope = data.optString("scope", "city");
        regional = "region".equals(scope);
        general = "city-general".equals(scope);
        if (!regional && !general && !"city".equals(scope)) throw new JSONException("Unknown coverage");
        publishedMs = integer(data, "publishedMs");
        if (publishedMs <= 0 || publishedMs >= expiresMs)
            throw new JSONException("Expired edition");
        publisher = text(data, "publisher", 100);
        url = text(data, "url", 2048);
        URI link = URI.create(url);
        if (!"https".equalsIgnoreCase(link.getScheme()) || link.getHost() == null ||
                link.getUserInfo() != null || link.getPort() != -1) throw new JSONException("Invalid link");
        String topic = text(data, "topic", 32);
        int index = -1;
        for (int i = 0; i < Edition.topics.length; i++)
            if (topic.equalsIgnoreCase(Edition.topics[i])) index = i;
        if (index < 0) throw new JSONException("Unknown topic");
        story = new Edition.Story(index, text(data, "headline", 220), thought);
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
            if (prefs.getBoolean("remember", true)) {
                LiveEdition edition = new LiveEdition(new JSONObject(saved), window);
                if (edition.matches(City.restore(prefs))) return edition;
            }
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
