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
    private static final String DETAIL = "The garden has two accessible paths.";
    private static final String HEADLINE = "A garden opens in Kyoto after six months of work on its paths and gates";
    private static final List<String> LINES = lines(5, 150);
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

    private static List<String> lines(int count, int length) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < count; i++) result.add(i + "x".repeat(length - 1));
        return result;
    }

    private static Map<String,Object> response(String url, Object lines) {
        return response(url, SUMMARY, lines);
    }

    private static Map<String,Object> response(String url, Object summary, Object lines) {
        return Map.of("article", Map.of("url", url, "summary", summary, "paragraphs", lines));
    }

    @Test public void acceptsPlainParagraphsInOrderAndNeverMutatesThem() throws JSONException {
        LiveEdition item = edition(URL);
        List<String> input = lines(5, 150);
        ArticleBody body = ArticleBody.parse(response(URL, input), item);
        assertEquals(SUMMARY, body.summary);
        assertEquals(input, body.paragraphs);
        input.clear();
        assertEquals(5, body.paragraphs.size());
        assertThrows(UnsupportedOperationException.class, () -> body.paragraphs.clear());
        ArticleBody restored = ArticleBody.restore(body.json(), item);
        assertEquals(body.summary, restored.summary);
        assertEquals(body.paragraphs, restored.paragraphs);
    }

    @Test public void enforcesSummaryParagraphCountAndAggregateBodyBoundaries() throws JSONException {
        LiveEdition item = edition(URL);
        for (int size : new int[]{60, 340}) {
            String intro = "a".repeat(size - 2) + "🌱";
            List<String> valid = lines(10, 100);
            valid.set(0, "b".repeat(32));
            valid.set(1, "c".repeat(650));
            assertEquals(intro, ArticleBody.parse(response(URL, intro, valid), item).summary);
        }
        for (Object bad : new Object[]{42, "a".repeat(59), "a".repeat(341), HEADLINE, LINES.get(4),
                LINES.get(2).toUpperCase(Locale.ROOT), "<b>" + SUMMARY + "</b>", SUMMARY + " https://news.example"}) {
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL, bad, LINES), item));
        }
        List<String> shortBody = lines(5, 150);
        shortBody.set(0, "x".repeat(149));
        for (List<String> invalid : List.of(shortBody, lines(4, 200), lines(11, 100))) {
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL, invalid), item));
        }
    }

    @Test public void oldSummaryOnlyCacheRetainsTheEditionForAnAuthenticatedReload() throws JSONException {
        LiveEdition base = edition(URL);
        JSONObject legacy = new JSONObject().put("url", URL).put("paragraphs", new org.json.JSONArray(lines(3, 300)));
        SharedPreferences prefs = testPreferences();
        prefs.edit().putString(KEY, new JSONObject(base.json).put("article", legacy).toString()).apply();
        LiveEdition stored = LiveEdition.cached(prefs, WINDOW);
        assertEquals(base.id, stored.id);
        assertNull(stored.article);
        assertNull(ArticleBody.cached(prefs, stored));
        assertThrows(JSONException.class, () -> ArticleBody.parse(Map.of("article",
                Map.of("url", URL, "paragraphs", LINES)), stored));
        ArticleBody.parse(response(URL, LINES), stored).save(prefs, stored);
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

    @Test public void rejectsWrongArticlePrivateHostMarkupAndMalformedText() throws JSONException {
        LiveEdition item = edition(URL);
        List<String> lines = LINES;
        assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL + "/other", lines), item));
        for (String url : List.of("https://localhost/item", "https://127.0.0.1/item", "https://foo.local/item")) {
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(url, lines), edition(url)));
        }
        for (Object invalid : new Object[]{42, " ", "a".repeat(31), "a".repeat(651), HEADLINE,
                SUMMARY.toUpperCase(Locale.ROOT), LINES.get(0), LINES.get(0).toUpperCase(Locale.ROOT),
                "bad\n" + DETAIL, "Read [this](news.example) here " + DETAIL, "https://news.example " + DETAIL,
                "**" + DETAIL + "**", "# " + DETAIL, "<em>Story</em>" + DETAIL, "Disguised\u202etext" + DETAIL}) {
            List<Object> bad = new ArrayList<>(lines);
            bad.add(invalid);
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL, bad), item));
        }
    }

    @Test public void embeddedArticleOpensImmediatelyAndRoundTripsWithTheEdition() throws JSONException {
        LiveEdition base = edition(URL);
        List<String> lines = LINES;
        JSONObject body = new JSONObject().put("url", URL).put("summary", SUMMARY)
                .put("paragraphs", new org.json.JSONArray(lines))
                .put("extra", "untrusted");
        JSONObject embedded = new JSONObject(base.json).put("article", body);
        LiveEdition received = new LiveEdition(embedded, WINDOW);
        assertEquals(SUMMARY, received.article.summary);
        assertEquals(lines, received.article.paragraphs);
        assertFalse(received.json.contains("untrusted"));
        SharedPreferences prefs = testPreferences();
        received.cache(prefs);
        assertEquals(lines, LiveEdition.cached(prefs, WINDOW).article.paragraphs);
        for (Object bad : new Object[]{42, body.put("url", URL + "/other"),
                new JSONObject().put("url", URL).put("paragraphs", "invalid"),
                new JSONObject().put("url", URL).put("paragraphs", new org.json.JSONArray(lines(3, 290)))}) {
            LiveEdition item = new LiveEdition(embedded.put("article", bad), WINDOW);
            assertNull(item.article);
            assertEquals(base.story.headline, item.story.headline);
            assertFalse(new JSONObject(item.json).has("article"));
        }
    }

    @Test public void cachedTextSurvivesRefreshButCannotResurrectAClearedOrReplacedStory() throws JSONException {
        SharedPreferences prefs = testPreferences();
        LiveEdition item = edition(URL);
        ArticleBody body = ArticleBody.parse(response(URL, LINES), item);
        body.save(prefs, item);
        assertNull(prefs.getString(KEY, null));
        item.cache(prefs);
        body.save(prefs, item);
        edition(URL).cache(prefs);
        assertEquals(body.paragraphs, ArticleBody.cached(prefs, item).paragraphs);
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
        ArticleBody body = ArticleBody.parse(response(URL, LINES), item);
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
