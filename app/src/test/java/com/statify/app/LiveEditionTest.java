package com.statify.app;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.*;

public class LiveEditionTest {
    private static final long WINDOW = EditionBook.window(LocalDate.parse("2026-12-24"), 1);

    private JSONObject fixture() throws JSONException {
        long now = System.currentTimeMillis();
        return new JSONObject()
                .put("localDate", "2026-12-24").put("slot", 1).put("editionId", "2026-12-24-1")
                .put("city", "Kyoto").put("zone", "Asia/Tokyo").put("country", "JP")
                .put("publishedMs", now - 120000).put("expiresMs", now + 3600000)
                .put("publisher", "Sample Journal").put("url", "https://news.example/events")
                .put("topic", "nature").put("sensitive", false)
                .put("headline", "A reading garden opens").put("thought", "Leave room for shade.");
    }

    @Test public void cacheOnlyContainsApprovedDisplayFields() throws JSONException {
        JSONObject input = fixture().put("uid", "private").put("token", "private")
                .put("body", "unlicensed").put("weather", new JSONObject()
                        .put("category", "mist").put("temperatureC", 21.7).put("location", "private"));
        LiveEdition current = new LiveEdition(input, WINDOW);
        LiveEdition copy = new LiveEdition(new JSONObject(current.json), WINDOW);
        assertEquals("22°  Mist", copy.weather);
        assertEquals("Sample Journal", copy.publisher);
        assertEquals("Nature", Edition.topics[copy.story.topic]);
        assertEquals("Kyoto", copy.city);
        assertEquals("Asia/Tokyo", copy.zone.getId());
        assertFalse(copy.json.contains("private"));
        assertFalse(copy.json.contains("unlicensed"));
        assertEquals(current.story.thought, copy.story.thought);
        assertEquals(current.url, copy.url);
    }

    @Test public void rejectConflictingWindowExpiryAndFields() throws JSONException {
        assertThrows(JSONException.class, () -> new LiveEdition(fixture(), WINDOW + 1));
        for (Object[] invalid : new Object[][] {
                {"editionId", "2026-12-24-2"}, {"slot", 1.5}, {"expiresMs", 1L},
                {"publishedMs", 0L}, {"sensitive", "false"}, {"topic", "unknown"},
                {"thought", "  "}, {"headline", "A".repeat(221)} }) {
            JSONObject input = fixture().put((String) invalid[0], invalid[1]);
            assertThrows((String) invalid[0], JSONException.class, () -> new LiveEdition(input, WINDOW));
        }
    }

    @Test public void requireHttpsPublisherWithoutCredentialsOrCustomPort() throws JSONException {
        for (String url : new String[]{"http://news.example/item", "file:///tmp/story",
                "https://name@news.example/item", "https://news.example:8080/item",
                "javascript:alert(0)", "intent://news.example/item", "https://name%40news.example/item",
                "https://news.example:/item", "https://news.example/", "https://news.example",
                "https://news.example/invalid path", "https://localhost/item", "https://127.0.0.1/item",
                "https://[::1]/item", "https://foo.local/item", "https://foo.internal/item",
                "https://demo.localhost/item"}) {
            assertThrows(url, JSONException.class, () -> new LiveEdition(fixture().put("url", url), WINDOW));
        }
    }

    @Test public void coverageScopeSurvivesRoundTripAndRestrictedTopicsDoNotTrain() throws JSONException {
        for (String scope : new String[]{"city", "city-general", "region"}) {
            LiveEdition item = new LiveEdition(fixture().put("scope", scope), WINDOW);
            LiveEdition copy = new LiveEdition(new JSONObject(item.json), WINDOW);
            assertEquals("region".equals(scope), copy.regional);
            assertEquals("city-general".equals(scope), copy.general);
            assertTrue(copy.eligible());
        }
        for (String topic : new String[]{"politics", "wellness"})
            assertFalse(new LiveEdition(fixture().put("topic", topic), WINDOW).eligible());
    }

    @Test public void sensitiveMarkerSurvivesMissingWeatherAndRoundTrip() throws JSONException {
        LiveEdition item = new LiveEdition(fixture().put("sensitive", true)
                .put("weather", new JSONObject().put("category", "mist").put("temperatureC", 99)), WINDOW);
        assertEquals("", item.weather);
        assertFalse(new JSONObject(item.json).has("weather"));
        EditionBook.Entry copy = new EditionBook.Entry(new LiveEdition(new JSONObject(item.json), WINDOW));
        assertTrue(copy.sensitive());
        assertFalse(item.eligible());
        assertEquals(1, copy.slot);
        assertEquals("edition.vote." + WINDOW, copy.voteKey());
    }
}
