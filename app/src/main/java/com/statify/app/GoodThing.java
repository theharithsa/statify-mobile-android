package com.statify.app;

import android.util.JsonReader;
import android.util.JsonToken;
import java.io.*;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

/** One verified public record. Never use downloaded strings as markup or navigation commands. */
final class GoodThing {
    static final String BYLINE = "Written and checked with AI by Statify";
    static final String DISCLAIMER = "NASA is not responsible for this summary’s accuracy.";
    static final int MAX_BYTES = 65536;
    private static final Pattern END = Pattern.compile("[.!?](?: |$)");
    final String id, day, title, text, source, url, interest;
    private final String record;

    private GoodThing(Map<String,String> fields) {
        id = fields.get("id");
        day = fields.get("date");
        title = fields.get("title");
        text = fields.get("text");
        source = fields.get("source");
        url = fields.get("url");
        interest = fields.get("interest");
        record = new JSONObject(fields).toString();
    }

    static GoodThing bundled(JSONObject record) throws org.json.JSONException {
        Map<String,String> fields=new LinkedHashMap<>();
        for(String field:Arrays.asList("id","date","interest","title","text","source","url"))
            fields.put(field,record.getString(field));
        if(!fields.get("id").matches("[a-z0-9][a-z0-9-]{0,79}")||!fields.get("url").startsWith("https://")
                ||!plain(fields.get("title"),1,90)||!plain(fields.get("text"),20,420))
            throw new org.json.JSONException("Invalid local card");
        return new GoodThing(fields);
    }
    String copy() { return "{\"enabled\":true,\"items\":[" + record + "]}"; }

    private static boolean plain(String s, int min, int max) {
        if (s == null || s.length() > max * 2 || !s.equals(s.trim())) return false;
        int count = s.codePointCount(0,s.length());
        return count >= min && count <= max && s.codePoints().noneMatch(c ->
                c == '<' || c == '>' || Character.isISOControl(c) ||
                Character.getType(c) == Character.FORMAT || Character.getType(c) == Character.SURROGATE ||
                Character.getType(c) == Character.PRIVATE_USE || !Character.isDefined(c) ||
                (c != ' ' && (Character.isSpaceChar(c) || Character.isWhitespace(c))));
    }

    static boolean valid(Map<String,String> f) {
        if (f.size() != 8 || !plain(f.get("title"),1,90) || !plain(f.get("quote"),10,350)
                || !plain(f.get("text"),20,420) || !"NASA".equals(f.get("source"))
                || !Arrays.asList("science","nature","people").contains(f.get("interest"))) return false;
        String link = f.get("url"), id = f.get("id"), date = f.get("date"), text = f.get("text");
        if (id == null || id.startsWith("jan27-") || !id.matches("[a-z0-9][a-z0-9-]{2,63}") || link == null || link.length() > 512
                || !link.matches("https://science\\.nasa\\.gov/earth/earth-observatory/[a-z0-9-]+/")
                || link.endsWith("/image-of-the-day/") || date == null ||
                !date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || date.startsWith("0000")) return false;
        try { LocalDate.parse(date); }
        catch (java.time.DateTimeException bad) { return false; }
        int count = 0;
        Matcher end = END.matcher(text);
        while (end.find()) count++;
        return count >= 2 && count <= 3 && ".!?".indexOf(text.charAt(text.length()-1)) >= 0;
    }

    // Reject the entire batch when even a different day's item is malformed.
    static GoodThing read(byte[] bytes, LocalDate day) {
        if (bytes == null || bytes.length > MAX_BYTES) return null;
        try {
            String data = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            try (JsonReader reader = new JsonReader(new StringReader(data))) {
                Boolean enabled = null;
                boolean items = false;
                GoodThing result = null;
                reader.beginObject();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    if ("enabled".equals(name) && enabled == null && reader.peek() == JsonToken.BOOLEAN) {
                        enabled = reader.nextBoolean();
                    } else if ("items".equals(name) && !items) {
                        items = true;
                        reader.beginArray();
                        String previous = "";
                        int size = 0;
                        Set<String> seen = new HashSet<>();
                        while (reader.hasNext()) {
                            if (++size > 7) return null;
                            Map<String,String> fields = new HashMap<>();
                            reader.beginObject();
                            while (reader.hasNext()) {
                                String key = reader.nextName();
                                if (fields.size() == 8 || fields.containsKey(key) || reader.peek() != JsonToken.STRING)
                                    return null;
                                fields.put(key,reader.nextString());
                            }
                            reader.endObject();
                            if (!valid(fields) || previous.compareTo(fields.get("date")) >= 0) return null;
                            previous = fields.get("date");
                            for (String field : Arrays.asList("id","url","title","text")) {
                                String value = Normalizer.normalize(fields.get(field),Normalizer.Form.NFKC)
                                        .toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT).replaceAll(" +"," ");
                                if (!seen.add(field + "=" + value)) return null;
                            }
                            if (day == null || previous.equals(day.toString())) result = new GoodThing(fields);
                        }
                        reader.endArray();
                        if (day == null && size != 1) return null;
                    } else return null;
                }
                reader.endObject();
                return Boolean.TRUE.equals(enabled) && reader.peek() == JsonToken.END_DOCUMENT ? result : null;
            }
        } catch (IOException | RuntimeException bad) { return null; }
    }

    static byte[] download() throws IOException {
        HttpsURLConnection connection = (HttpsURLConnection) new URL(StatifyEndpoint.GOOD_THINGS).openConnection();
        try {
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setRequestProperty("Accept","application/json");
            connection.setRequestProperty("Cache-Control","no-cache");
            if (connection.getResponseCode() != 200 || connection.getContentLengthLong() > MAX_BYTES ||
                    !"application/json".equalsIgnoreCase(String.valueOf(connection.getContentType()).split(";")[0].trim()))
                return null;
            try (InputStream stream = connection.getInputStream()) {
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int n;
                while ((n = stream.read(chunk)) != -1) {
                    if (buffer.size() + n > MAX_BYTES) return null;
                    buffer.write(chunk,0,n);
                }
                return buffer.toByteArray();
            }
        } finally { connection.disconnect(); }
    }
}
