package com.statify.app;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** Reviewed bundled seeds. The published feed uses its own stricter, unrelated parser. */
final class DailyCard {
    static final LocalDate FIRST=LocalDate.of(2027,1,1);
    private static final String[] GROUPS={"Hindu","Muslim","Christian","Zoroastrian","Jain",
            "Buddhist","Jewish","Sikh","Greek philosophy"};
    private static DailyCard loaded;
    static synchronized void reset(){loaded=null;}
    private final Map<LocalDate,GoodThing> mornings=new HashMap<>();
    private final Map<String,List<Wisdom>> readings=new HashMap<>();

    static final class Wisdom {
        final String id,name,art,tradition,line,reference,translator,url,explanation;
        String origin(){
            if(name.equals("Greek"))return "Greek philosophers";
            if(Arrays.asList("Jain","Buddhist","Sikh","Jewish").contains(name))return name+" tradition";
            return name;
        }
        // The edition URL is pinned to the original source. Its fragment can
        // point to the seed verse, so use the exact new reference on later cards.
        static String source(String id,String art,String reference,String line,String pinned){
            if(id.equals("wisdom-"+art))return pinned;
            String document=pinned.split("#",2)[0];
            if(art.equals("dawn")&&reference.matches("Psalm [0-9]+:[0-9]+.*"))
                return document+"#"+reference.substring(6).split("[^0-9:]",2)[0];
            if(art.equals("tree")&&reference.matches("Matthew 11:[0-9]+.*"))
                return document+"#V"+reference.substring(11).split("[^0-9]",2)[0];
            if(pinned.contains("#:~:text=")){
                String words=line.replace("…","").trim();
                return document+"#:~:text="+android.net.Uri.encode(words.substring(0,Math.min(words.length(),70)));
            }
            return pinned;
        }
        Wisdom(JSONObject o) throws JSONException {
            name=o.getString("name");art=o.getString("art");tradition=o.getString("tradition");
            id=o.optString("id","wisdom-"+art);
            line=o.getString("line");reference=o.getString("reference");
            translator=o.getString("translator")+" · "+o.getInt("year");
            url=source(id,art,reference,line,o.getString("sourceUrl"));explanation=o.getString("explanation");
            if(line.trim().isEmpty()||explanation.trim().isEmpty()||!url.startsWith("https://"))
                throw new JSONException("Incomplete reading");
        }
    }

    static synchronized DailyCard library(Context context){
        if(loaded==null)loaded=new DailyCard(context.getApplicationContext());
        return loaded;
    }

    private static JSONArray read(Context app,String name) throws IOException,JSONException {
        if(OnlineLibrary.data()!=null)return OnlineLibrary.data().getJSONArray(name);
        return asset(app,name);
    }
    private static JSONArray asset(Context app,String name) throws IOException,JSONException {
        try(BufferedReader in=new BufferedReader(new InputStreamReader(
                app.getAssets().open(name+".json"),StandardCharsets.UTF_8))){
            StringBuilder data=new StringBuilder();
            for(String line;(line=in.readLine())!=null;)data.append(line);
            return new JSONArray(data.toString());
        }
    }
    private DailyCard(Context app){
        try{
            JSONArray stories=read(app,"mornings");
            for(int i=0;i<stories.length();i++){
                GoodThing story=GoodThing.bundled(stories.getJSONObject(i));
                if(OnlineLibrary.hidden("news",story.id))continue;
                if(mornings.put(LocalDate.parse(story.day),story)!=null)throw new JSONException("Duplicate day");
            }
        }catch(IOException|JSONException|RuntimeException bad){mornings.clear();}
        try{
            JSONArray books=read(app,"wisdom");
            for(int i=0;i<books.length();i++){
                Wisdom book=new Wisdom(books.getJSONObject(i));
                if(OnlineLibrary.hidden("wisdom",book.id))continue;
                readings.computeIfAbsent(book.tradition,k->new ArrayList<>()).add(book);
            }
        }catch(IOException|JSONException|RuntimeException bad){readings.clear();return;}
        // Fill missing traditions from the first published weekly edition.
        // Never duplicate a connected reading or restore a withdrawn fallback.
        try{
            JSONArray fallback=asset(app,"evening-fallbacks");
            for(int i=0;i<fallback.length();i++){
                Wisdom book=new Wisdom(fallback.getJSONObject(i));
                if(!readings.containsKey(book.tradition)&&!OnlineLibrary.hidden("wisdom",book.id))
                    readings.put(book.tradition,Collections.singletonList(book));
            }
        }catch(IOException|JSONException|RuntimeException unavailable){ /* Keep validated cards. */ }
    }
    GoodThing morning(LocalDate date){return mornings.get(date);}
    static LocalDate preview(LocalDate date){
        return date.isBefore(FIRST)&&!date.isBefore(FIRST.minusDays(7))?date.plusDays(7):date;
    }
    boolean testWeek(LocalDate date){return !date.isBefore(FIRST)&&date.isBefore(FIRST.plusDays(7));}
    GoodThing restore(String copy){
        for(GoodThing item:mornings.values())if(copy.equals("bundled:"+item.id))return item;
        return null;
    }
    // Bookmarks identify a reading, independent of its position in the evening rotation.
    Wisdom restoreWisdom(String id){
        for(List<Wisdom> group:readings.values())
            for(Wisdom item:group)if(item.id.equals(id))return item;
        return null;
    }
    // Every city sees the same permutation per nine dates. Hindu books share one slot.
    Wisdom evening(LocalDate date){
        long day=date.toEpochDay()-FIRST.toEpochDay();
        if(day<0)return null;
        long cycle=day/GROUPS.length;
        List<String> order=new ArrayList<>(Arrays.asList(GROUPS));
        Collections.shuffle(order,new Random(20270101L+cycle));
        order.removeIf(name->!readings.containsKey(name));
        int turn=(int)(day%GROUPS.length);
        if(turn>=order.size())return null;
        List<Wisdom> choices=readings.get(order.get(turn));
        return choices.get((int)(cycle%choices.size()));
    }
}
