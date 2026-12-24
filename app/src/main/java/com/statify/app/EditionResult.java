package com.statify.app;

import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

/** currentEdition response. Standalone copy is never a reportable story. */
final class EditionResult {
    final LiveEdition edition;
    final EditionThought reflection;
    final boolean retryable;

    EditionResult(Map<String, Object> result, City city, long window) throws JSONException {
        if (!result.containsKey("edition")) throw new JSONException("Missing edition");
        Object item = result.get("edition");
        Object line = result.get("reflection");
        if (!JSONObject.NULL.equals(item)) {
            edition = new LiveEdition(object(item), window);
            if (!edition.matches(city)) throw new JSONException("City changed");
            reflection = null;
            retryable = false;
        } else {
            edition = null;
            reflection = JSONObject.NULL.equals(line) ? null : new EditionThought(object(line), window);
            if (reflection != null && !reflection.matches(city)) throw new JSONException("City changed");
            // Before standalone reflections, quiet slots returned just {edition: null}.
            retryable = result.containsKey("newsStatus") && !"quiet".equals(result.get("newsStatus"));
        }
    }

    private static JSONObject object(Object value) throws JSONException {
        if (!(value instanceof Map)) throw new JSONException("Invalid response");
        return new JSONObject((Map<?,?>)value);
    }
}
