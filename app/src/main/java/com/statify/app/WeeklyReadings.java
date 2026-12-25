package com.statify.app;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Add reviewed, append-only Firestore rows to a copy of the current Hosting revision. */
final class WeeklyReadings {
    static final String KEY="weeklyReadings";
    private static void require(boolean ok)throws JSONException{
        if(!ok)throw new JSONException("Invalid weekly publication");
    }
    private static void append(JSONArray target,JSONArray additions){
        for(int i=0;i<additions.length();i++)target.put(additions.opt(i));
    }
    private static void prefix(JSONArray old, JSONArray next)throws JSONException{
        require(next.length()>=old.length());
        for(int i=0;i<old.length();i++){
            JSONObject prior=old.getJSONObject(i),current=next.getJSONObject(i);
            require(prior.length()==current.length());
            for(Iterator<String> it=prior.keys();it.hasNext();){
                String k=it.next();
                require(prior.get(k).toString().equals(current.get(k).toString()));
            }
        }
    }
    static OnlineLibrary merge(OnlineLibrary base,String raw,OnlineLibrary prior)throws JSONException{
        require(base!=null&&raw!=null&&raw.getBytes(StandardCharsets.UTF_8).length<=192*1024);
        JSONObject next=new JSONObject(raw);
        int revision=Math.toIntExact(EditionThought.integer(next,"version"));
        require(revision>0&&next.length()==4);
        JSONArray thoughts=next.getJSONArray("thoughts"),books=next.getJSONArray("wisdom");
        JSONObject notes=next.getJSONObject("reflections");
        require(notes.length()==thoughts.length()&&books.length()+thoughts.length()>0);
        if(prior!=null&&prior.weekly>0){
            require(revision>prior.weekly);
            JSONObject before=new JSONObject(prior.additions);
            prefix(before.getJSONArray("thoughts"),thoughts);
            prefix(before.getJSONArray("wisdom"),books);
            JSONObject previous=before.getJSONObject("reflections");
            for(Iterator<String> it=previous.keys();it.hasNext();){
                String key=it.next();
                require(previous.getJSONObject(key).getString("reflection")
                        .equals(notes.getJSONObject(key).getString("reflection")));
            }
        }
        JSONObject combined=new JSONObject(base.data.toString());
        JSONArray rows=combined.getJSONObject("thoughts").getJSONArray("thoughts");
        JSONArray wisdom=combined.getJSONArray("wisdom");
        JSONObject target=combined.getJSONObject("reflections");
        for(int i=0;i<thoughts.length();i++){
            JSONObject row=thoughts.getJSONObject(i);
            String id=row.getString("id");
            require(!target.has(id)&&row.getBoolean("active")&&"ordinary".equals(row.getString("tone"))
                    &&!"gentle".equals(row.getString("category"))&&id.startsWith(row.getString("category")+"-"));
            target.put(id,notes.getJSONObject(id));
        }
        for(int i=0;i<books.length();i++){
            JSONObject book=books.getJSONObject(i);
            boolean match=false;
            for(int j=0;j<wisdom.length();j++){
                JSONObject seed=wisdom.getJSONObject(j);
                if(!seed.getString("art").equals(book.getString("art")))continue;
                for(String k:new String[]{"name","year","translator","sourceUrl","tradition"})
                    require(book.get(k).equals(seed.get(k)));
                match=true;break;
            }
            require(match);
        }
        append(rows,thoughts);append(wisdom,books);
        return new OnlineLibrary(combined.toString(),null,revision,raw);
    }
}
