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
    private static final String LEAD = "A public garden has reopened in the city.";
    private static final String DETAIL = "The garden has two accessible paths.";
    private static final long WINDOW = EditionBook.window(LocalDate.parse("2026-12-24"), 1);
    private static final String KEY = LiveEdition.CACHE + WINDOW;

    private static LiveEdition edition(String url) throws JSONException {
        JSONObject data = new JSONObject().put("editionId", "2026-12-24-1")
                .put("localDate", "2026-12-24").put("slot", 1).put("city", "Kyoto")
                .put("country", "JP").put("zone", "Asia/Tokyo")
                .put("topic", "nature").put("sensitive", false).put("publisher", "Newsroom")
                .put("url", url).put("headline", "A garden opens").put("thought", "A quiet start.")
                .put("publishedMs", 12345L).put("expiresMs", System.currentTimeMillis() + 60000);
        return new LiveEdition(data, WINDOW);
    }

    private static Map<String,Object> response(String url, Object lines) {
        return Map.of("article", Map.of("url", url, "paragraphs", lines));
    }

    @Test public void acceptsPlainParagraphsInOrderAndNeverMutatesThem() throws JSONException {
        LiveEdition item = edition(URL);
        List<String> input = new ArrayList<>(List.of(LEAD, DETAIL, "The garden hosts a walk on Sunday at ルート 1.", "More trees will be planted in spring."));
        ArticleBody body = ArticleBody.parse(response(URL, input), item);
        assertEquals(input, body.paragraphs);
        input.clear();
        assertEquals(4, body.paragraphs.size());
        assertThrows(UnsupportedOperationException.class, () -> body.paragraphs.clear());
        assertEquals(body.paragraphs, ArticleBody.restore(body.json(), item).paragraphs);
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
        List<String> lines = List.of(LEAD, DETAIL);
        assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL + "/other", lines), item));
        for (String url : List.of("https://localhost/item", "https://127.0.0.1/item", "https://foo.local/item")) {
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(url, lines), edition(url)));
        }
        for (Object invalid : new Object[]{LEAD, List.of(LEAD), List.of(LEAD, LEAD), List.of(LEAD, LEAD.toUpperCase(Locale.ROOT)),
                List.of(LEAD, DETAIL, "third", "fourth", "fifth"), List.of(LEAD, 42),
                List.of(LEAD, " "), List.of(LEAD, "Too short."), List.of(LEAD, "a".repeat(651)), List.of(LEAD, "bad\n" + DETAIL),
                List.of(LEAD, "Read [this](news.example) here " + DETAIL), List.of(LEAD, "https://news.example " + DETAIL),
                List.of(LEAD, "**" + DETAIL + "**"), List.of(LEAD, "# " + DETAIL),
                List.of(LEAD, "<em>Story</em>" + DETAIL), List.of(LEAD, "Disguised\u202etext" + DETAIL)}) {
            assertThrows(JSONException.class, () -> ArticleBody.parse(response(URL, invalid), item));
        }
    }

    @Test public void embeddedArticleOpensImmediatelyAndRoundTripsWithTheEdition() throws JSONException {
        LiveEdition base = edition(URL);
        List<String> lines = List.of(LEAD, DETAIL);
        JSONObject body = new JSONObject().put("url", URL).put("paragraphs", new org.json.JSONArray(lines))
                .put("extra", "untrusted");
        JSONObject embedded = new JSONObject(base.json).put("article", body);
        LiveEdition received = new LiveEdition(embedded, WINDOW);
        assertEquals(lines, received.article.paragraphs);
        assertFalse(received.json.contains("untrusted"));
        SharedPreferences prefs = testPreferences();
        received.cache(prefs);
        assertEquals(lines, LiveEdition.cached(prefs, WINDOW).article.paragraphs);
        for (Object bad : new Object[]{42, body.put("url", URL + "/other"),
                new JSONObject().put("url", URL).put("paragraphs", "invalid"),
                new JSONObject().put("url", URL).put("paragraphs", new org.json.JSONArray(List.of(LEAD, LEAD)))}) {
            LiveEdition item = new LiveEdition(embedded.put("article", bad), WINDOW);
            assertNull(item.article);
            assertEquals(base.story.headline, item.story.headline);
            assertFalse(new JSONObject(item.json).has("article"));
        }
    }

    @Test public void cachedTextSurvivesRefreshButCannotResurrectAClearedOrReplacedStory() throws JSONException {
        SharedPreferences prefs = testPreferences();
        LiveEdition item = edition(URL);
        ArticleBody body = ArticleBody.parse(response(URL, List.of(LEAD, DETAIL)), item);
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
        ArticleBody body = ArticleBody.parse(response(URL, List.of(LEAD, DETAIL)), item);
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
