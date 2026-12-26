package com.statify.app;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.hardware.*;
import android.os.SystemClock;
import android.view.*;
import java.util.Random;
import java.util.concurrent.Future;

/** A cached sky with a continuously composited near field. No location or sensor data leaves this view. */
final class SpaceSky extends View implements SensorEventListener {
    private final MainActivity host;
    private final SpacePictures pictures;
    private final SpaceFacts.Fact fact;
    private final boolean morning, motion, detail;
    private final SensorManager sensors;
    private final Paint paint=new Paint(3);
    private final RectF dest=new RectF();
    private final float[] stars=new float[320*4];
    private final long born=SystemClock.uptimeMillis();
    private float tx,ty,baseX,baseY,spin,scale=1,downX,downY,previous;
    private long sensorTime,flash=-5000,minute=-1;
    private float touchX,touchY;
    private boolean listening,drag,armed,busy,shown;
    private float requested=Float.NaN,actual=-1;
    private Bitmap image;
    private Future<?> work;
    private ValueAnimator spring;
    final ScaleGestureDetector pinch;
    float journey=-1;
    private float approach;
    private float bottom=1f;
    void align(float place,float horizon) {
        bottom=Math.max(place/.659f,horizon/.712f);
        invalidate();
    }

    SpaceSky(MainActivity host, SpacePictures pictures, SpaceFacts.Fact fact, boolean morning,boolean detail) {
        super(host);
        this.host=host;this.pictures=pictures;this.fact=fact;this.morning=morning;this.detail=detail;
        sensors=host.getSystemService(SensorManager.class);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        motion=host.motion();
        Random random=new Random(7529);
        for(int i=0;i<stars.length;i++)stars[i]=random.nextFloat();
        pinch=new ScaleGestureDetector(host,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector detector){
                scale=Math.max(.82f,Math.min(1.8f,scale*detector.getScaleFactor()));
                invalidate();return true;
            }
        });
    }

    void start() {
        if(shown)return;
        shown=true;
        if(motion&&sensors!=null) {
            Sensor tilt=sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if(tilt==null)tilt=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if(tilt!=null)listening=sensors.registerListener(this,tilt,SensorManager.SENSOR_DELAY_UI);
        }
        invalidate();
    }
    void stop() {
        shown=false;
        if(listening)sensors.unregisterListener(this);
        listening=false;sensorTime=0;
        if(spring!=null)spring.cancel();
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();start();}
    @Override protected void onDetachedFromWindow(){
        stop();
        if(work!=null)work.cancel(false);
        super.onDetachedFromWindow();
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy){}
    @Override public void onSensorChanged(SensorEvent e) {
        float x=e.values[0],y=e.values[1];
        if(sensorTime==0){baseX=x;baseY=y;}
        float k=Math.min(1,(e.timestamp-sensorTime)*1e-10f);
        sensorTime=e.timestamp;
        baseX+=k*(x-baseX);baseY+=k*(y-baseY);
        tx+=.13f*(Math.max(-1,Math.min(1,(baseX-x)/2.04f))-tx);
        ty+=.13f*(Math.max(-1,Math.min(1,(y-baseY)/2.04f))-ty);
    }
    void sparkle(float x,float y){
        touchX=x;touchY=y;flash=SystemClock.uptimeMillis();
        host.universe.sound.bell();invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        if(!detail || !motion)return false;
        int action=event.getActionMasked();
        float x=event.getX(),y=event.getY();
        if(action==MotionEvent.ACTION_DOWN){
            armed=x>host.dp(24)&&x<getWidth()-host.dp(24);
            if(!armed)return false;
            if(spring!=null)spring.cancel();
            downX=previous=x;downY=y;drag=false;
        }
        if(!armed)return false;
        pinch.onTouchEvent(event);
        if(event.getPointerCount()>1) {
            getParent().requestDisallowInterceptTouchEvent(true);
            drag=true;
        } else if(action==MotionEvent.ACTION_MOVE){
            if(Math.abs(x-downX)>Math.max(host.dp(9),1.4f*Math.abs(y-downY)))drag=true;
            if(drag){
                getParent().requestDisallowInterceptTouchEvent(true);
                spin+=(x-previous)/(getWidth()*.32f);
                invalidate();
            }
        }
        previous=x;
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL) {
            armed=false;
            if(!drag&&action==MotionEvent.ACTION_UP) {sparkle(x,y);performClick();}
            float zoom=scale,turn=spin;
            spring=ValueAnimator.ofFloat(1,0);
            spring.setDuration(600);
            spring.addUpdateListener(v->{
                float f=(float)v.getAnimatedValue();
                scale=1+(zoom-1)*f;if(fact.scene.kind==10)spin=turn*f;invalidate();
            });
            spring.start();
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}

    private void request(float near){
        if(busy||pictures==null)return;
        long now=System.currentTimeMillis()/60000L;
        if(near==actual&&spin==requested&&minute==now)return;
        requested=spin;actual=near;minute=now;busy=true;
        work=pictures.request(fact,morning,host.universe.progress(),near,spin,result->{
            image=result;busy=false;invalidate();
        });
    }
    @Override protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();
        long now=SystemClock.uptimeMillis();
        float t=motion?(now-born)*.001f:0;
        approach=detail?(motion?ease(t/1.35f):1):0;
        request(approach);
        float unit=w/390f;
        paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);
        if(image!=null){
            c.save();
            c.scale(scale,scale,w*.5f,h*.255f);
            // The shader is authored at 390 x 845. Preserve the circles and rings on narrow screens.
            float full=w*image.getHeight()/(float)image.getWidth();
            float offset=detail?(h*.82f-full*.659f)*(1-actual):(h*bottom-full)*.686f;
            if(journey>=0)offset+=(1-ease((journey-5.3f)/2.7f))*h*.14f;
            dest.set(0,offset,w,offset+full);
            c.drawBitmap(image,null,dest,paint);
            if(fact.scene.kind==10){c.translate(0,detail?offset:0);craft(c,unit,t);}
            c.restore();
        }
        float px=(listening?tx:(float)Math.sin(t*.23f)) * unit*10;
        float py=(listening?ty:(float)Math.cos(t*.23f)) * unit*8;
        float warp=journey<0?0:ease((journey-1.4f)/2.1f)*(1-ease((journey-3.5f)/3.5f));
        float hit=motion?Math.max(0,1-(now-flash)/980f):0;
        paint.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<stars.length;i+=4){
            float z=stars[i+2],ph=stars[i+3];
            float x=stars[i]*w+px*z,y=stars[i+1]*h+py*z;
            if(!detail&&journey<0&&y>h*.72f)continue;
            float light=hit>0?hit*Math.max(0,1-(float)Math.hypot(x-touchX,y-touchY)/(110*unit)):0;
            float brightness=.46f+.36f*(float)Math.sin(t*(.6f+ph)+ph*50);
            paint.setColor(ph<.12?0xffffcf6b:0xffd8efff);
            paint.setAlpha((int)Math.min(255,45+160*brightness+light*270));
            float r=unit*(.28f+z*z*.82f+light*2);
            if(warp>.01f){
                float f=1+warp*((ph+t*.52f)%1)*2;
                float dx=(x-w*.5f)*f,dy=(y-h*.44f)*f;
                paint.setStrokeWidth(r);
                c.drawLine(w*.5f+dx,h*.44f+dy,w*.5f+dx*(1+.35f*warp),h*.44f+dy*(1+.35f*warp),paint);
            }else c.drawCircle(x,y,r,paint);
        }
        if(motion&&t%17>12&&t%17<13.1){
            float f=(t%17-12)/1.1f;
            paint.setColor(0x95fff6d9);paint.setStrokeWidth(unit);
            c.drawLine(w*(1-f),h*(.12f+.18f*f),w*(1.13f-f),h*(.10f+.18f*f),paint);
        }
        if(motion&&shown&&isShown()&&getWindowVisibility()==VISIBLE)
            postInvalidateDelayed(journey>=0||armed||detail&&approach<1?16:33);
    }
    private void craft(Canvas c,float unit,float t){
        float k=approach;
        c.translate(getWidth()*(306-111*k)/390f,(detail ? getWidth()*975/450f*(.659f-.414f*k) : getHeight()*.659f*bottom)+unit*4*(float)Math.sin(t*.4));
        c.scale(unit*(.13f+.87f*k*k),unit*(.13f+.87f*k*k));
        c.rotate(-12+Math.max(-20,Math.min(20,spin*18)));
        drawCraft(c,paint,fact.scene,k);
    }
    static void drawCraft(Canvas c,Paint paint,SpaceScene scene,float k){
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f/(.34f+.66f*k));paint.setColor(0xffdeedff);
        if(scene.name.equals("station")){
            c.drawRect(-168,-4,168,5,paint);
            for(int s:new int[]{-1,1})for(int x:new int[]{92,148})for(int y:new int[]{-1,1}){
                c.save();c.scale(s,y);c.drawLine(x,5,x,19,paint);
                c.drawRect(x-18,18,x+18,94,paint);c.drawLine(x,18,x,94,paint);
                for(int j=24;j<94;j+=8)c.drawLine(x-18,j,x+18,j,paint);
                c.restore();
            }
            c.drawRoundRect(-12,-46,12,56,6,6,paint);c.drawRect(-41,-11,41,12,paint);
            paint.setColor(0xffffcf6b);c.drawCircle(0,1,7,paint);
        }else{
            c.drawLine(0,20,-172,64,paint);c.drawLine(0,26,-170,69,paint);
            for(int i=0;i<15;i++)c.drawLine(-172*i/15f,20+44*i/15f,-170*(i+1)/15f,26+43*(i+1)/15f,paint);
            c.drawLine(8,24,96,84,paint);c.drawLine(12,16,102,78,paint);c.drawRect(96,77,121,94,paint);
            c.drawLine(-8,26,-58,92,paint);c.drawLine(4,30,70,150,paint);c.drawLine(4,30,-44,166,paint);
            c.drawOval(-66,-47,66,3,paint);c.drawLine(-34,-14,0,-66,paint);c.drawLine(0,-66,34,-14,paint);
            c.drawRect(-25,6,25,39,paint);paint.setColor(0xffffcf6b);c.drawCircle(0,21,11,paint);
        }
    }
    static float ease(float f){f=Math.max(0,Math.min(1,f));return f*f*(3-2*f);}
}
