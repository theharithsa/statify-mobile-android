package com.statify.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Build;
import android.util.SizeF;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import android.os.Handler;
import android.os.Looper;
import android.widget.RemoteViews;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Launcher-only surfaces. Never store a second copy of the account or the displayed words. */
public abstract class StatifyWidgets extends AppWidgetProvider {
    public static final class Days extends StatifyWidgets {}
    public static final class Write extends StatifyWidgets {}
    public static final class Thought extends StatifyWidgets {}
    // Keep this component name so launchers can rebind the old daily tile as All in one.
    public static final class Good extends StatifyWidgets {}

    enum Kind {
        THOUGHT("thought", Thought.class, 320, 210, R.string.pin_thought, R.string.pin_thought_detail),
        DAYS("days", Days.class, 148, 148, R.string.pin_days, R.string.pin_days_detail),
        WRITE("write", Write.class, 148, 148, R.string.pin_write, R.string.pin_write_detail),
        ALL("all", Good.class, 320, 320, R.string.pin_all, R.string.pin_all_detail);
        final String action;
        final Class<?> provider;
        final int width,height,title,detail;
        Kind(String action,Class<?> provider,int width,int height,int title,int detail) {
            this.action=action;this.provider=provider;this.width=width;this.height=height;
            this.title=title;this.detail=detail;
        }
        ComponentName component(Context app){return new ComponentName(app,provider);}
    }

    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final Object fence=new Object();
    private static int generation;
    private static SharedPreferences.OnSharedPreferenceChangeListener listener;
    private static Runnable pending;

    static void observe(Context app,SharedPreferences account){
        pending=()->worker.execute(()->update(app));
        // Keep a strong reference: SharedPreferences holds listeners weakly. Ignore private note keys.
        listener=(p,key)->{
            if(key==null||key.equals("uid")||key.equals(Agreement.VERSION_KEY)||key.equals(Agreement.DATE_KEY)
                    ||key.equals(ReaderCatalog.KEY)||key.equals(ReaderCatalog.UNTIL)||key.equals(ReaderCatalog.WAVE)||key.equals("dark")
                    ||key.equals(SpaceFacts.OPEN)||key.equals(SpaceFacts.CALENDAR)
                    ||key.equals(Visits.KEY)||key.equals("id")||key.equals("zone")||key.equals("categories")
                    ||key.equals(VisibleThought.WIDGET_UNTIL)||key.equals("style")||key.equals("sync")||key.equals("remember")||key.equals(VisibleThought.KEY)
                    ||key.startsWith(EditionThought.CACHE)||key.equals("holds")||key.equals(Usage.CONSENT))
                refresh(app);
        };
        account.registerOnSharedPreferenceChangeListener(listener);
        OnlineLibrary.store(app)
                .registerOnSharedPreferenceChangeListener(listener);
    }

    static void refresh(Context context){
        // Collapse the multiple changes in one save, city switch or edition commit.
        if(pending!=null){
            main.removeCallbacks(pending);
            main.post(pending);
        }
    }

    @Override public void onReceive(Context context,Intent intent){
        // All four private providers re-read bound IDs, including on restore, resize and removal.
        Context app=context.getApplicationContext();
        PendingResult result=goAsync();
        worker.execute(()->{
            try {update(app);}
            finally {result.finish();}
        });
    }

    private static void update(Context app){
        int expected;
        synchronized(fence){expected=generation;}
        AppWidgetManager manager=AppWidgetManager.getInstance(app);
        if(manager==null)return;
        boolean any=false;
        for(Kind kind:Kind.values())if(manager.getAppWidgetIds(kind.component(app)).length!=0){any=true;break;}
        WidgetState data=WidgetState.neutral();
        if(any){
            try {data=WidgetState.read(app);}
            catch(RuntimeException invalid){ /* Clear stale launcher content if account storage is unreadable. */ }
        }
        synchronized(fence){
            if(expected!=generation)return;
            if(data.ready && data.nextUpdateMillis<=System.currentTimeMillis()){
                refresh(app);
                return;
            }
            if(any)publish(app,manager,data);
            schedule(app,data.nextUpdateMillis);
        }
    }

    // Account changes invalidate queued reads before any previous reader can be repainted.
    static void redact(Context app){
        synchronized(fence){
            generation++;
            AppWidgetManager manager=AppWidgetManager.getInstance(app);
            if(manager!=null)publish(app,manager,WidgetState.neutral());
            schedule(app,0);
        }
    }

    private static void publish(Context app,AppWidgetManager manager,WidgetState data){
        for(Kind kind:Kind.values()){
            for(int id:manager.getAppWidgetIds(kind.component(app))){
                try {
                    RemoteViews view=render(app,kind,id,manager.getAppWidgetOptions(id),data);
                    manager.updateAppWidget(id,view);
                } catch(IllegalArgumentException removed){
                    // A host can delete an instance between listing its ID and delivery.
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    static RemoteViews render(Context app,Kind kind,int id,Bundle options,WidgetState data){
        // Android 12+ can supply the exact layout dimensions. Keep at most two
        // bitmaps in a single update so portrait and landscape share the budget.
        if(Build.VERSION.SDK_INT>=31){
            ArrayList<SizeF> sizes=options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if(sizes!=null && !sizes.isEmpty()){
                SizeF narrow=null,wide=null;
                for(SizeF size:sizes){
                    if(size==null||size.getWidth()<=0||size.getHeight()<=0)continue;
                    if(narrow==null||size.getWidth()<narrow.getWidth())narrow=size;
                    if(wide==null||size.getWidth()>wide.getWidth())wide=size;
                }
                if(narrow!=null){
                    LinkedHashMap<SizeF,RemoteViews> cards=new LinkedHashMap<>();
                    for(SizeF size:new SizeF[]{narrow,wide}){
                        if(!cards.containsKey(size))cards.put(size,card(app,kind,id,
                                Math.round(size.getWidth()),Math.round(size.getHeight()),data));
                    }
                    return cards.size()==1?cards.get(narrow):new RemoteViews(cards);
                }
            }
        }
        int w=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,kind.width);
        int h=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,kind.height);
        int wide=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,w);
        int shortH=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,h);
        RemoteViews portrait=card(app,kind,id,w,h,data);
        if(w==wide && h==shortH)return portrait;
        return new RemoteViews(card(app,kind,id,wide,shortH,data),portrait);
    }

    private static RemoteViews card(Context app,Kind kind,int id,int width,int height,WidgetState data){
        // A migrated 2×1 Daily pin has no room for three usable controls.
        // Keep it neutral until its host makes space for All in one.
        if(kind==Kind.ALL && ((width>0 && width<200)||(height>0 && height<170))){
            kind=Kind.DAYS;
            data=WidgetState.neutral();
        }
        ReaderCatalog.Entry reading=data.ready?ReaderCatalog.find(app,data.thoughtId):null;
        if(reading==null&&ReaderCatalog.id(data.thoughtId))data=WidgetState.neutral();
        RemoteViews views=reading!=null?ReaderWidgets.views(app,kind,reading,width,height,data.days):WidgetViews.make(app,kind.action,width>0?width:kind.width,height>0?height:kind.height,
                data.thought,data.days,data.evening,data.ready,data.visitedToday,data.editionHour,data.scene);
        if(kind==Kind.ALL){
            views.setOnClickPendingIntent(R.id.widget_thought,WidgetTap.open(app,id,Kind.THOUGHT,data));
            views.setOnClickPendingIntent(R.id.widget_write,WidgetTap.open(app,id,Kind.WRITE,data));
            views.setOnClickPendingIntent(R.id.widget_days,WidgetTap.open(app,id,Kind.DAYS,data));
        }else views.setOnClickPendingIntent(R.id.widget_root,WidgetTap.open(app,id,kind,data));
        return views;
    }

    private static void schedule(Context app,long next){
        AlarmManager alarms=app.getSystemService(AlarmManager.class);
        if(alarms==null)return;
        Intent wake=new Intent(app,Thought.class).setAction(app.getPackageName()+".EDITION_CHANGED");
        int flags=PendingIntent.FLAG_IMMUTABLE;
        if(next>0 && next<=System.currentTimeMillis()){
            refresh(app);
            return;
        }
        if(next==0){
            PendingIntent old=PendingIntent.getBroadcast(app,0,wake,flags|PendingIntent.FLAG_NO_CREATE);
            if(old!=null)alarms.cancel(old);
            return;
        }
        // One inexact, non-waking alarm for all instances. Android may defer it in Doze.
        alarms.setWindow(AlarmManager.RTC,next,600_000L,PendingIntent.getBroadcast(app,0,wake,flags));
    }
}
