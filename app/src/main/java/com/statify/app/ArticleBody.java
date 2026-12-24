package com.statify.app;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;

/** A checked response belongs to exactly one story. No HTML or external navigation. */
final class ArticleBody {
    private static final Pattern UNSAFE = Pattern.compile(
            "[<>\\p{C}\\p{Zl}\\p{Zp}]|(?:https?:|www\\.|[a-z][a-z0-9+.-]*://)|\\]\\(|\\*\\*|^#",
            Pattern.CASE_INSENSITIVE);
    private final LiveEdition source;
    final String summary;
    final List<String> paragraphs;

    private static String checkedText(Object value, int min, int max, Set<String> used) throws JSONException {
        if (!(value instanceof String)) throw new JSONException("Missing article text");
        String text = (String) value;
        if (text.length() < min || text.length() > max || !text.equals(text.trim())
                || UNSAFE.matcher(text).find() || text.codePoints().noneMatch(Character::isLetter)
                || !used.add(text))
            throw new JSONException("Invalid article text");
        return text;
    }

    private ArticleBody(LiveEdition expected, Object url, Object intro, List<?> input) throws JSONException {
        // LiveEdition enforces HTTPS and rejects userinfo and custom ports.
        String host = URI.create(expected.url).getHost().toLowerCase(Locale.ROOT);
        if (!host.matches("[a-z0-9.-]+\\.[a-z][a-z0-9-]+") || host.endsWith(".internal")
                || host.endsWith(".local") || host.endsWith(".localhost")
                || !expected.url.equals(url) || expected.expiresMs <= System.currentTimeMillis()
                || input.size() < 5 || input.size() > 10)
            throw new JSONException("Invalid article");
        Set<String> used = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        used.add(expected.story.headline);
        summary = checkedText(intro, 60, 340, used);
        List<String> checked = new ArrayList<>();
        int length = 0;
        for (Object paragraph : input) {
            String text = checkedText(paragraph, 32, 650, used);
            checked.add(text);
            length += text.length();
        }
        if (length < 750) throw new JSONException("Incomplete article");
        source = expected;
        paragraphs = Collections.unmodifiableList(checked);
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
        Object paragraphs = article.get("paragraphs");
        if (!(paragraphs instanceof List)) throw new JSONException("Missing paragraphs");
        return new ArticleBody(expected, article.get("url"), article.get("summary"), (List<?>) paragraphs);
    }

    JSONObject json() throws JSONException {
        return new JSONObject().put("url", source.url).put("summary", summary)
                .put("paragraphs", new JSONArray(paragraphs));
    }

    static ArticleBody restore(JSONObject data, LiveEdition expected) {
        if (data == null) return null;
        try {
            JSONArray lines = data.getJSONArray("paragraphs");
            if (lines.length() > 10) return null;
            List<Object> input = new ArrayList<>();
            for (int i = 0; i < lines.length(); i++) input.add(lines.get(i));
            return new ArticleBody(expected, data.get("url"), data.get("summary"), input);
        } catch (JSONException ignored) {
            // A damaged optional body must not invalidate the edition itself.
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
