package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Only reviewed lines. The offline picker follows the service with the history this phone knows. */
final class ThoughtLibrary {
    private static volatile ThoughtLibrary instance;
    private static final Set<String> OPTIONAL = new HashSet<>(Arrays.asList("business","rich-mindset","inventions"));
    private static final List<String> WARM = Arrays.asList("love","life","emotions","gentle");
    private final Map<String,String> archived = new HashMap<>();
    private final Map<String,Line> lines = new LinkedHashMap<>();

    static final class Line {
        final String id, text, category, style;
        final List<Integer> slots = new ArrayList<>();
        Line(JSONObject item) throws JSONException {
            id = item.getString("id");
            text = item.getString("text");
            category = item.getString("category");
            style = item.getString("style");
            JSONArray raw = item.getJSONArray("slots");
            for (int i=0; i<raw.length(); i++) slots.add(raw.getInt(i));
        }
    }

    ThoughtLibrary(JSONObject library) throws JSONException {
        if (!Boolean.FALSE.equals(library.opt("showUnreviewed"))) return;
        JSONArray items = library.getJSONArray("thoughts");
        for (int i=0; i<items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            if (!Boolean.TRUE.equals(item.opt("reviewed"))) continue;
            Line line = new Line(item);
            if (EditionThought.validId(line.id) && Arrays.asList(Edition.categories).contains(line.category)) {
                archived.put(line.id,line.text);
                if (Boolean.TRUE.equals(item.opt("active"))) lines.put(line.id,line);
            }
        }
    }

    private static synchronized ThoughtLibrary load(Context context) {
        if (instance != null) return instance;
        try (InputStream input = context.getAssets().open("thoughts.json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            for (int n; (n=input.read(chunk))!=-1;) bytes.write(chunk,0,n);
            instance = new ThoughtLibrary(new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)));
        } catch (IOException | JSONException badAsset) { return null; }
        return instance;
    }

    static String savedText(Context context, String id) {
        ThoughtLibrary copy = load(context);
        return copy == null ? null : copy.archived.get(id);
    }

    static String text(Context context, String id) {
        ThoughtLibrary copy = load(context);
        Line line = copy == null ? null : copy.lines.get(id);
        return line == null ? null : line.text;
    }

    static boolean allowed(String id, Set<String> selected) {
        for (String category : OPTIONAL)
            if (id.startsWith(category+"-") && !selected.contains(category)) return false;
        return true;
    }

    Line pick(long window, String style, Set<String> selected, List<String> recent, String last) {
        int slot = Math.floorMod(window,4);
        List<Line> choices = new ArrayList<>();
        Set<String> candidates = new HashSet<>();
        for (Line line : lines.values()) {
            if (!line.slots.contains(slot) || (OPTIONAL.contains(line.category) && !selected.contains(line.category))) continue;
            choices.add(line);
            candidates.add(line.id);
        }
        if (choices.isEmpty()) return null;
        for (String id : recent) if (candidates.size() > 1) candidates.remove(id);
        int start = (int)Math.floorMod(Math.floorDiv(window,4), (long)choices.size());
        Line best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int i=0; i<choices.size(); i++) {
            Line line = choices.get((i+start) % choices.size());
            if (!candidates.contains(line.id)) continue;
            int score = (WARM.contains(line.category) ? 4 : 0) + (selected.contains(line.category) ? 2 : 0)
                    + (line.style.equals(style) ? 1 : 0) - (line.id.equals(last) ? 8 : 0);
            if (score > bestScore) { bestScore = score; best = line; }
        }
        return best;
    }

    // Keep a bounded list of IDs, never actions or private writing. Replace the
    // current slot's temporary offline pick when the issued thought arrives.
    static void record(SharedPreferences prefs, long window, String id) {
        if (!prefs.getBoolean("remember",true)) return;
        String key = "rotation." + Math.floorMod(window,4);
        long previous = prefs.getLong("rotation.window",-1);
        if (previous == window && id.equals(prefs.getString("rotation.last",""))) return;
        List<String> ids = new ArrayList<>(Arrays.asList(prefs.getString(key,"").split(",")));
        if (previous == window && !ids.isEmpty()) ids.remove(0);
        ids.removeAll(Arrays.asList("",id));
        ids.add(0,id);
        int limit = instance == null ? 1 : instance.lines.size()+1;
        prefs.edit().putString(key,String.join(",",ids.subList(0,Math.min(ids.size(),limit))))
                .putLong("rotation.window",window).putString("rotation.last",id).apply();
    }

    static String forWindow(Context context, long window, LiveClient client) {
        ThoughtLibrary copy = load(context);
        SharedPreferences prefs = client.prefs;
        Set<String> categories = new EditionBook(prefs).categories();
        String last = prefs.getString("rotation.last","");
        if (copy != null && prefs.getLong("rotation.window",-1) == window && copy.lines.containsKey(last)
                && allowed(last,categories)) return copy.lines.get(last).text;
        String key = "rotation." + Math.floorMod(window,4);
        Line line = copy == null ? null : copy.pick(window,client.thoughtStyle(),categories,
                Arrays.asList(prefs.getString(key,"").split(",")),last);
        if (line == null) return "This hour asks nothing of you.";
        record(prefs,window,line.id);
        return line.text;
    }
}
