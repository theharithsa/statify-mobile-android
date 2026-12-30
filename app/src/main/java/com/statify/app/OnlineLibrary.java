package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.functions.FirebaseFunctionsException;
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
    static final int BUNDLED_VERSION=6;
    static final int MAX_BYTES=1048576;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static volatile OnlineLibrary live;
    // Available before first fetch and across cache resets. A seed key only
    // withdraws that card. Later reviewed passages have separate IDs.
    private static final Set<String> BUNDLED_HOLDS=Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "thought:emotions-052",
            "thought:emotions-014",
            "thought:emotions-037",
            "thought:emotions-098",
            "thought:love-045",
            "thought:love-051",
            "thought:love-065",
            "wisdom:wisdom-door",
            "wisdom:wisdom-moon",
            "wisdom:wisdom-pool",
            "wisdom:wisdom-web")));
    private static volatile Set<String> holds=Collections.emptySet();
    final int version,weekly;
    final String additions;
    final JSONObject data;
    final Set<String> hidden=new HashSet<>(),keys=new HashSet<>();
    final Map<String,String> texts=new HashMap<>();
    private static boolean restored;
    private static String tag;
    private static volatile OnlineLibrary disk;
    private static OnlineLibrary hosted;
    private static volatile PublishedReflections pendingNotes, liveNotes;
    static PublishedReflections reflections(){return liveNotes;}

    private static String field(JSONObject record,String name,int max) throws JSONException {
        String s=EditionThought.text(record,name,max);
        if(s.indexOf('<')>=0||s.indexOf('>')>=0||s.indexOf(0)>=0)throw new JSONException("Unsafe text");
        return s;
    }
    private void add(String kind,String id) throws JSONException {
        if(!id.matches("[a-z0-9][a-z0-9-]{0,79}")||!keys.add(kind+":"+id))throw new JSONException("Invalid or repeated key");
    }
    OnlineLibrary(String json,OnlineLibrary previous) throws JSONException {
        this(json,previous,0,null);
    }
    OnlineLibrary(String json,OnlineLibrary previous,int revision,String raw) throws JSONException {
        weekly=revision;additions=raw;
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
        PublishedReflections notes=liveNotes;
        return BUNDLED_HOLDS.contains(key)||holds.contains(key)||live!=null&&live.hidden.contains(key)||
                ("reflection".equals(kind)&&(hidden("thought",id)||notes!=null&&notes.removed(id)));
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
        liveNotes=pendingNotes;live=next;holds=Collections.unmodifiableSet(new HashSet<>(block));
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
        hosted=disk;
        if(hosted!=null&&p.contains(WeeklyReadings.KEY))try{
            disk=WeeklyReadings.merge(hosted,p.getString(WeeklyReadings.KEY,null),null);
        }catch(JSONException|RuntimeException ignored){ /* Retry from revision zero. */ }
        try{
            // Start offline with the exact reviewed source links from the public release.
            // A newer validated Firestore revision (including removals) always wins.
            pendingNotes=reviewed(app,Reflection.asset(app,"published-reflections.json"));
        }catch(IOException|JSONException|RuntimeException invalid){pendingNotes=null;}
        try{
            String saved=p.getString(PublishedReflections.KEY,null);
            if(saved!=null)pendingNotes=reviewed(app,new JSONObject(saved));
        }catch(IOException|JSONException|RuntimeException invalid){ /* Keep the verified bundled revision. */ }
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
        restored=false;tag=null;hosted=null;disk=null;pendingNotes=null;use(null,Collections.emptySet());
    }
    // Public rollout only. Never send a flag, key, usage choice or identifier to Hosting.
    // No persistent enrolment capability on a stale or offline installation.
    private static volatile long backupUntil;
    static void backupHeader(String header){
        backupUntil="restore-verified-v4".equals(header)
                ? android.os.SystemClock.elapsedRealtime()+30*60_000L : 0;
    }
    static boolean backupAvailable(){
        return backupUntil>android.os.SystemClock.elapsedRealtime();
    }
    private static final Object fetchLock=new Object();
    static boolean fetch(Context app){
        synchronized(fetchLock){return download(app);}
    }
    private static boolean download(Context app){
        restore(app);
        HttpsURLConnection conn=null;
        try{
            conn=(HttpsURLConnection)new URL(StatifyEndpoint.LIBRARY).openConnection();
            conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);
            conn.setConnectTimeout(2500);conn.setReadTimeout(3000);
            conn.setRequestProperty("Accept","application/json");
            conn.setRequestProperty("Cache-Control","no-cache");
            if(tag!=null&&disk!=null)conn.setRequestProperty("If-None-Match",tag);
            int status=conn.getResponseCode();
            if(status==304&&disk!=null&&tag!=null){
                backupHeader(conn.getHeaderField("X-Statify-Backup"));
                return true;
            }
            if(status!=200)return false;
            String json=read(conn);
            OnlineLibrary next=new OnlineLibrary(json,hosted);
            if(next.version<BUNDLED_VERSION)return false;
            String nextTag=conn.getHeaderField("ETag");
            if(disk!=null&&next.version==disk.version&&Objects.equals(tag,nextTag)){
                backupHeader(conn.getHeaderField("X-Statify-Backup"));
                return true;
            }
            if(store(app).edit().putString("copy",json).putString("etag",nextTag).commit()){
                synchronized(OnlineLibrary.class){
                    hosted=next;tag=nextTag;
                    disk=next;
                    String stored=store(app).getString(WeeklyReadings.KEY,null);
                    if(stored!=null)try{disk=WeeklyReadings.merge(next,stored,null);}
                    catch(JSONException|RuntimeException ignored){ /* Base corrections take precedence. */ }
                }
                backupHeader(conn.getHeaderField("X-Statify-Backup"));
                StatifyWidgets.refresh(app);
                return true;
            }
        }catch(IOException|JSONException|RuntimeException invalid){ /* Keep the last complete revision. */ }
        finally{if(conn!=null)conn.disconnect();}
        return false;
    }
    static synchronized boolean apply(Context app){
        Set<String> now=store(app).getStringSet("holds",Collections.emptySet());
        if((disk==live||disk!=null&&live!=null&&disk.version==live.version&&disk.weekly==live.weekly)&&now.equals(holds)&&pendingNotes==liveNotes)return false;
        use(disk,now);StatifyWidgets.refresh(app);return true;
    }
    static void hold(Context app,String key){
        Set<String> next=new HashSet<>(store(app).getStringSet("holds",Collections.emptySet()));
        next.add(key);store(app).edit().putStringSet("holds",next).apply();
    }
    private static PublishedReflections reviewed(Context app,JSONObject payload) throws IOException,JSONException {
        JSONObject pairs=Reflection.catalog(app,disk==null?null:disk.data);
        return new PublishedReflections(payload,pairs,disk==null?BUNDLED_VERSION:disk.version,pendingNotes);
    }
    // The public explanation set has its own revision clock. A bad set never blocks safety holds.
    static synchronized boolean acceptCheck(Context app,Set<String> block,Object payload){
        SharedPreferences.Editor edit=store(app).edit().putStringSet("holds",block);
        PublishedReflections next=pendingNotes;
        if(payload instanceof Map)try{
            JSONObject json=new JSONObject((Map<?,?>)payload);
            next=reviewed(app,json);
            edit.putString(PublishedReflections.KEY,json.toString());
        }catch(IOException|JSONException|RuntimeException invalid){ /* Keep the last verified set. */ }
        if(!edit.commit())return false;
        if(payload!=null&&next==pendingNotes)return false;
        pendingNotes=next;
        return true;
    }
    static synchronized boolean acceptWeekly(Context app,Object payload){
        if(payload==null)return true;
        if(!(payload instanceof String)||hosted==null)return false;
        try{
            String raw=(String)payload;
            OnlineLibrary next=WeeklyReadings.merge(hosted,raw,disk);
            if(!store(app).edit().putString(WeeklyReadings.KEY,raw).commit())return false;
            disk=next;
            return true;
        }catch(JSONException|RuntimeException bad){return false;}
    }
    private static Map<String,Object> check(LiveClient client)
            throws InterruptedException,ExecutionException,TimeoutException {
        Map<String,Object> request=new HashMap<>();
        request.put("checkHidden",true);
        PublishedReflections known=pendingNotes;
        request.put("reflectionTag",known==null?"":known.tag);
        OnlineLibrary current=disk;
        request.put("weeklyVersion",current==null?0:current.weekly);
        try{
            return Tasks.await(client.call(StatifyEndpoint.REPORT_EDITION,request),4,TimeUnit.SECONDS);
        }catch(ExecutionException error){
            // Older callable revisions reject additional fields. Keep urgent holds working on rollback.
            if(!(error.getCause() instanceof FirebaseFunctionsException) ||
                    ((FirebaseFunctionsException)error.getCause()).getCode()!=FirebaseFunctionsException.Code.INVALID_ARGUMENT)
                throw error;
            request.remove("weeklyVersion");
            try{return Tasks.await(client.call(StatifyEndpoint.REPORT_EDITION,request),4,TimeUnit.SECONDS);}
            catch(ExecutionException legacy){
                if(!(legacy.getCause() instanceof FirebaseFunctionsException) ||
                        ((FirebaseFunctionsException)legacy.getCause()).getCode()!=FirebaseFunctionsException.Code.INVALID_ARGUMENT)
                    throw legacy;
                return Tasks.await(client.call(StatifyEndpoint.REPORT_EDITION,
                        Collections.singletonMap("checkHidden",true)),4,TimeUnit.SECONDS);
            }
        }
    }
    // Resuming or tapping Check while the first request is slow joins the in-flight job.
    private static com.google.android.gms.tasks.Task<Boolean> checking;
    private static String checkingUser;
    static synchronized void refresh(LiveClient client,java.util.function.Consumer<Boolean> done){
        if(!client.configured()||!client.active()||!Agreement.current(client.prefs)){
            done.accept(false);return;
        }
        String user=client.uid();
        if(checking==null||checking.isComplete()||!user.equals(checkingUser)){
            checkingUser=user;
            checking=Tasks.call(worker,()->synchronize(client,user));
        }
        checking.addOnCompleteListener(task->{
            synchronized(OnlineLibrary.class){
                if(checking==task){checking=null;checkingUser=null;}
            }
            if(user.equals(client.uid())&&client.active()&&Agreement.current(client.prefs))
                done.accept(task.isSuccessful()&&Boolean.TRUE.equals(task.getResult()));
        });
    }
    private static boolean synchronize(LiveClient client,String user){
        boolean downloaded=fetch(client.app);
        if(!user.equals(client.uid())||!client.active()||!Agreement.current(client.prefs))return false;
        try{
            Map<String,Object> reply=check(client);
            if(!user.equals(client.uid())||!client.active()||!Agreement.current(client.prefs))return false;
            Object raw=reply.get("hidden");
            if(raw instanceof List && ((List<?>)raw).size()<=10000){
                Set<String> next=new HashSet<>();
                for(Object key:(List<?>)raw){
                    if(!(key instanceof String)||!((String)key).matches("(thought|reflection|wisdom|news):[a-z0-9-]{1,80}"))
                        return false;
                    next.add((String)key);
                }
                boolean notes=acceptCheck(client.app,next,reply.get(PublishedReflections.KEY));
                return acceptWeekly(client.app,reply.get(WeeklyReadings.KEY))&&notes&&downloaded;
            }
        }catch(InterruptedException e){Thread.currentThread().interrupt();}
        catch(ExecutionException|TimeoutException|RuntimeException unavailable){ /* Offline. */ }
        return false;
    }
}
