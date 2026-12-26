package com.statify.app;

import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** Draw particles on the same ordered Beziers used by the ordinary reader. */
final class SpaceWings extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final PathMeasure measure=new PathMeasure();
    private final float[] point=new float[2];
    private final int days;
    private final boolean motion;
    private long burst=-4000;
    float reveal=1;
    private final Random dust=new Random();

    SpaceWings(MainActivity a,int days) {
        super(a);
        this.days=days;
        motion=a.motion();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void beat(){burst=SystemClock.uptimeMillis();invalidate();}
    private static float sin(double t){return (float)Math.sin(t);}
    @Override protected void onDraw(Canvas canvas) {
        float scale=Math.min(getWidth()/578f,getHeight()/301f);
        float time=motion?SystemClock.uptimeMillis()*.001f:1;
        float burstAge=(SystemClock.uptimeMillis()-burst)*.001f;
        float beat=motion?Math.max(0,1-burstAge/1.6f):0;
        canvas.translate(getWidth()/2f,getHeight()*.56f);
        canvas.scale(scale,scale);
        dust.setSeed(385);
        for(int side=-1;side<=1;side+=2){
            canvas.save();
            float f=1+time*.55f+side*.16f,b=sin(f)+.28f*sin(2*f-.55f),x0=8*sin(f-.95);
            canvas.scale(side*(.925f+.083f*sin(f+1.82)-beat*.28f*Math.abs(sin(burstAge*9))),1);
            canvas.rotate((.08f*side+.067f*b)*57.3f);
            int count=Butterfly.lineCount(days);
            for(int i=-2;i<count;i++){
                int k=i<0?0:Butterfly.contour(i);
                boolean today=i>=0&&i==Butterfly.currentIndex(days);
                float born=Math.min(1,Math.max(0,reveal*1.5f-Math.max(0,i)*.5f/Math.max(1,count)));
                path.rewind();
                if(k>0||i==-2)Butterfly.upper(path,f,b,x0,k);else Butterfly.lower(path,f,b,x0,-k);
                p.setColor(today?0xffffcf6b:0xffcde4ff);
                p.setAlpha((int)(born*(i<0?93:today?170:31)));
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(today?1.3f:.8f);
                canvas.drawPath(path,p);
                measure.setPath(path,false);
                p.setStyle(Paint.Style.FILL);
                for(int j=0;j<(i<0?36:14);j++){
                    float u=dust.nextFloat(),phase=dust.nextFloat()*6.28f;
                    if(u>born)continue;
                    measure.getPosTan(measure.getLength()*u,point,null);
                    p.setAlpha((int)(born*(today?248:144+85*sin(time*1.6+phase))));
                    float drift=140*beat*burstAge;
                    canvas.drawCircle(point[0]+drift*sin(phase),point[1]+drift*sin(phase+1.57),today?2:1.16f,p);
                }
            }
            canvas.restore();
        }
        if(motion&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(beat>0?16:32);
    }
}
