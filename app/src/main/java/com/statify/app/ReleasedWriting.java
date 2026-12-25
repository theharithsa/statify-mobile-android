package com.statify.app;

import android.app.*;
import android.content.*;
import java.util.*;

/** Released words have a short-lived, independent key. No cloud or Saved enumeration. */
public final class ReleasedWriting extends BroadcastReceiver {
    static final String PREFIX="writing.undo.";
    static final long DAY=86400000L;
    static String name(long now){return PREFIX+(now+DAY)+"."+UUID.randomUUID();}
    static long deadline(String name){
        if(!name.startsWith(PREFIX))return 0;
        try{return Long.parseLong(name.substring(PREFIX.length(),name.indexOf('.',PREFIX.length())));}
        catch(RuntimeException invalid){return 0;}
    }
    static boolean available(String name,long now){
        long end=deadline(name);
        return now>=end-DAY&&now<end;
    }
    static void erase(SharedPreferences data,String name){
        if(!name.startsWith(PREFIX))return;
        WritingKeys.forget(name);
        data.edit().remove(name).apply();
    }
    static PauseBook.Item recover(SharedPreferences data,String name,long now){
        if(!available(name,now)){erase(data,name);return null;}
        try{
            String raw=WritingKeys.open(WritingKeys.read(name),WritingKeys.bind(data,name),data.getString(name,""));
            return PauseBook.Item.restore(raw);
        }catch(Exception unavailable){return null;}
    }
    static List<String> clean(Context app,SharedPreferences data){
        long now=System.currentTimeMillis();
        ArrayList<String> names=new ArrayList<>();
        for(String key:data.getAll().keySet())if(key.startsWith(PREFIX)){
            if(!available(key,now))erase(data,key);
            else names.add(key);
        }
        Collections.sort(names);
        if(!names.isEmpty()){
            Intent intent=new Intent(app,ReleasedWriting.class);
            PendingIntent alarm=PendingIntent.getBroadcast(app,14,intent,PendingIntent.FLAG_IMMUTABLE);
            app.getSystemService(AlarmManager.class).setAndAllowWhileIdle(
                    AlarmManager.RTC,deadline(names.get(0)),alarm);
        }
        return names;
    }
    @Override public void onReceive(Context app,Intent ignored){
        clean(app,LiveClient.get(app).prefs);
    }
}
