package com.statify.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.LinearInterpolator;

// A seamless 12-second wave. Each edition has a different contour.
final class Orbit extends View {
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final int slot;
    float phase=0;
    ValueAnimator animator;
    Orbit(Context context,int s,int color){
        super(context);slot=s;pen.setColor(color);pen.setStyle(Paint.Style.STROKE);
    }
    @Override public void onVisibilityAggregated(boolean visible){
        super.onVisibilityAggregated(visible);
        if(!visible || !ValueAnimator.areAnimatorsEnabled()){
            stopMotion();
            return;
        }
        if(animator!=null)return;
        animator=ValueAnimator.ofFloat(0,(float)(2*Math.PI));
        animator.setInterpolator(new LinearInterpolator());
        animator.setDuration(12000);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(a->{phase=(Float)a.getAnimatedValue();invalidate();});
        animator.start();
    }
    void stopMotion(){
        if(animator!=null)animator.cancel();
        animator=null;
    }
    @Override protected void onDetachedFromWindow(){
        stopMotion();
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas){
        int h=getHeight();
        canvas.translate(getWidth()/2f,h/2f);
        float scale=h/200f;
        canvas.scale(scale,scale);
        canvas.rotate(slot*45-20+12*(float)Math.sin(phase));
        pen.setStrokeWidth(.84f);
        for(int i=0;i<56;i++){
            double a=i*Math.PI/28;
            float r=(float)(57+7*Math.sin(a*(2+slot)-phase));
            double offset=29+3*Math.sin(2*phase+a);
            float x=(float)(Math.cos(a)*offset),y=(float)(Math.sin(a)*offset);
            canvas.save();
            canvas.translate(x,y);
            canvas.rotate(i*360f/56+10*(float)Math.sin(phase+a));
            canvas.drawOval(-r,-r*.72f,r,r*.72f,pen);
            canvas.restore();
        }
    }
}
