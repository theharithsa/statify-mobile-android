package com.statify.app;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.*;
import static com.statify.app.Edition.*;

/** A window is a local calendar day and one of four named slots. */
final class EditionBook {
    private final SharedPreferences data;
    static final int LIMIT=28;

    static final class Entry {
        final long window;
        final int slot;
        final LocalDate date;
        final Story story;
        final boolean example;
        Entry(long id,int topic,boolean example) {
            this.window=id;
            this.slot=Math.floorMod(id,4);
            this.date=LocalDate.ofEpochDay(Math.floorDiv(id,4));
            this.story=Edition.story(slot,topic,(int)date.toEpochDay());
            this.example=example;
        }
    }

    EditionBook(SharedPreferences prefs){ data=prefs; }

    static long window(LocalDate day,int slot){ return day.toEpochDay()*4+slot; }
    Set<String> interests(){
        Set<String> values=new LinkedHashSet<>(data.getStringSet("interests",Collections.emptySet()));
        values.retainAll(Arrays.asList(topics));
        if(values.isEmpty() && data.contains("chosen")){
            int old=data.getInt("chosen",-1);
            if(old>=0 && old<topics.length)values.add(topics[old]);
            else values.addAll(Arrays.asList(topics[0],topics[1]));
        }
        return values;
    }

    private int choose(long id) {
        Set<String> interests=interests();
        List<Integer> pool=new ArrayList<>();
        for(int i=0;i<topics.length;i++) if(interests.isEmpty()||interests.contains(topics[i]))pool.add(i);
        double best=-1;
        int selected=0;
        for(int k=0;k<pool.size();k++){
            int i=pool.get(Math.floorMod(id+k,pool.size()));
            double weight=data.getBoolean("learn",true)?score(data.getInt("yes"+i,0),data.getInt("no"+i,0)):.5;
            if(weight>best){best=weight;selected=i;}
        }
        return selected;
    }

    Entry current(long id,boolean sensitive,boolean preview){
        if(sensitive)return new Entry(id,-1,true);
        if(preview)return new Entry(id,choose(id),true);
        String key="edition."+id;
        int topic=data.getInt(key,-1);
        if(topic<0||topic>=topics.length){
            topic=choose(id);
            if(data.getBoolean("remember",true))data.edit().putInt(key,topic).apply();
        }
        SharedPreferences.Editor purge=data.edit();
        for(String k:data.getAll().keySet()){
            if(k.startsWith("edition.")||k.startsWith("vote.")){
                long recorded=Long.parseLong(k.substring(k.indexOf('.')+1));
                if(recorded<id-LIMIT)purge.remove(k);
            }
        }
        purge.apply();
        return new Entry(id,topic,false);
    }

    List<Entry> earlier(long id){
        List<Entry> result=new ArrayList<>();
        if(!data.getBoolean("remember",true))return result;
        for(int i=1;i<=LIMIT;i++){
            int topic=data.getInt("edition."+(id-i),-1);
            if(topic>=0 && topic<topics.length)result.add(new Entry(id-i,topic,false));
            else if(i<=3 && data.getBoolean("examples",true))result.add(new Entry(id-i,choose(id-i),true));
        }
        return result;
    }
    void clearHistory(){
        SharedPreferences.Editor edit=data.edit().putBoolean("examples",false);
        for(String key:data.getAll().keySet())if(key.startsWith("edition."))edit.remove(key);
        edit.apply();
    }
    boolean voted(Entry entry){return data.contains("vote."+entry.window);}
    void vote(Entry entry,boolean yes){
        if(voted(entry)||entry.story.topic<0||!data.getBoolean("learn",true))return;
        String key=(yes?"yes":"no")+entry.story.topic;
        data.edit().putInt(key,data.getInt(key,0)+1).putBoolean("vote."+entry.window,yes).apply();
    }
    void forgetVotes(){
        SharedPreferences.Editor edit=data.edit();
        for(String k:data.getAll().keySet())
            if(k.startsWith("yes")||k.startsWith("no")||k.startsWith("vote.")||k.matches("[0-9].*"))edit.remove(k);
        edit.apply();
    }
}
