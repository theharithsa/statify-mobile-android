package com.statify.app;

import android.animation.*;
import android.graphics.*;
import android.view.*;
import android.view.animation.LinearInterpolator;
import android.widget.*;
import java.util.ArrayList;

/** Animate the actual category controls into the chosen chip. No screenshots or saved bitmaps. */
final class SpaceJourney extends FrameLayout {
    private final MainActivity a;
    private final View origin, paper;
    private final Runnable end;
    private final SpaceSky sky;
    private final SpaceWings wings;
    private final TextView found;
    private final ValueAnimator time=ValueAnimator.ofFloat(0,10.6f);
    private final ArrayList<View> pieces=new ArrayList<>();
    private final ArrayList<PointF> deltas=new ArrayList<>();
    private final Path reveal=new Path();
    private final Paint hole=new Paint(3);
    private float x,y,seconds;
    boolean frozen;
    private boolean ended,bars;

    SpaceJourney(MainActivity host, View origin,SpaceFacts.Fact f,SpacePictures pictures,Runnable end){
        super(host);a=host;paper=a.content;this.origin=origin;this.end=end;
        sky=new SpaceSky(a,pictures,f,Math.floorMod(a.currentWindow(),4)==1,false);
        addView(sky,-1,-1);
        wings=new SpaceWings(a,Visits.count(a.prefs));wings.reveal=0;
        LayoutParams lp=new LayoutParams(-1,a.dp(230));lp.topMargin=a.dp(72);addView(wings,lp);
        found=a.type("You found it.",30,SpaceMode.TEXT,false);
        found.setTypeface(a.getResources().getFont(R.font.space_medium));found.setGravity(Gravity.CENTER);
        addView(found,new LayoutParams(-1,-2,Gravity.CENTER));
        setContentDescription("Skip journey");setFocusable(true);setOnClickListener(v->finish(true));
        setWillNotDraw(false);hole.setColor(0xff020305);
    }
    private void collect(View v,int left,int top){
        if(v.getVisibility()!=VISIBLE)return;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i),left,top);
        }else if(v instanceof TextView||v instanceof Glyph){
            int[] p=new int[2];v.getLocationInWindow(p);
            v.animate().cancel();pieces.add(v);
            deltas.add(new PointF(x+left-p[0]-v.getWidth()/2f,y+top-p[1]-v.getHeight()/2f));
        }
    }
    void begin(){
        int[] b=new int[2],p=new int[2];paper.getLocationInWindow(b);origin.getLocationInWindow(p);
        x=p[0]-b[0]+origin.getWidth()/2f;y=p[1]-b[1]+origin.getHeight()/2f;
        y=Math.min(paper.getHeight()*.85f,Math.max(paper.getHeight()*.14f,y));
        collect(paper,b[0],b[1]);
        a.stage.addView(this,-1,-1);
        paper.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        time.setDuration(10600);time.setInterpolator(new LinearInterpolator());
        time.addUpdateListener(v->frame((float)v.getAnimatedValue()));
        time.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator v){finish(true);}
        });
        time.start();
    }
    private float f(float start,float duration){return SpaceSky.ease((seconds-start)/duration);}
    private void frame(float t){
        seconds=t;
        for(int i=0;i<pieces.size();i++){
            View view=pieces.get(i);PointF d=deltas.get(i);
            float n=Math.min(1,d.length()/Math.max(1,paper.getHeight()));
            float k=view==origin?f(.95f,.6f):f(.15f+n*.6f,.72f);
            view.setTranslationX(d.x*k);view.setTranslationY(d.y*k);
            view.setScaleX(1-k);view.setScaleY(1-k);view.setAlpha(1-k*k);
        }
        if(!bars&&t>2.65f){
            bars=true;
            a.stage.setBackgroundColor(SpaceMode.GROUND);
            androidx.core.view.WindowInsetsControllerCompat controller=
                androidx.core.view.WindowCompat.getInsetsController(a.getWindow(),a.stage);
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }
        sky.journey=t;sky.setAlpha(f(1.5f,.85f));
        wings.reveal=f(6.1f,3.2f);wings.setAlpha(wings.reveal);
        found.setAlpha(f(6.7f,1.5f)*(1-f(9,1.6f)));
        if(t>=9.1f&&t<9.18f)a.universe.sound.fadeOut();
        invalidate();
    }
    @Override protected void dispatchDraw(Canvas c){
        if(seconds<.95f)return;
        float r=a.dp(5)*f(.95f,.5f)+f(1.5f,1.25f)*(float)Math.hypot(getWidth(),getHeight());
        c.drawCircle(x,y,r,hole);
        if(seconds<1.5f)return;
        c.save();reveal.rewind();reveal.addCircle(x,y,r,Path.Direction.CW);c.clipPath(reveal);
        super.dispatchDraw(c);c.restore();
    }
    void freeze(){frozen=true;time.pause();sky.stop();}
    void resume(){frozen=false;time.resume();sky.start();}
    void finish(boolean advance){
        if(ended)return;
        ended=true;time.cancel();
        for(View v:pieces){v.setAlpha(1);v.setScaleX(1);v.setScaleY(1);v.setTranslationX(0);v.setTranslationY(0);}
        paper.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        a.stage.removeView(this);
        if(advance)end.run();
    }
}
