package com.statify.app;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

public class EditionResultTest {
    private static final City CITY = new City("k", "Kyoto", "JP", "Asia/Tokyo");
    private static final long WINDOW = EditionBook.window(LocalDate.parse("2026-12-24"), 1);

    private Map<String,Object> reflection() {
        Map<String,Object> fields = new HashMap<>();
        fields.put("localDate", "2026-12-24");
        fields.put("slot", 1);
        fields.put("editionId", "2026-12-24-1");
        fields.put("city", CITY.city);
        fields.put("country", CITY.country);
        fields.put("zone", CITY.zone);
        fields.put("expiresMs", System.currentTimeMillis() + 60000);
        fields.put("sensitive", false);
        fields.put("thought", "A quiet start can leave room to notice more.");
        return fields;
    }

    private Map<String,Object> response(Map<String,Object> reflection, String status) {
        Map<String,Object> data = new HashMap<>();
        data.put("edition", null);
        data.put("reflection", reflection);
        data.put("newsStatus", status);
        return data;
    }

    @Test public void legacyEmptyResponsesKeepTheLocalLine() throws JSONException {
        for (Object nothing : new Object[]{null, JSONObject.NULL}) {
            EditionResult result = new EditionResult(Collections.singletonMap("edition", nothing), CITY, WINDOW);
            assertNull(result.edition);
            assertNull(result.reflection);
            assertFalse(result.retryable);
        }
        assertThrows(JSONException.class, () -> new EditionResult(Collections.emptyMap(), CITY, WINDOW));
    }

    @Test public void statusAndSensitivityAreIndependentOfTheStory() throws JSONException {
        for (String status : new String[]{"quiet", "retry", "unavailable"}) {
            for (boolean sensitive : new boolean[]{true, false}) {
                Map<String,Object> fields = reflection();
                fields.put("sensitive", sensitive);
                EditionResult result = new EditionResult(response(fields, status), CITY, WINDOW);
                assertNull(result.edition);
                assertEquals(fields.get("thought"), result.reflection.thought);
                assertEquals(sensitive, result.reflection.sensitive);
                assertEquals(!status.equals("quiet"), result.retryable);
            }
        }
    }

    @Test public void wrongCitySlotZoneOrMalformedTextCannotReplaceTheLocalLine() {
        for (Object[] bad : new Object[][]{
                {"slot", 2}, {"editionId", "2026-12-24-2"}, {"city", "Tokyo"},
                {"zone", "Asia/Seoul"}, {"country", "KR"}, {"expiresMs", 1L},
                {"sensitive", null}, {"sensitive", "false"}, {"thought", " "},
                {"thought", "x".repeat(321)}}) {
            Map<String,Object> fields = reflection();
            fields.put((String) bad[0], bad[1]);
            assertThrows((String) bad[0], JSONException.class, () ->
                    new EditionResult(response(fields, "quiet"), CITY, WINDOW));
        }
        assertThrows(JSONException.class, () ->
                new EditionResult(response(reflection(), "quiet"), CITY, WINDOW + 1));
    }

    private Map<String,Object> regionalStory() {
        Map<String,Object> item = reflection();
        item.put("topic", "nature");
        item.put("scope", "region");
        item.put("publisher", "Newsroom");
        item.put("url", "https://news.example/garden");
        item.put("headline", "A garden opens");
        item.put("publishedMs", System.currentTimeMillis() - 60000);
        return item;
    }

    @Test public void nearbyCityAndDistanceSurviveCacheWithoutChangingTheHomeEdition() throws JSONException {
        for (int distance : new int[]{1, 20, 200}) {
            Map<String,Object> item = regionalStory();
            item.put("storyCity", "大津市");
            item.put("distanceKm", (double) distance);
            item.put("weather", Map.of("category", "mist", "temperatureC", 21));
            LiveEdition current = new EditionResult(Collections.singletonMap("edition", item), CITY, WINDOW).edition;
            for (LiveEdition story : new LiveEdition[]{current, new LiveEdition(new JSONObject(current.json), WINDOW)}) {
                assertTrue(story.matches(CITY));
                assertEquals("21°  Mist", story.weather);
                assertEquals("Newsroom", story.publisher);
                assertTrue(story.regional);
                assertEquals("大津市", story.storyCity);
                assertEquals(distance, story.distanceKm);
            }
        }
    }

    @Test public void nearbyMetadataMustBeCompleteAndValidOnRegionalStoriesOnly() {
        for (Object[] bad : new Object[][]{
                {"storyCity", null}, {"distanceKm", null}, {"storyCity", JSONObject.NULL},
                {"storyCity", "  "}, {"storyCity", "Kyoto"}, {"storyCity", "Osaka\nKyoto"},
                {"storyCity", 5}, {"storyCity", "x".repeat(129)}, {"distanceKm", "20"},
                {"distanceKm", 0}, {"distanceKm", 201}, {"distanceKm", 1.5},
                {"scope", "city"}, {"scope", "city-general"}, {"scope", null}}) {
            Map<String,Object> item = regionalStory();
            item.put("storyCity", "Otsu");
            item.put("distanceKm", 10);
            if (bad[1] == null) item.remove(bad[0]);
            else item.put((String) bad[0], bad[1]);
            assertThrows(Arrays.toString(bad), JSONException.class, () ->
                    new EditionResult(Collections.singletonMap("edition", item), CITY, WINDOW));
        }
    }

    @Test public void verifiedStoryWinsAndRetainsPublisherAndRegion() throws JSONException {
        Map<String,Object> item = regionalStory();
        Map<String,Object> data = response(reflection(), "retry");
        data.put("edition", item);
        EditionResult result = new EditionResult(data, CITY, WINDOW);
        assertTrue(result.edition.regional);
        assertNull(result.edition.storyCity);
        assertFalse(new JSONObject(result.edition.json).has("distanceKm"));
        assertEquals("Newsroom", result.edition.publisher);
        assertNull(result.reflection);
        assertFalse(result.retryable);
        item.put("zone", "Asia/Seoul");
        assertThrows(JSONException.class, () -> new EditionResult(data, CITY, WINDOW));
    }
}
