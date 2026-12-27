package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** The public calendar is independent of ThoughtLibrary and of a user's private writing. */
final class SpaceFacts {
    static final String TOPIC = "space";
    static final String CALENDAR = "universe.calendar.v1";
    static final String OPEN = "universe.open.v1";
    static final String PREVIEW = "universe.test";

    /** The text is AI-written, so it is credited to the writer and never to the agency whose pages it used. */
    static String credit(String source) {
        return "Written by AI, using "+source+" material";
    }

    static boolean preview(SharedPreferences prefs) {
        return BuildConfig.DEBUG && (BuildConfig.SPACE_PREVIEW || prefs.getBoolean(PREVIEW,false));
    }
    static boolean open(SharedPreferences prefs) {
        return preview(prefs) || prefs.getBoolean(OPEN,false);
    }
    static boolean only(Set<String> choices) {
        return choices.size()==1 && choices.contains(TOPIC);
    }
    static boolean mixed(Set<String> choices,long window) {
        if (choices.size()<2 || !choices.contains(TOPIC)) return false;
        long index = Math.floorDiv(window,4)*2 + (Math.floorMod(window,4)==3 ? 1 : 0);
        return Math.floorMod(index,Math.max(3,choices.size()))==0;
    }

    static final class Fact {
        final String id,slot,text,first,second,close,name,source,url,day;
        final SpaceScene scene;
        Fact(JSONObject f, boolean sample) throws Exception {
            id=f.getString("id");
            slot=f.getString("slot");
            text=f.getString("text").trim();
            JSONArray lines=f.getJSONArray("reading");
            first=lines.getString(0).trim();
            second=lines.getString(1).trim();
            close=f.getString("close").trim();
            name=f.optString("name");
            day=f.optString("day");
            source=f.getString("source");
            url=f.getString("url");
            URI link=new URI(url);
            String host=link.getHost();
            boolean nasa="NASA".equals(source) && ("science.nasa.gov".equals(host) || "www.nasa.gov".equals(host));
            boolean isro="ISRO".equals(source) && "www.isro.gov.in".equals(host);
            if(!"https".equals(link.getScheme()) || host==null || link.getUserInfo()!=null || link.getPort()!=-1 ||
                    !(sample ? host.endsWith(".nasa.gov") || host.equals("www.chandra.harvard.edu") || isro :
                            (nasa || isro) && !url.contains("apod") && f.optBoolean("reviewed")) ||
                    !id.matches("space-[a-z0-9-]{2,64}") || !slot.matches("morning|evening|far") ||
                    text.isEmpty() || text.length()>120 || first.isEmpty() || second.isEmpty() ||
                    first.length()+second.length()>1000 || close.isEmpty() || close.length()>160 ||
                    (slot.equals("far") && (name.isEmpty() || name.length()>32))) throw new IllegalArgumentException();
            if(!day.isEmpty()) LocalDate.parse(day);
            scene=SpaceScene.forKey(f.optString("scene",""));
        }
    }

    final List<Fact> facts=new ArrayList<>();
    SpaceFacts(Context app, SharedPreferences prefs) {
        boolean sample=preview(prefs);
        if(sample) {
            try(BufferedReader r=new BufferedReader(new InputStreamReader(
                    app.getAssets().open("space.json"),StandardCharsets.UTF_8))) {
                StringBuilder s=new StringBuilder();
                for(String line;(line=r.readLine())!=null;)s.append(line);
                load(s.toString(),true);
            }catch(Exception ignored){ /* An unavailable pack returns to the ordinary home. */ }
        } else if(open(prefs)) load(prefs.getString(CALENDAR,""),false);
    }
    SpaceFacts(String reviewedCalendar){load(reviewedCalendar,false);}

    private void load(String raw,boolean sample) {
        try {
            JSONArray list=new JSONObject(raw).getJSONArray("facts");
            for(int i=0;i<Math.min(list.length(),42);i++) {
                try {facts.add(new Fact(list.getJSONObject(i),sample));}
                catch(Exception invalid){ /* Isolate a malformed row. */ }
            }
        }catch(Exception ignored){facts.clear();}
    }
    Fact forWindow(long window,boolean far) {
        String slot=far?"far":Math.floorMod(window,4)==1?"morning":"evening";
        LocalDate date=Visits.date(window);
        List<Fact> fallback=new ArrayList<>();
        for(Fact f:facts)if(f.slot.equals(slot)){
            if(date.toString().equals(f.day))return f;
            if(f.day.isEmpty() || LocalDate.parse(f.day).isBefore(date))fallback.add(f);
        }
        return fallback.isEmpty()?null:fallback.get((int)Math.floorMod(date.toEpochDay(),(long)fallback.size()));
    }
}
