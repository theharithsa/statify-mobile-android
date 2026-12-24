package com.statify.app;

import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/** The only reusable text in the reader is a plain summary bound to its issued URL. */
final class ArticleBody {
    private static final Pattern UNSAFE = Pattern.compile(
            "[<>\\p{C}\\p{Zl}\\p{Zp}]|(?:https?:|www\\.|[a-z][a-z0-9+.-]*://)|\\]\\(|\\*\\*|^#",
            Pattern.CASE_INSENSITIVE);
    private final LiveEdition source;
    final String summary;

    private ArticleBody(LiveEdition expected, Object url, Object intro) throws JSONException {
        // LiveEdition already validates the source. A response cannot change its destination.
        if (!expected.url.equals(url) || expected.expiresMs <= System.currentTimeMillis())
            throw new JSONException("Invalid summary source");
        if (!(intro instanceof String)) throw new JSONException("Missing summary");
        String text = (String) intro;
        if (text.length() < 60 || text.length() > 600 || !text.equals(text.trim())
                || UNSAFE.matcher(text).find() || text.codePoints().noneMatch(Character::isLetter)
                || expected.story.headline.equalsIgnoreCase(text))
            throw new JSONException("Invalid summary");
        source = expected;
        summary = text;
    }

    static ArticleBody parse(Map<String,Object> response, LiveEdition expected) throws JSONException {
        if (response == null || !response.containsKey("article")) throw new JSONException("Missing article");
        Object value = response.get("article");
        if (JSONObject.NULL.equals(value)) {
            Object status = response.get("status");
            if ("pending".equals(status) || "unavailable".equals(status) || "retry".equals(status)) return null;
            throw new JSONException("Missing article status");
        }
        if (!(value instanceof Map)) throw new JSONException("Invalid article");
        Map<?,?> article = (Map<?,?>) value;
        return new ArticleBody(expected, article.get("url"), article.get("summary"));
    }

    JSONObject json() throws JSONException {
        return new JSONObject().put("url", source.url).put("summary", summary);
    }

    static ArticleBody restore(JSONObject data, LiveEdition expected) {
        if (data == null) return null;
        try {
            // Older editions also carried paragraphs. Keep only their checked lead.
            return new ArticleBody(expected, data.get("url"), data.get("summary"));
        } catch (JSONException ignored) {
            // Keep the edition and allow a protected summary retry.
            return null;
        }
    }

    private boolean matches(LiveEdition expected) {
        return expected != null && source.id.equals(expected.id) && source.url.equals(expected.url)
                && source.publishedMs == expected.publishedMs && source.publisher.equals(expected.publisher)
                && source.story.headline.equals(expected.story.headline) && source.sensitive == expected.sensitive
                && source.city.equals(expected.city) && source.country.equals(expected.country)
                && source.zone.equals(expected.zone) && Objects.equals(source.storyCity, expected.storyCity)
                && expected.expiresMs > System.currentTimeMillis() && source.expiresMs > System.currentTimeMillis();
    }

    static ArticleBody cached(SharedPreferences prefs, LiveEdition expected) {
        LiveEdition stored = LiveEdition.cached(prefs, expected.window);
        return stored != null && stored.article != null && stored.article.matches(expected) ? stored.article : null;
    }

    void save(SharedPreferences prefs, LiveEdition expected) {
        if (!matches(expected)) return;
        // Re-read the slot after network I/O. Never recreate cleared history or
        // overwrite a new story when the reader travelled during a request.
        LiveEdition stored = LiveEdition.cached(prefs, expected.window);
        if (matches(stored)) stored.write(prefs, this);
    }
}
