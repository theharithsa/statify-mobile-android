package com.statify.app;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A complete public replacement set, independent of the thought library and local writing. */
final class PublishedReflections {
    static final String KEY = "publishedReflections";
    final int version;
    final String digest, tag;
    private final SortedMap<String,String[]> notes = new TreeMap<>();
    private final SortedSet<String> removed = new TreeSet<>();

    private static void require(boolean valid) throws JSONException {
        if (!valid) throw new JSONException("Invalid reviewed reflection set");
    }

    PublishedReflections(JSONObject data, JSONObject existing, int libraryVersion,
                         PublishedReflections previous) throws JSONException {
        require(data.length()==8 && data.toString().getBytes(StandardCharsets.UTF_8).length<=400*1024);
        version = Math.toIntExact(EditionThought.integer(data,"version"));
        int base = Math.toIntExact(EditionThought.integer(data,"libraryVersion"));
        digest = EditionThought.text(data,"contentDigest",64);
        tag = EditionThought.text(data,"tag",64);
        require(version>0 && base>0 && base<=libraryVersion && digest.matches("[a-f0-9]{64}"));
        require(previous==null || version>previous.version ||
                (version==previous.version && digest.equals(previous.digest)));
        JSONObject reviews = data.getJSONObject("reviews");
        require("published".equals(data.get("status")) && reviews.length()==2 &&
                "PASS".equals(reviews.get("editor")) && "PASS".equals(reviews.get("independent")));
        JSONArray gone = data.getJSONArray("removed");
        for (int i=0;i<gone.length();i++) {
            require(gone.get(i) instanceof String);
            String id = gone.getString(i);
            require(EditionThought.validId(id) && existing.has(id) && removed.add(id));
        }
        JSONObject rows = data.getJSONObject("reflections");
        for (Iterator<String> it=rows.keys(); it.hasNext();) {
            String id = it.next();
            JSONObject row = rows.getJSONObject(id);
            require(EditionThought.validId(id) && !removed.contains(id) && row.length()==4 &&
                    Boolean.TRUE.equals(row.get("reviewed")));
            String title = EditionThought.text(row,"thought",320);
            String text = EditionThought.text(row,"reflection",2500);
            String source = EditionThought.text(row,"sourceUrl",128);
            JSONObject pair = existing.getJSONObject(id);
            require(Boolean.TRUE.equals(pair.get("reviewed")) && title.equals(pair.get("thought")) &&
                    Reflection.valid(text) && text.equals(text.trim()) &&
                    !text.replace('\n',' ').matches("(?is).*(?:[\\p{Cc}\\p{Cf}<>]|https?:|www\\.).*") &&
                    ("https://statify.today/library.json".equals(source) ||
                            source.matches("https://(?:www\\.)?gutenberg\\.org/ebooks/[1-9][0-9]{0,7}")));
            notes.put(id,new String[]{id,text,source,title});
        }
        // Same ordering as the server. The tag changes when a held row is omitted or restored.
        List<String> projection = new ArrayList<>(Arrays.asList(digest,Integer.toString(version),Integer.toString(base)));
        projection.addAll(removed);
        projection.add("");
        for (String[] row : notes.values()) Collections.addAll(projection,row[0],row[3],row[1],row[2]);
        require(tag.equals(ThoughtLibrary.digest(String.join("\0",projection))));
    }

    Set<String> ids() { return Collections.unmodifiableSet(notes.keySet()); }

    boolean removed(String id) { return removed.contains(id); }

    String[] resolve(String id, String title, String bundled) {
        if (removed.contains(id)) return null;
        String[] row = notes.get(id);
        if (row!=null && row[3].equals(title)) return new String[]{id,row[1],row[2]};
        return new String[]{id,bundled};
    }
}
