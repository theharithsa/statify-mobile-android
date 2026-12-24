package com.statify.app;

import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

/** Accept either envelope during a rolling upgrade. Never retain article fields. */
final class EditionResult {
    final EditionThought thought;

    EditionResult(Map<String,Object> result, City city, long window) throws JSONException {
        if (!result.containsKey("edition")) throw new JSONException("Missing edition");
        Object item = result.get("edition");
        if (JSONObject.NULL.equals(item)) item = result.get("reflection");
        thought = JSONObject.NULL.equals(item) ? null : new EditionThought(object(item), window);
        if (thought != null && !thought.matches(city)) throw new JSONException("City changed");
    }

    private static JSONObject object(Object value) throws JSONException {
        if (!(value instanceof Map)) throw new JSONException("Invalid response");
        return new JSONObject((Map<?,?>)value);
    }
}
