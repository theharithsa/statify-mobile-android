package com.statify.app;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.*;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

/** A single landing ripple, followed by the wordmark. Does not block content loading. */
final class Splash extends FrameLayout {
    private final Paint rings=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int ink;
    private final float density;
    private final ValueAnimator timeline=ValueAnimator.ofFloat(0f,1f);
    private float t;
    Splash(MainActivity a) {
        super(a);
        setWillNotDraw(false);
        setBackgroundColor(Color.BLACK);
        setClickable(true);
        density=getResources().getDisplayMetrics().density;
        ink=Color.WHITE;
        rings.setStyle(Paint.Style.STROKE);
        rings.setStrokeWidth(density*1.2f);
        TextView title=a.type("Statify",38,ink,true);
        LayoutParams p=new LayoutParams(-2,-2,Gravity.CENTER);
        title.setTranslationY(47*density);
        addView(title,p);
        boolean moving=a.motion();
        if(moving){
            title.setAlpha(0);
            timeline.setInterpolator(new LinearInterpolator());
            timeline.setDuration(1220);
            timeline.addUpdateListener(v->{
                t=(float)v.getAnimatedValue();
                float reveal=Math.min(1,Math.max(0,(t-.31f)*3.2f));
                title.setAlpha(reveal);
                title.setTranslationY((47+12*(1-reveal))*density);
                invalidate();
            });
            timeline.start();
        }else t=1;
        postDelayed(()->{
            if(moving)animate().alpha(0).setDuration(230).withEndAction(this::dismiss);
            else dismiss();
        },moving?1140:250);
        setOnClickListener(v->dismiss());
    }
    private void dismiss(){
        if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);
    }
    @Override protected void onDetachedFromWindow(){
        timeline.cancel();
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas c){
        float x=getWidth()/2f,y=getHeight()/2f-28*density;
        float lift=1-Math.min(1,t/.6f);
        for(int j=0;j<3;j++){
            float wave=Math.max(0,Math.min(1,(t-.26f-.072f*j)*1.65f));
            if(wave<=0 || wave>=1)continue;
            rings.setColor(ink);
            rings.setAlpha((int)(115*(1-wave)));
            float r=density*(22+123*wave);
            c.drawOval(x-r,y+39*density-r*.16f,x+r,y+39*density+r*.16f,rings);
        }
        c.save();
        c.translate(x,y+36*density*lift*lift);
        c.scale(1-.46f*lift*(float)Math.abs(Math.sin(t*14)),1);
        Mark.draw(c,0,0,86*density,ink);
        c.restore();
    }
}
