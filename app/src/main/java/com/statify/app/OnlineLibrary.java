package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.android.gms.tasks.Tasks;
import java.io.*;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** A public, immutable edition of the reader. Publication and temporary holds have independent clocks. */
final class OnlineLibrary {
    static final int BUNDLED_VERSION=4;
    static final int MAX_BYTES=1048576;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static volatile OnlineLibrary live;
    private static volatile Set<String> holds=Collections.emptySet();
    final int version;
    final JSONObject data;
    final Set<String> hidden=new HashSet<>(),keys=new HashSet<>();
    final Map<String,String> texts=new HashMap<>();
    private static boolean restored;
    private static String tag;
    private static OnlineLibrary disk;

    private static String field(JSONObject record,String name,int max) throws JSONException {
        String s=EditionThought.text(record,name,max);
        if(s.indexOf('<')>=0||s.indexOf('>')>=0||s.indexOf(0)>=0)throw new JSONException("Unsafe text");
        return s;
    }
    private void add(String kind,String id) throws JSONException {
        if(!id.matches("[a-z0-9][a-z0-9-]{0,79}")||!keys.add(kind+":"+id))throw new JSONException("Invalid or repeated key");
    }
    OnlineLibrary(String json,OnlineLibrary previous) throws JSONException {
        if(json.length()>MAX_BYTES)throw new JSONException("Too large");
        JSONTokener t=new JSONTokener(json);
        Object root=t.nextValue();
        if(!(root instanceof JSONObject))throw new JSONException("Object required");
        data=(JSONObject)root;
        if(t.nextClean()!=0||data.length()!=6)throw new JSONException("Unexpected content");
        version=Math.toIntExact(EditionThought.integer(data,"version"));
        if(version<1||previous!=null&&(version<previous.version ||
                (version==previous.version&&!data.toString().equals(previous.data.toString()))))
            throw new JSONException("Stale version");
        JSONObject source=data.getJSONObject("thoughts");
        if(!Boolean.FALSE.equals(source.get("showUnreviewed")))throw new JSONException("Not reviewed");
        JSONArray entries=source.getJSONArray("thoughts");
        for(int i=0;i<entries.length();i++){
            JSONObject o=entries.getJSONObject(i);
            String id=field(o,"id",64);
            add("thought",id);
            if(!EditionThought.validId(id)||!Boolean.TRUE.equals(o.get("reviewed"))||
                    !(o.get("active") instanceof Boolean)||!Arrays.asList(Edition.categories).contains(o.getString("category")))
                throw new JSONException("Invalid thought");
            texts.put(id,field(o,"text",320));
            if(!o.getBoolean("active"))hidden.add("thought:"+id);
            new ThoughtLibrary.Line(o);
        }
        JSONObject notes=data.getJSONObject("reflections");
        for(Iterator<String> it=notes.keys();it.hasNext();){
            String id=it.next(); add("reflection",id);
            JSONObject o=notes.getJSONObject(id);
            if(!field(o,"thought",320).equals(texts.get(id))||!Boolean.TRUE.equals(o.get("reviewed"))
                    ||!Reflection.valid(field(o,"reflection",5000)))throw new JSONException("Unpaired reflection");
        }
        Set<LocalDate> dates=new HashSet<>();
        JSONArray news=data.getJSONArray("mornings"),books=data.getJSONArray("wisdom");
        for(int i=0;i<news.length();i++){
            JSONObject entry=news.getJSONObject(i);
            GoodThing story=GoodThing.bundled(entry);add("news",story.id);
            if(!dates.add(LocalDate.parse(story.day)))throw new JSONException("Repeated date");
            safeLink(story.url);
        }
        for(int i=0;i<books.length();i++){
            JSONObject entry=books.getJSONObject(i);
            DailyCard.Wisdom book=new DailyCard.Wisdom(entry);
            add("wisdom",field(entry,"id",80));safeLink(book.url);
            for(String name:new String[]{"name","art","tradition","line","reference","translator","explanation"})
                field(entry,name,4000);
        }
        JSONArray off=data.getJSONArray("hidden");
        for(int i=0;i<off.length();i++){
            String key=off.getString(i);
            if(!keys.contains(key))throw new JSONException("Unknown withdrawal");
            hidden.add(key);
        }
        if(previous!=null&&!keys.containsAll(previous.keys)||texts.isEmpty()||news.length()==0||books.length()==0)
            throw new JSONException("Incomplete library");
    }
    private static void safeLink(String url) throws JSONException {
        java.net.URI link=java.net.URI.create(url);
        if(!"https".equals(link.getScheme())||link.getHost()==null||link.getUserInfo()!=null||link.getPort()!=-1)
            throw new JSONException("Invalid attribution");
    }
    static int version(){return live==null?BUNDLED_VERSION:live.version;}
    static JSONObject data(){return live==null?null:live.data;}
    static boolean hidden(String kind,String id) {
        String key=kind+":"+id;
        return holds.contains(key)||live!=null&&live.hidden.contains(key)||
                ("reflection".equals(kind)&&hidden("thought",id));
    }
    // The open reader may still be finishing an older copy. Never republish a held line.
    static synchronized boolean widgetHidden(Context app,String id){
        String key="thought:"+id;
        return hidden("thought",id) || disk!=null && (disk.hidden.contains(key) || !disk.texts.containsKey(id)) ||
                store(app).getStringSet("holds",Collections.emptySet()).contains(key);
    }
    static String resolve(String id,String fallback){
        if(hidden("thought",id))return null;
        OnlineLibrary copy=live;
        return copy==null?fallback:copy.texts.getOrDefault(id,fallback);
    }
    static String idFor(String text){
        OnlineLibrary copy=live;
        if(copy!=null)for(Map.Entry<String,String> row:copy.texts.entrySet())
            if(row.getValue().equals(text))return row.getKey();
        return "";
    }
    static void use(OnlineLibrary next,Set<String> block) {
        live=next;holds=Collections.unmodifiableSet(new HashSet<>(block));
        ThoughtLibrary.reset();DailyCard.reset();Reflection.reset();
    }
    static SharedPreferences store(Context app){
        return app.getSharedPreferences("editorial-public-v1",Context.MODE_PRIVATE);
    }
    static synchronized void restore(Context app){
        if(restored)return;
        restored=true;
        SharedPreferences p=store(app);
        try{
            String json=p.getString("copy",null);
            if(json!=null)disk=new OnlineLibrary(json,null);
            if(disk!=null&&disk.version<BUNDLED_VERSION)disk=null;
            tag=disk==null?null:p.getString("etag",null);
        }catch(JSONException|RuntimeException invalid){disk=null;tag=null;}
        use(disk,p.getStringSet("holds",Collections.emptySet()));
    }
    private static String read(HttpsURLConnection conn) throws IOException {
        if(conn.getContentLengthLong()>MAX_BYTES||
                !"application/json".equalsIgnoreCase(String.valueOf(conn.getContentType()).split(";")[0].trim()))
            throw new IOException("Unexpected response");
        try(InputStream stream=conn.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream()){
            byte[] bytes=new byte[8192];
            for(int n;(n=stream.read(bytes))!=-1;){
                if(b.size()+n>MAX_BYTES)throw new IOException("Too large");
                b.write(bytes,0,n);
            }
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(b.toByteArray())).toString();
        }
    }
    static synchronized void resetForTest(){
        if(!BuildConfig.DEBUG)throw new IllegalStateException();
        restored=false;tag=null;disk=null;use(null,Collections.emptySet());
    }
    private static final Object fetchLock=new Object();
    static void fetch(Context app){
        synchronized(fetchLock){download(app);}
    }
    private static void download(Context app){
        restore(app);
        HttpsURLConnection conn=null;
        try{
            conn=(HttpsURLConnection)new URL(StatifyEndpoint.LIBRARY).openConnection();
            conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);
            conn.setConnectTimeout(2500);conn.setReadTimeout(3000);
            conn.setRequestProperty("Accept","application/json");
            conn.setRequestProperty("Cache-Control","no-cache");
            if(tag!=null&&disk!=null)conn.setRequestProperty("If-None-Match",tag);
            if(conn.getResponseCode()!=200)return;
            String json=read(conn);
            OnlineLibrary next=new OnlineLibrary(json,disk);
            if(next.version<BUNDLED_VERSION)return;
            String nextTag=conn.getHeaderField("ETag");
            if(store(app).edit().putString("copy",json).putString("etag",nextTag).commit()){
                synchronized(OnlineLibrary.class){disk=next;tag=nextTag;}
                StatifyWidgets.refresh(app);
            }
        }catch(IOException|JSONException|RuntimeException invalid){ /* Keep the last complete revision. */ }
        finally{if(conn!=null)conn.disconnect();}
    }
    static synchronized boolean apply(Context app){
        Set<String> now=store(app).getStringSet("holds",Collections.emptySet());
        if((disk==live||disk!=null&&live!=null&&disk.version==live.version)&&now.equals(holds))return false;
        use(disk,now);StatifyWidgets.refresh(app);return true;
    }
    static void hold(Context app,String key){
        Set<String> next=new HashSet<>(store(app).getStringSet("holds",Collections.emptySet()));
        next.add(key);store(app).edit().putStringSet("holds",next).apply();
    }
    static void refresh(LiveClient client,Runnable done){
        if(!client.configured()||!client.active()||!Agreement.current(client.prefs))return;
        String user=client.uid();
        Tasks.call(worker,()->{
            fetch(client.app);
            try{
                Map<String,Object> reply=Tasks.await(client.call(StatifyEndpoint.REPORT_EDITION,
                        Collections.singletonMap("checkHidden",true)),4,TimeUnit.SECONDS);
                Object raw=reply.get("hidden");
                if(raw instanceof List && ((List<?>)raw).size()<=10000){
                    Set<String> next=new HashSet<>();
                    for(Object key:(List<?>)raw){
                        if(!(key instanceof String)||!((String)key).matches("(thought|reflection|wisdom|news):[a-z0-9-]{1,80}"))
                            return false;
                        next.add((String)key);
                    }
                    store(client.app).edit().putStringSet("holds",next).commit();
                }
            }catch(InterruptedException e){Thread.currentThread().interrupt();}
            catch(ExecutionException|TimeoutException|RuntimeException unavailable){ /* Offline. */ }
            return true;
        }).addOnCompleteListener(task->{if(user.equals(client.uid())&&client.active())done.run();});
    }
}
