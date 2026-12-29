package com.statify.app;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;
import com.statify.app.ReaderStudy.Pack;
import com.statify.app.ReaderCards.Kind;
import java.util.List;

/** Isolated launcher providers. No production state, visit accounting or note data. */
public abstract class StudyWidget extends AppWidgetProvider {
    public static final class Thought extends StudyWidget {public Thought(){super(Kind.THOUGHT);}}
    public static final class Days extends StudyWidget {public Days(){super(Kind.DAYS);}}
    public static final class Write extends StudyWidget {public Write(){super(Kind.WRITE);}}
    public static final class All extends StudyWidget {public All(){super(Kind.ALL);}}
    private final Kind kind;
    StudyWidget(Kind kind){this.kind=kind;}
    static final Kind[] TYPES={Kind.THOUGHT,Kind.DAYS,Kind.WRITE,Kind.ALL};
    static final Class<?>[] PROVIDERS={Thought.class,Days.class,Write.class,All.class};
    private static SharedPreferences prefs(Context ctx){return ctx.getSharedPreferences("layout",0);}
    static void select(Context ctx,String key,boolean dark,float shift){
        SharedPreferences p=prefs(ctx);
        if(key.equals(p.getString("id",null))&&dark==p.getBoolean("night",false)&&shift==p.getFloat("shift",0))return;
        p.edit().putString("id",key).putBoolean("night",dark).putFloat("shift",shift).apply();
        AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
        for(Class<?> type:PROVIDERS){
            ComponentName name=new ComponentName(ctx,type);
            int[] ids=manager.getAppWidgetIds(name);
            if(ids.length>0)ctx.sendBroadcast(new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .setComponent(name).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids));
        }
    }
    static int[] resolve(List<Pack> packs,String key){
        for(int i=0;i<packs.size();i++)for(int j=0;j<3;j++)
            if(packs.get(i).items[j].optString("id").equals(key))return new int[]{i,j};
        return null;
    }
    static int[] current(Context ctx,List<Pack> packs){
        int[] pos=resolve(packs,prefs(ctx).getString("id",""));
        return pos==null?new int[]{0,0}:pos;
    }
    static PendingIntent link(Context ctx,Kind kind,String id){
        Uri ref=new Uri.Builder().scheme("statify-study").authority("card").appendPath(kind.name()).appendPath(id).build();
        Intent intent=new Intent(ctx,ReaderStudy.class).setAction(Intent.ACTION_VIEW).setData(ref)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx,0,intent,PendingIntent.FLAG_IMMUTABLE);
    }
    static String description(Pack pack,int slot,Kind kind){
        if(kind==Kind.WRITE)return "Write a private note";
        if(kind==Kind.DAYS)return "12 days, sample. View days";
        return pack.items[slot].optString("text")+" "+pack.source+". Open explanation";
    }
    static void bind(Context ctx,RemoteViews v,Pack pack,int slot,int target,Kind action){
        v.setContentDescription(target,description(pack,slot,action));
        v.setOnClickPendingIntent(target,link(ctx,action,pack.items[slot].optString("id")));
    }
    static RemoteViews views(Context ctx,Pack pack,int slot,boolean dark,float wave,Kind kind,int w,int h){
        boolean all=kind==Kind.ALL;
        RemoteViews v=new RemoteViews(ctx.getPackageName(),all?R.layout.widget_all:R.layout.widget_single);
        v.setImageViewBitmap(all?R.id.widget_art:R.id.widget_root,new ReaderCards(ctx,pack,pack.items[slot].optString("text"),dark,wave,12).render(kind,w,h));
        if(all){
            bind(ctx,v,pack,slot,R.id.widget_thought,Kind.THOUGHT);
            bind(ctx,v,pack,slot,R.id.widget_days,Kind.DAYS);
            bind(ctx,v,pack,slot,R.id.widget_write,Kind.WRITE);
        }else bind(ctx,v,pack,slot,R.id.widget_root,kind);
        return v;
    }
    @Override public void onAppWidgetOptionsChanged(Context ctx,AppWidgetManager mgr,int id,Bundle opts){
        onUpdate(ctx,mgr,new int[]{id});
    }
    @Override public void onUpdate(Context ctx,AppWidgetManager mgr,int[] ids){
        try{
            List<Pack> packs=ReaderStudy.load(ctx);
            int[] pos=current(ctx,packs);
            for(int id:ids){
                Bundle options=mgr.getAppWidgetOptions(id);
                int min=kind==Kind.ALL?250:110;
                int w=Math.min(368,Math.max(min,options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,kind.w)));
                int h=Math.min(368,Math.max(kind==Kind.WRITE?40:min,options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,kind.h)));
                mgr.updateAppWidget(id,views(ctx,packs.get(pos[0]),pos[1],prefs(ctx).getBoolean("night",false),
                        prefs(ctx).getFloat("shift",0),kind,w,h));
            }
        }catch(Exception missing){
            for(int id:ids)mgr.updateAppWidget(id,new RemoteViews(ctx.getPackageName(),R.layout.widget_initial));
        }
    }
}
