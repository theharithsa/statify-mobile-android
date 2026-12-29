package com.statify.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** One bounded canvas. Time is local, drawing has no side effects. */
final class StudyScene extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path curve=new Path();
    private final RectF box=new RectF();
    private final float[] x=new float[125],y=new float[125],z=new float[125];
    private final String preset;
    private final int tint,highlight;
    private final Bitmap picture;
    private final boolean still;
    private final long born=SystemClock.uptimeMillis();
    private static final int FRAME_MS=33, REVEAL_MS=800;

    StudyScene(Context context,String style,int ink,int light,Bitmap painting,boolean freeze){
        super(context);
        preset=style;tint=ink;highlight=light;picture=painting;still=freeze;
        p.setStrokeCap(Paint.Cap.ROUND);
    }
    private static float sin(double v){return (float)Math.sin(v);}
    private static float cos(double v){return (float)Math.cos(v);}
    private void pen(int color,float alpha,float width){
        p.setColor(color);p.setAlpha(Math.round(255*Math.min(1,Math.max(0,alpha))));
        p.setStyle(width==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(width);
    }
    @Override protected void onDraw(Canvas c){
        boolean moving=!still && ValueAnimator.areAnimatorsEnabled() && hasWindowFocus() && isShown();
        long age=SystemClock.uptimeMillis()-born;
        float t=moving?age*.001f:0, enter=moving?Math.min(1,age/(float)REVEAL_MS):1;
        float scale=Math.min(getWidth()/360f,getHeight()/240f);
        c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);
        switch(preset){
            case "interference":waves(c,t);break;
            case "lattice":points(c,t,enter);break;
            case "canopy":leaf(c,t,enter);break;
            case "folio":flight(c,t);break;
            case "ink":stroke(c,t);break;
            case "gallery":
                if(picture!=null){
                    float w=116f*picture.getWidth()/picture.getHeight();
                    box.set(-w,-116,w,116);pen(tint,1-(1-enter)*(1-enter),0);
                    c.drawBitmap(picture,null,box,p);
                }
                moving=moving && enter<1;
                break;
            default:moving=false;
        }
        c.restore();
        if(moving)postInvalidateDelayed(FRAME_MS);
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);if(focus)invalidate();
    }
    private void waves(Canvas c,float t){
        for(int i=-36;i<=36;i++){
            float f=i/36f;
            curve.reset();
            for(int j=0;j<=144;j++){
                float u=j/72f-1,env=1-u*u;
                float a=sin(4.9*u+f*2.1+t*.42),b=sin(8*u-f*1.6-t*.37);
                float h=(a*58+b*26+f*26)*env+f*12;
                if(j==0)curve.moveTo(u*181,h);else curve.lineTo(u*181,h);
            }
            pen(i<0?tint:highlight,.26f+.43f*(1-f*f),i==0?1.45f:.65f);
            c.drawPath(curve,p);
        }
    }
    private void points(Canvas c,float t,float enter){
        float a=.59f+t*.105f,b=.43f+.08f*sin(t*.32);
        for(int i=0;i<125;i++){
            float u=(i%5-2)*31,v=(i/5%5-2)*31,w=(i/25-2)*31;
            float q=w*cos(a)-u*sin(a);
            x[i]=u*cos(a)+w*sin(a);y[i]=v*cos(b)-q*sin(b);z[i]=(q*cos(b)+v*sin(b)+110)/220;
            pen(tint,(.09f+z[i]*.4f)*enter,.86f);
            if(i%5!=0)c.drawLine(x[i-1],y[i-1],x[i],y[i],p);
            if(i/5%5!=0)c.drawLine(x[i-5],y[i-5],x[i],y[i],p);
            if(i>=25)c.drawLine(x[i-25],y[i-25],x[i],y[i],p);
        }
        for(int i=0;i<125;i++){
            float r=1+z[i]*3.2f;
            pen(highlight,z[i]*.11f,0);c.drawCircle(x[i],y[i],r*2,p);
            pen(i%2==0?tint:highlight,.26f+.74f*z[i],0);c.drawCircle(x[i],y[i],r,p);
            pen(Color.WHITE,z[i]*.84f,0);c.drawCircle(x[i]-r*.28f,y[i]-r*.28f,r*.28f,p);
        }
    }
    private void leaf(Canvas c,float t,float enter){
        c.rotate(36+2*sin(t*.6));
        for(int s=-1;s<=1;s+=2){
            for(int i=0;i<74;i++){
                float u=i/74f,h=99-u*210;
                float r=(float)Math.pow(sin(Math.PI*u),.84)*66;
                float outer=s*r*(1+.03f*sin(4*u+t*.46))*(1-.35f*(1-enter)*(1-enter));
                float v=81-190*u;
                pen(s<0?tint:highlight,.38f+.57f*sin(Math.PI*u),i%6==0?1.22f:.64f);
                curve.reset();curve.moveTo(0,v);
                curve.cubicTo(outer*.24f,v-18,outer*.82f,h-8,outer,h-16);
                c.drawPath(curve,p);
            }
        }
        pen(tint,.96f,1.4f);c.drawLine(0,-110,0,99,p);curve.reset();curve.moveTo(0,99);
        curve.quadTo(0,119,-9,127);c.drawPath(curve,p);
    }
    private void flight(Canvas c,float t){
        for(int k=3;k>=0;k--){
            c.save();c.rotate(-5*k+sin(t*.45)*k,0,74);
            pen(highlight,.05f,0);c.drawRoundRect(-111,-78,111,82,3,3,p);
            pen(tint,.48f-k*.07f,.7f);c.drawRoundRect(-111,-78,111,82,3,3,p);
            c.restore();
        }
        for(int i=-6;i<=6;i++){
            pen(tint,.18f,.6f);c.drawLine(i*15,-55,i*15,56,p);
            pen(tint,.8f,1);c.drawLine(i*15,52,i*15,i%3==0?61:56,p);
        }
        for(int i=-3;i<=3;i++){pen(tint,.2f,.6f);c.drawLine(-90,i*15,90,i*15,p);}
        pen(tint,.82f,1.6f);curve.reset();curve.moveTo(-90,39);curve.cubicTo(-15,39,5,-35,90,-35);
        c.drawPath(curve,p);
        float f=.48f+.38f*sin(t*.64);
        float xx=-90+225*f-165*f*f+120*f*f*f,yy=39-74*f*f*(3-2*f);
        pen(tint,.15f,0);c.drawCircle(xx,yy,12,p);pen(tint,1,0);c.drawCircle(xx,yy,4,p);
    }
    private void stroke(Canvas c,float t){
        c.rotate(1.6f*sin(t*.29));
        for(int i=0;i<104;i++){
            float f=i/104f-.5f;
            curve.reset();
            for(int j=0;j<=116;j++){
                float u=j/116f,a=-.72f+5.56f*u+f*.26f+.08f*sin(i*31.4);
                float r=88+f*(6+21*sin(Math.PI*u))+2*sin(a*3+f)+.55f*sin(i+j*1.3);
                float xx=r*cos(a),yy=r*sin(a);
                if(j==0)curve.moveTo(xx,yy);else curve.lineTo(xx,yy);
            }
            pen(tint,.18f+.18f*cos(i*4.1),.94f);c.drawPath(curve,p);
        }
        pen(highlight,1,0);c.drawCircle(68,-82,4,p);
    }
}
