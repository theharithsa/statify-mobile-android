package com.statify.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;

/** Approved copy only. Unknown local safety uses the same gentle rotation as the server. */
final class ThoughtLibrary {
    private static volatile ThoughtLibrary instance;
    private final HashMap<String,String> text = new HashMap<>();
    private final ArrayList<String> morning = new ArrayList<>();
    private final ArrayList<String> evening = new ArrayList<>();

    private ThoughtLibrary(Context context) {
        try (InputStream input = context.getAssets().open("thoughts.json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            for (int n; (n=input.read(chunk))!=-1;) bytes.write(chunk,0,n);
            JSONObject library = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            if (library.optBoolean("showUnreviewed",true)) return;
            JSONArray items = library.getJSONArray("thoughts");
            for (int i=0; i<items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                if (!item.getBoolean("active") || !item.getBoolean("reviewed")) continue;
                String id=item.getString("id"), line=item.getString("text");
                text.put(id,line);
                if (!"gentle".equals(item.getString("tone"))) continue;
                JSONArray slots=item.getJSONArray("slots");
                for(int s=0;s<slots.length();s++) {
                    int slot=slots.getInt(s);
                    if(slot==1) morning.add(line);
                    if(slot==3) evening.add(line);
                }
            }
        } catch (IOException | JSONException badAsset) {
            text.clear(); morning.clear(); evening.clear();
        }
    }

    private static ThoughtLibrary load(Context context) {
        if (instance == null) synchronized (ThoughtLibrary.class) {
            if (instance == null) instance=new ThoughtLibrary(context);
        }
        return instance;
    }

    static String text(Context context, String id) {
        return load(context).text.get(id);
    }

    static String forWindow(Context context, long window, String style) {
        ThoughtLibrary copy=load(context);
        int slot=Math.floorMod(window,4);
        ArrayList<String> lines=slot==1 ? copy.morning : copy.evening;
        if (lines.isEmpty()) return "This moment asks nothing of you.";
        return lines.get((int)Math.floorMod(Math.floorDiv(window,4), (long)lines.size()));
    }
}
