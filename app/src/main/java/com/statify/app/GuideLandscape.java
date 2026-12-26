package com.statify.app;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.View;

/** One unbroken horizon. A short passage of daylight, never a looping animation. */
@android.annotation.SuppressLint("ViewConstructor") // Created only by the native walkthrough.
final class GuideLandscape extends View {
    private static final int RISE_MS=1050, SETTLE_MS=460;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ridge=new Path();
    private final MainActivity host;
    private final RadialGradient glow;
    private final Matrix placement=new Matrix();
    private final int amber;
    private ValueAnimator animator;
    private float position;

    GuideLandscape(MainActivity a){
        super(a);
        host=a;
        amber=a.dark?0xffffce68:0xffe5a521;
        glow=new RadialGradient(0,0,1,new int[]{0x60f9ba42,0x23ffc558,0x00f7bc4b},
                new float[]{0,.47f,1},Shader.TileMode.CLAMP);
        ink.setStrokeCap(Paint.Cap.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void move(float to,boolean animate){
        if(animator!=null)animator.cancel();
        if(!animate||position==to){position=to;invalidate();return;}
        animator=ValueAnimator.ofFloat(position,to);
        animator.setDuration(position==0?RISE_MS:SETTLE_MS);
        animator.setInterpolator(Surface.EASE);
        animator.addUpdateListener(frame->{position=(float)frame.getAnimatedValue();invalidate();});
        animator.start();
    }
    @Override protected void onDetachedFromWindow(){
        if(animator!=null)animator.cancel();
        super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(), h=getHeight(), unit=Math.min(w/360f,h/182f);
        float rise=Math.min(1,position), later=Math.max(0,position-1);
        float cx=w*(.43f+.14f*later), cy=h*(.59f-.24f*rise+.08f*later);
        float r=unit*(28-11*later);
        float halo=Math.min(4*r,cy);
        placement.setScale(halo,halo);
        placement.postTranslate(cx,cy);
        glow.setLocalMatrix(placement);
        ink.setShader(glow);ink.setStyle(Paint.Style.FILL);c.drawRect(0,0,w,h,ink);
        ink.setShader(null);ink.setColor(amber);
        c.drawCircle(cx,cy,r,ink);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(unit*.9f);ink.setAlpha(155);
        c.drawCircle(cx,cy,r+unit*7,ink);
        ink.setAlpha(70);c.drawCircle(cx,cy,r+unit*15,ink);
        // Mirrored banks of contours meet below the sun, from edge to edge.
        c.save();
        c.clipRect(0,0,w*(.05f+.95f*rise),h);
        for(int i=0;i<15;i++){
            float f=i/14f;
            float y=h*(.53f+.28f*f);
            float sway=h*(.17f-.13f*f);
            ridge.rewind();
            ridge.moveTo(-w*.1f,y+sway*.6f);
            ridge.cubicTo(w*.22f,y-2*sway,w*.34f,y+sway*2,w*(.65f-.1f*later),y);
            ridge.cubicTo(w*.86f,y-1.35f*sway,w*.88f,y+sway*.55f,w*1.12f,y-.2f*sway);
            ink.setColor(i==6?amber:host.INK);
            ink.setAlpha(i==6?255:Math.round(182-149*f));
            ink.setStrokeWidth(unit*(i==6?1.8f:1.05f));
            c.drawPath(ridge,ink);
        }
        c.restore();
    }
}
