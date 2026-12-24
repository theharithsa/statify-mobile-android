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

    @Test public void verifiedStoryWinsAndRetainsPublisherAndRegion() throws JSONException {
        Map<String,Object> item = reflection();
        item.put("topic", "nature");
        item.put("scope", "region");
        item.put("publisher", "Newsroom");
        item.put("url", "https://news.example/garden");
        item.put("headline", "A garden opens");
        item.put("publishedMs", System.currentTimeMillis() - 60000);
        Map<String,Object> data = response(reflection(), "retry");
        data.put("edition", item);
        EditionResult result = new EditionResult(data, CITY, WINDOW);
        assertTrue(result.edition.regional);
        assertEquals("Newsroom", result.edition.publisher);
        assertNull(result.reflection);
        assertFalse(result.retryable);
        item.put("zone", "Asia/Seoul");
        assertThrows(JSONException.class, () -> new EditionResult(data, CITY, WINDOW));
    }
}
