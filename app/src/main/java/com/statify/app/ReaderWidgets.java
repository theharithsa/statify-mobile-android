package com.statify.app;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;
import com.statify.app.ReaderCatalog.Entry;
import com.statify.app.StatifyWidgets.Kind;

final class ReaderWidgets {
    private static ReaderCards cards(Context ctx,Entry e,int days){
        SharedPreferences prefs=LiveClient.get(ctx).prefs;
        boolean dark=prefs.getBoolean("dark",(ctx.getResources().getConfiguration().uiMode&48)==32);
        return new ReaderCards(ctx,e.pack,e.text,dark,prefs.getFloat(ReaderCatalog.WAVE,0),days);
    }
    static ImageView example(MainActivity a,Kind kind,Entry entry){
        ImageView image=new ImageView(a);
        image.setAdjustViewBounds(true);
        image.setImageBitmap(cards(a,entry,Visits.count(a.prefs)).render(ReaderCards.Kind.valueOf(kind.name())));
        image.setContentDescription(a.getString(kind.title));
        return image;
    }
    static Bundle preview(MainActivity a,Kind kind){
        Entry e=a.subjects.current();
        if(e==null)return null;
        Bundle out=new Bundle();
        out.putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,views(a,kind,e,kind.width,kind.height,Visits.count(a.prefs)));
        return out;
    }
    static RemoteViews views(Context ctx,Kind kind,Entry e,int width,int height,int days){
        ReaderCards.Kind kindArt=ReaderCards.Kind.valueOf(kind.name());
        boolean all=kind==Kind.ALL;
        int min=all?250:110;
        int w=Math.max(min,Math.min(368,width)),h=Math.min(368,Math.max(kind==Kind.WRITE?40:min,height));
        RemoteViews view=new RemoteViews(ctx.getPackageName(),all?R.layout.widget_all:R.layout.widget_single);
        view.setImageViewBitmap(all?R.id.widget_art:R.id.widget_root,cards(ctx,e,days).render(kindArt,w,h));
        String read=e.text+" "+e.credit()+". Open explanation";
        String write="Write about this reading",count=days+(days==1?" day":" days")+". Open Statify";
        if(all){
            view.setContentDescription(R.id.widget_thought,read);
            view.setContentDescription(R.id.widget_days,count);
            view.setContentDescription(R.id.widget_write,write);
        }else view.setContentDescription(R.id.widget_root,kind==Kind.DAYS?count:kind==Kind.WRITE?write:read);
        return view;
    }
}
