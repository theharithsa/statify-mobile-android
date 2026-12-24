package com.statify.app;

import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

public class ArticleBodyTest {
    private static final String URL = "https://news.example/garden";
    private static final String SUMMARY = "A public garden has reopened in Kyoto with two new accessible routes.";
    private static final String HEADLINE = "A garden opens in Kyoto after six months of work on its paths and gates";
    private static final long WINDOW = EditionBook.window(LocalDate.parse("2026-12-24"), 1);
    private static final String KEY = LiveEdition.CACHE + WINDOW;

    private static LiveEdition edition(String url) throws JSONException {
        JSONObject data = new JSONObject().put("editionId", "2026-12-24-1")
                .put("localDate", "2026-12-24").put("slot", 1).put("city", "Kyoto")
                .put("country", "JP").put("zone", "Asia/Tokyo")
                .put("topic", "nature").put("sensitive", false).put("publisher", "Newsroom")
                .put("url", url).put("headline", HEADLINE).put("thought", "A quiet start.")
                .put("publishedMs", 12345L).put("expiresMs", System.currentTimeMillis() + 60000);
        return new LiveEdition(data, WINDOW);
    }

    private static Map<String,Object> response(String url, Object summary) {
        return Map.of("article", Map.of("url", url, "summary", summary));
    }

    @Test public void restoresSummaryWithoutGeneratingOrSavingParagraphs() throws JSONException {
        LiveEdition item = edition(URL);
        ArticleBody body = ArticleBody.parse(response(URL, SUMMARY), item);
        assertEquals(SUMMARY, body.summary);
        assertEquals(2, body.json().length());
        assertEquals(URL, body.json().getString("url"));
        assertEquals(SUMMARY, ArticleBody.restore(body.json(), item).summary);
        assertFalse(body.json().has("paragraphs"));
    }

    @Test public void checkedLegacyLeadsSurviveWithoutLegacyBodyOrExtraFields() throws JSONException {
        LiveEdition item = edition(URL);
        Map<String,Object> data = Map.of("url", URL, "summary", SUMMARY,
                "paragraphs", List.of("Obsolete prose."), "privateField", true);
        ArticleBody old = ArticleBody.parse(Map.of("article", data), item);
        assertEquals(SUMMARY, old.summary);
        assertEquals(2, old.json().length());
        SharedPreferences prefs = testPreferences();
        prefs.edit().putString(KEY, new JSONObject(item.json).put("article", new JSONObject(data)).toString()).apply();
        LiveEdition stored = LiveEdition.cached(prefs, WINDOW);
        assertEquals(SUMMARY, stored.article.summary);
        stored.cache(prefs);
        assertFalse(prefs.getString(KEY, "").contains("paragraphs"));
        assertFalse(prefs.getString(KEY, "").contains("privateField"));
    }

    @Test public void enforcesSummaryBoundaries() throws JSONException {
        LiveEdition item = edition(URL);
        for (int size : new int[]{60, 340, 341, 600}) {
            String text = "a".repeat(size - 2) + "🌱";
            assertEquals(text, ArticleBody.parse(response(URL, text), item).summary);
        }
        for (Object bad : new Object[]{42, "a".repeat(59), "a".repeat(601), HEADLINE,
                HEADLINE.toUpperCase(Locale.ROOT), " " + SUMMARY, SUMMARY + " ", "9".repeat(60)}) {
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL, bad), item));
        }
    }

    @Test public void missingSummaryRetainsTheEditionForAnAuthenticatedReload() throws JSONException {
        LiveEdition base = edition(URL);
        JSONObject legacy = new JSONObject().put("url", URL).put("paragraphs", new org.json.JSONArray(List.of(SUMMARY)));
        SharedPreferences prefs = testPreferences();
        prefs.edit().putString(KEY, new JSONObject(base.json).put("article", legacy).toString()).apply();
        LiveEdition stored = LiveEdition.cached(prefs, WINDOW);
        assertEquals(base.id, stored.id);
        assertNull(stored.article);
        assertNull(ArticleBody.cached(prefs, stored));
        assertThrows(JSONException.class, () -> ArticleBody.parse(Map.of("article",
                Map.of("url", URL, "paragraphs", List.of(SUMMARY))), stored));
        ArticleBody.parse(response(URL, SUMMARY), stored).save(prefs, stored);
        assertEquals(SUMMARY, ArticleBody.cached(prefs, stored).summary);
    }

    @Test public void validEmptyStatesDoNotManufactureText() throws JSONException {
        LiveEdition item = edition(URL);
        Map<String,Object> result = new HashMap<>();
        for (Object empty : new Object[]{null, JSONObject.NULL}) {
            result.put("article", empty);
            for (String status : List.of("unavailable", "pending", "retry")) {
                result.put("status", status);
                assertNull(ArticleBody.parse(result, item));
            }
        }
        result.put("status", "unknown");
        assertThrows(JSONException.class, () -> ArticleBody.parse(result, item));
        assertThrows(JSONException.class, () -> ArticleBody.parse(Map.of(), item));
    }

    @Test public void rejectsWrongArticleMarkupAndMalformedText() throws JSONException {
        LiveEdition item = edition(URL);
        assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL + "/other", SUMMARY), item));
        for (String bad : List.of("bad\n", "Read [this](news.example) here ", "https://news.example ",
                "**", "# ", "<em>Story</em>", "Disguised\u202etext", "www.example.org ", "custom://item")) {
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL, bad + SUMMARY), item));
        }
    }

    @Test public void embeddedSummaryOpensImmediatelyAndRoundTripsWithTheEdition() throws JSONException {
        LiveEdition base = edition(URL);
        JSONObject body = new JSONObject().put("url", URL).put("summary", SUMMARY)
                .put("extra", "untrusted");
        JSONObject embedded = new JSONObject(base.json).put("article", body);
        LiveEdition received = new LiveEdition(embedded, WINDOW);
        assertEquals(SUMMARY, received.article.summary);
        assertFalse(received.json.contains("untrusted"));
        SharedPreferences prefs = testPreferences();
        received.cache(prefs);
        assertEquals(SUMMARY, LiveEdition.cached(prefs, WINDOW).article.summary);
        for (Object bad : new Object[]{42, body.put("url", URL + "/other"),
                new JSONObject().put("url", URL).put("summary", "Too short"),
                new JSONObject().put("url", URL).put("paragraphs", List.of(SUMMARY))}) {
            LiveEdition item = new LiveEdition(embedded.put("article", bad), WINDOW);
            assertNull(item.article);
            assertEquals(base.story.headline, item.story.headline);
            assertFalse(new JSONObject(item.json).has("article"));
        }
    }

    @Test public void cachedTextSurvivesRefreshButCannotResurrectAClearedOrReplacedStory() throws JSONException {
        SharedPreferences prefs = testPreferences();
        LiveEdition item = edition(URL);
        ArticleBody body = ArticleBody.parse(response(URL, SUMMARY), item);
        body.save(prefs, item);
        assertNull(prefs.getString(KEY, null));
        item.cache(prefs);
        body.save(prefs, item);
        edition(URL).cache(prefs);
        assertEquals(body.summary, ArticleBody.cached(prefs, item).summary);
        LiveEdition replacement = edition(URL + "/next");
        replacement.cache(prefs);
        body.save(prefs, item);
        assertNull(ArticleBody.cached(prefs, item));
        assertNull(ArticleBody.cached(prefs, replacement));
        assertEquals(replacement.url, LiveEdition.cached(prefs, WINDOW).url);
        prefs.edit().remove(KEY).apply();
        body.save(prefs, item);
        assertNull(prefs.getString(KEY, null));
    }

    @Test public void articleFollowsExpiryTravelAndRememberSettings() throws JSONException {
        SharedPreferences prefs = testPreferences();
        LiveEdition item = edition(URL);
        ArticleBody body = ArticleBody.parse(response(URL, SUMMARY), item);
        item.cache(prefs);
        body.save(prefs, item);
        JSONObject cached = new JSONObject(prefs.getString(KEY, null));
        prefs.edit().putString(KEY, cached.put("expiresMs", 1).toString()).apply();
        assertNull(ArticleBody.cached(prefs, item));
        item.cache(prefs);
        body.save(prefs, item);
        prefs.edit().putString("city", "Osaka").apply();
        assertNull(ArticleBody.cached(prefs, item));
        prefs.edit().putString("city", "Kyoto").putBoolean("remember", false).apply();
        item.cache(prefs);
        body.save(prefs, item);
        assertNull(prefs.getString(KEY, null));
    }

    // Only methods used by LiveEdition and City. Android's JVM stubs have no backing store.
    private static SharedPreferences testPreferences() {
        Map<String,Object> values = new HashMap<>(Map.of("id", "k", "city", "Kyoto", "country", "JP", "zone", "Asia/Tokyo"));
        ClassLoader loader = ArticleBodyTest.class.getClassLoader();
        Object editor = Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.Editor.class},
                (self, method, args) -> {
                    switch (method.getName()) {
                        case "putString": case "putBoolean": values.put((String) args[0], args[1]); return self;
                        case "remove": values.remove(args[0]); return self;
                        case "apply": return null;
                        default: throw new AssertionError(method);
                    }
                });
        return (SharedPreferences) Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.class},
                (self, method, args) -> {
                    switch (method.getName()) {
                        case "getString": case "getBoolean": return values.getOrDefault(args[0], args[1]);
                        case "edit": return editor;
                        default: throw new AssertionError(method);
                    }
                });
    }
}
