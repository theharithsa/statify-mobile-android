package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import org.json.*;

/** Local art and exact source pins. Only the authenticated calendar supplies reading text. */
final class ReaderCatalog {
    static final String KEY="reader.public.v1", UNTIL="reader.until.v1", WAVE="reader.wave.v1";
    static final List<String> IDS=Arrays.asList("physics","chemistry","biology","history","philosophy","art");
    static final List<String> SLOTS=Arrays.asList("morning","evening","extra");
    static boolean id(String id){return id!=null&&id.matches("(physics|chemistry|biology|history|philosophy|art)-[a-f0-9]{24}-001");}
    private static final ReaderCatalog EMPTY=new ReaderCatalog();
    private static String cached;
    private static ReaderCatalog last;
    final Map<String,Entry> rows=new LinkedHashMap<>();
    final Map<String,ReaderPack> packs=new LinkedHashMap<>();
    static final class Entry {
        final String id,category,day,text,slot,url;
        final ReaderPack pack;
        final JSONObject data;
        Entry(ReaderPack pack,JSONObject m,JSONObject item,String through)throws Exception{
            this.pack=pack;data=item;
            category=m.getString("category");
            id=item.getString("id");day=item.getString("day");text=item.getString("text");
            url=item.getString("url");slot=item.getString("slot");
            JSONArray pair=item.getJSONArray("reading");
            if(item.length()!=10||!id(id)||!id.startsWith(category+"-")||!category.equals(item.getString("category"))
                ||!pack.scene.equals(item.getString("scene"))||!pack.source.equals(item.getString("source"))
                ||!m.getString("url").equals(url)||!SLOTS.contains(slot)||!LocalDate.parse(day).toString().equals(day)
                ||day.compareTo(through)>0||pair.length()!=2||!safe(item.get("text"),60)||!safe(pair.get(0),550)
                ||!safe(pair.get(1),550)||!safe(item.get("close"),160)||!item.getString("close").endsWith("?"))
                throw new IOException();
        }
        private boolean safe(Object o,int max){
            if(!(o instanceof String))return false;
            String s=(String)o;
            return !s.trim().isEmpty()&&s.length()<=max&&!s.matches("(?s).*[<>\\p{Cntrl}].*");
        }
        PauseBook.Item pause(MainActivity a,long window){
            return a.pauses.item(Edition.id(window),id,text);
        }
        String credit(){return pack.source;}
    }
    private ReaderCatalog(){}
    static synchronized ReaderCatalog parse(Context ctx,String raw)throws Exception{
        if(raw.isEmpty())return EMPTY;
        if(raw.equals(cached))return last;
        if(raw.length()>850000)throw new IOException();
        JSONObject env=new JSONObject(raw);
        String through=env.getString("day");
        JSONArray list=env.getJSONArray("packs");
        if(env.length()!=3||env.getInt("version")!=1||list.length()>16)throw new IOException();
        LocalDate.parse(through);
        ReaderCatalog result=new ReaderCatalog();
        if(list.length()>0){
            StringBuilder text=new StringBuilder();
            try(BufferedReader r=new BufferedReader(new InputStreamReader(ctx.getAssets().open("reader/manifest.json"),"UTF-8"))){
                for(String line;(line=r.readLine())!=null;)text.append(line);
            }
            JSONArray manifests=new JSONArray(text.toString());
            for(int i=0;i<list.length();i++){
                JSONObject group=list.getJSONObject(i);String key=group.getString("category");
                if(!IDS.contains(key))continue;
                if(group.length()!=2||result.packs.containsKey(key))throw new IOException();
                JSONObject m=manifests.getJSONObject(IDS.indexOf(key));
                if(!key.equals(m.getString("category")))throw new IOException();
                ReaderPack pack=new ReaderPack(ctx,m);
                JSONArray items=group.getJSONArray("entries");
                if(items.length()>90)throw new IOException();
                for(int n=0;n<items.length();n++){
                    Entry e=new Entry(pack,m,items.getJSONObject(n),through);
                    if(result.rows.put(e.id,e)!=null)throw new IOException();
                }
                result.packs.put(key,pack);
            }
        }
        cached=raw;last=result;return result;
    }
    static ReaderCatalog get(Context ctx){
        SharedPreferences prefs=LiveClient.get(ctx).prefs;
        if(prefs.getLong(UNTIL,0)<=System.currentTimeMillis())return EMPTY;
        try{return parse(ctx,prefs.getString(KEY,""));}catch(Exception|OutOfMemoryError invalid){return EMPTY;}
    }
    static Entry find(Context ctx,String id){return id(id)?get(ctx).rows.get(id):null;}
    static String title(Context ctx,String id){
        Entry e=find(ctx,id);return e==null?null:e.text;
    }
    Entry entry(String category,long window,boolean extra){
        String slot=extra?"extra":Math.floorMod(window,4)==1?"morning":"evening";
        String day=Visits.date(window).toString();
        Entry best=null;
        for(Entry e:rows.values())if(e.category.equals(category)&&slot.equals(e.slot)&&e.day.compareTo(day)<=0&&
                (best==null||e.day.compareTo(best.day)>0))best=e;
        return best;
    }
    boolean ready(String category,long window){
        return entry(category,window,false)!=null&&entry(category,window,true)!=null;
    }
    Entry current(Set<String> choices,long window){
        if(choices.isEmpty())return null;
        if(choices.size()==1){
            String key=choices.iterator().next();
            return ready(key,window)?entry(key,window,false):null;
        }
        long tick=Math.floorDiv(window,4)*2+(Math.floorMod(window,4)==3?1:0);
        int index=Math.floorMod(tick,Math.max(3,choices.size()));
        if(choices.contains(SpaceFacts.TOPIC))index--;
        for(String key:IDS)if(choices.contains(key)&&index--==0)
            return ready(key,window)?entry(key,window,false):null;
        return null;
    }
}
