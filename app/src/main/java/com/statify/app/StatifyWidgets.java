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
    public static final class Good extends StatifyWidgets {}

    enum Kind {
        THOUGHT("thought", Thought.class, 280, 120, R.string.pin_thought, R.string.pin_thought_detail),
        DAYS("days", Days.class, 120, 120, R.string.pin_days, R.string.pin_days_detail),
        WRITE("write", Write.class, 120, 56, R.string.pin_write, R.string.pin_write_detail),
        GOOD("good", Good.class, 120, 56, R.string.pin_good, R.string.pin_good_detail);
        final String action;
        final Class<?> provider;
        final int width,height,title,detail;
        Kind(String action,Class<?> provider,int width,int height,int title,int detail) {
            this.action=action;this.provider=provider;this.width=width;this.height=height;
            this.title=title;this.detail=detail;
        }
        ComponentName component(Context app){return new ComponentName(app,provider);}
        PendingIntent open(Context app){
            // Only a fixed destination crosses the launcher boundary. Resolve the edition on tap.
            Intent intent=new Intent(app,MainActivity.class).setAction(app.getPackageName()+".widget."+action)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            return PendingIntent.getActivity(app,0,intent,PendingIntent.FLAG_IMMUTABLE);
        }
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
                    ||key.equals(Visits.KEY)||key.equals("id")||key.equals("zone")||key.equals("categories")
                    ||key.equals(VisibleThought.WIDGET_UNTIL)||key.equals("style")||key.equals("sync")||key.equals("remember")||key.equals(VisibleThought.KEY)
                    ||key.startsWith(EditionThought.CACHE)||key.equals("holds")||key.equals(Usage.CONSENT)||key.equals(GoodThings.CHOICE))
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
                    RemoteViews view=render(app,kind,manager.getAppWidgetOptions(id),data);
                    manager.updateAppWidget(id,view);
                } catch(IllegalArgumentException removed){
                    // A host can delete an instance between listing its ID and delivery.
                }
            }
        }
    }

    static RemoteViews render(Context app,Kind kind,Bundle options,WidgetState data){
        int w=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,kind.width);
        int h=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,kind.height);
        int wide=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,w);
        int shortH=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,h);
        RemoteViews portrait=card(app,kind,w,h,data);
        if(w==wide && h==shortH)return portrait;
        return new RemoteViews(card(app,kind,wide,shortH,data),portrait);
    }

    private static RemoteViews card(Context app,Kind kind,int width,int height,WidgetState data){
        RemoteViews views=WidgetViews.make(app,kind.action,width>0?width:kind.width,height>0?height:kind.height,
                data.thought,data.days,data.evening,data.ready && (kind!=Kind.GOOD || data.daily),data.preview);
        views.setOnClickPendingIntent(R.id.widget_root,kind.open(app));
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
