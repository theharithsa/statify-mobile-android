package com.statify.app;

import android.content.Context;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Only an exact, active thought can open its reviewed local companion. */
final class Reflection {
    private static final Map<String,String[]> entries = new HashMap<>();
    private static boolean loaded;

    static synchronized void reset(){loaded=false;entries.clear();}

    static boolean valid(String value) {
        return value!=null && value.endsWith("?") && value.indexOf('?')==value.length()-1
                && value.split("\\s+").length<=200 && value.contains("\n\n")
                && !value.contains("\n\n\n") && !value.contains("<");
    }

    static JSONObject catalog(Context context,JSONObject library) throws IOException,org.json.JSONException {
        if(library!=null)return library.getJSONObject("reflections");
        return asset(context,"reflections.json");
    }

    static JSONObject asset(Context context,String file) throws IOException,org.json.JSONException {
        try(BufferedReader in=new BufferedReader(new InputStreamReader(
                context.getAssets().open(file), StandardCharsets.UTF_8))){
            StringBuilder json=new StringBuilder();
            String row;
            while((row=in.readLine())!=null)json.append(row);
            return new JSONObject(json.toString());
        }
    }

    static synchronized String[] find(Context context,String thought){
        if(!loaded){
            loaded=true;
            try{
                JSONObject data=catalog(context,OnlineLibrary.data());
                PublishedReflections published=OnlineLibrary.reflections();
                Iterator<String> ids=data.keys();
                while(ids.hasNext()){
                    String id=ids.next();
                    JSONObject note=data.getJSONObject(id);
                    String line=ThoughtLibrary.text(context,id);
                    String text=note.optString("reflection","");
                    if(!OnlineLibrary.hidden("reflection",id)&&line!=null && line.equals(note.optString("thought")) &&
                            Boolean.TRUE.equals(note.opt("reviewed")) && valid(text))
                        entries.put(line,published==null?new String[]{id,text}:published.resolve(id,line,text));
                }
            }catch(IOException | org.json.JSONException invalid){entries.clear();}
        }
        return entries.get(thought);
    }
}
