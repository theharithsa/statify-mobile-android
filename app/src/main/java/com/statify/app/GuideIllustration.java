package com.statify.app;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.View;
import android.widget.ImageView;

/** Small guide studies. No writing, recovery material or saved titles enter this view. */
@android.annotation.SuppressLint("ViewConstructor") // Programmatic only. The guide supplies its theme and subject.
final class GuideIllustration extends View {
    private final MainActivity a;
    private final boolean lock;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int gold;
    private ValueAnimator reveal;
    private float progress=1;

    GuideIllustration(MainActivity host,boolean lock){
        super(host);
        a=host;this.lock=lock;
        gold=a.dark?0xffffcf6b:0xffa86f0c;
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(!a.motion())return;
        reveal=ValueAnimator.ofFloat(0,1);
        reveal.setDuration(960);
        reveal.setInterpolator(Surface.EASE);
        reveal.addUpdateListener(v->{progress=(float)v.getAnimatedValue();invalidate();});
        reveal.start();
    }
    @Override protected void onDetachedFromWindow(){
        if(reveal!=null)reveal.cancel();
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas c){
        c.translate(getWidth()*.5f,getHeight()*.5f);
        float scale=Math.min(getWidth()/324f,getHeight()/155f);
        c.scale(scale,scale);
        pen.setStrokeWidth(1.55f);
        if(lock){
            pen.setColor(a.INK);
            for(int side=-1;side<=1;side+=2){
                c.save();c.scale(side,1);
                c.drawRoundRect(83,-43,131,43,8,8,pen);
                c.drawLine(101,36,113,36,pen);
                c.drawLine(103,-36,111,-36,pen);
                pen.setColor(gold);
                for(int i=0;i<3;i++){
                    c.drawLine(96,-10+i*10,116-i*3,-10+i*10,pen);
                    c.drawCircle(70-i*14,0,1+progress,pen);
                }
                pen.setColor(a.INK);c.restore();
            }
            c.translate(0,6);
            c.drawRoundRect(-24,-15,24,23,6,6,pen);
            c.drawCircle(0,0,3,pen);c.drawLine(0,3,0,9,pen);
            c.translate(0,-10*(1-progress));
            pen.setColor(gold);c.drawArc(-15,-40,15,-10,180,180,false,pen);
            c.drawLine(-15,-25,-15,-15,pen);c.drawLine(15,-25,15,-15,pen);
        }else{
            pen.setColor(a.INK);
            c.drawLine(-114,-45,-114,45,pen);
            for(int i=0;i<3;i++){
                float y=i*45-45;
                pen.setColor(gold);
                c.drawCircle(-114,y,4,pen);
                pen.setColor(a.INK);
                c.drawLine(-96,y-4,-96+(63-9*i)*progress,y-4,pen);
                c.drawLine(-96,y+5,-96+(47+5*i)*progress,y+5,pen);
            }
            c.drawRoundRect(14,-45,122,50,9,9,pen);
            c.drawLine(14,-23,122,-23,pen);
            c.drawLine(37,-52,37,-37,pen);c.drawLine(99,-52,99,-37,pen);
            for(int i=0;i<15;i++){
                float x=32+18*(i%5),y=-5+19*(i/5);
                boolean marked=i==2||i==6||i==13;
                pen.setColor(marked?gold:a.INK);
                c.drawCircle(x,y,marked?2+4*progress:1,pen);
            }
        }
    }

    // Render the same artwork as the launcher without creating a widget or registering a visit.
    static View widget(MainActivity a,StatifyWidgets.Kind kind,long window,String words,SpaceScene sky){
        int days=Visits.count(a.prefs);
        boolean visited=a.prefs.getStringSet(Visits.KEY,java.util.Collections.emptySet())
                .contains(Visits.date(window).toString());
        boolean evening=Math.floorMod(window,4)==3;
        int hour=Math.floorMod(java.time.ZonedDateTime.now(a.zone()).getHour()-6,12);
        // Paint once per selection. Bound the raster even on high density screens.
        int scale=Math.min(2,a.dp(1));
        Bitmap image=Bitmap.createBitmap(kind.width*scale,kind.height*scale,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(image);
        canvas.scale(scale,scale);
        WidgetArt art=new WidgetArt(a,canvas,kind.width,kind.height,evening);
        if(sky!=null)art.sky(kind.action,sky,words,days,visited);
        else art.draw(kind.action,null,words,days,visited,hour);
        ImageView preview=new ImageView(a);
        preview.setPadding(a.dp(24),a.dp(8),a.dp(24),a.dp(8));
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setImageBitmap(image);
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return preview;
    }
}
