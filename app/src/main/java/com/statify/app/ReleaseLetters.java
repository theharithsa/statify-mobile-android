package com.statify.app;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.text.Layout;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.EditText;
import java.util.Arrays;

/** Ephemeral visible glyphs only. Clear the editor before playing, discard on detach. */
final class ReleaseLetters extends View {
    private final Paint ink;
    private final float[] x=new float[600],y=new float[600];
    private final String[] glyphs=new String[600];
    private int count;
    private ValueAnimator clock;
    private float ms;
    private final PathInterpolator curve=new PathInterpolator(.35f,0,.3f,1f);

    static ReleaseLetters capture(MainActivity host,EditText field){
        Layout layout=field.getLayout();
        if(layout==null)return null;
        ReleaseLetters view=new ReleaseLetters(host,field,layout);
        if(view.count==0)return null;
        host.content.addView(view,-1,-1);
        return view;
    }
    private ReleaseLetters(MainActivity host,EditText field,Layout layout){
        super(host);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setSaveEnabled(false);
        ink=new Paint(field.getPaint());
        ink.setColor(field.getCurrentTextColor());
        int[] offset=new int[2],parent=new int[2];
        field.getLocationInWindow(offset);host.content.getLocationInWindow(parent);
        int top=field.getScrollY(),first=layout.getLineForVertical(top);
        int end=layout.getLineEnd(layout.getLineForVertical(top+field.getHeight()));
        CharSequence text=field.getText();
        for(int i=layout.getLineStart(first);i<end&&count<glyphs.length;){
            int cp=Character.codePointAt(text,i);
            if(!Character.isWhitespace(cp)){
                glyphs[count]=new String(Character.toChars(cp));
                x[count]=offset[0]-parent[0]+field.getTotalPaddingLeft()+layout.getPrimaryHorizontal(i);
                y[count]=offset[1]-parent[1]+field.getTotalPaddingTop()+layout.getLineBaseline(layout.getLineForOffset(i))-top;
                count++;
            }
            i+=Character.charCount(cp);
        }
    }
    void release(Runnable done){
        clock=ValueAnimator.ofFloat(0,2550);
        clock.setDuration(2550);
        clock.setInterpolator(new android.view.animation.LinearInterpolator());
        clock.addUpdateListener(a->{
            ms=(float)a.getAnimatedValue();invalidate();
            if(ms>=2550){erase();done.run();}
        });
        clock.start();
    }
    @Override protected void onDraw(Canvas c){
        float d=getResources().getDisplayMetrics().density;
        for(int i=0;i<count;i++){
            float progress=curve.getInterpolation(Math.max(0,Math.min(1,(ms-i*Math.min(26,850f/count))/1650)));
            if(progress>=1)continue;
            ink.setAlpha(Math.round(255*(1-progress)));
            c.save();
            c.translate(x[i]+(i*37%90-30)*d*progress,y[i]-(90+i*51%130)*d*progress);
            c.rotate((i*29%80-40)*progress);
            c.drawText(glyphs[i],0,0,ink);
            c.restore();
        }
    }
    private void erase(){
        if(clock!=null)clock.cancel();
        count=0;Arrays.fill(glyphs,null);
    }
    @Override protected void onDetachedFromWindow(){erase();super.onDetachedFromWindow();}
}
