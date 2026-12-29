package com.statify.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;
import java.util.Random;

/** Screen-sized material behind the scroll layer. No dependence on reader data. */
final class ReaderPaper extends View {
    final String style;
    final int paper,ink,tint,light;
    final boolean dark;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Random rng=new Random();
    private Shader grain;
    private float shift,progress=1,read;
    private ValueAnimator entry,traceMotion;
    private boolean ruled;
    private final boolean compact;
    private final boolean still;
    private Field field;

    ReaderPaper(Context context,String name,int[] palette,boolean night,boolean preview){
        super(context);
        style=name;paper=palette[0];ink=palette[1];tint=palette[2];light=palette[3];dark=night;still=preview;
        compact=context.getResources().getConfiguration().fontScale>1.25;
        if(style.equals("interference") && Build.VERSION.SDK_INT>=33)field=new Field();
        if(style.matches("folio|ink|gallery|canopy")){
            int[] noise=new int[160*160];
            rng.setSeed(91);
            for(int i=0;i<noise.length;i++){
                int alpha=rng.nextInt(style.equals("folio")?25:11);
                noise[i]=alpha<<24 | (rng.nextBoolean()?0xfff9db:0x331e0c);
            }
            grain=new BitmapShader(Bitmap.createBitmap(noise,160,160,Bitmap.Config.ARGB_8888),Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
        }
    }
    void rules(){ruled=true;}
    void position(float value){shift=value;invalidate();}
    void scroll(float value){read=value;invalidate();}
    void trace(){
        if(!ValueAnimator.areAnimatorsEnabled()||(getContext() instanceof Surface&&!((Surface)getContext()).motion())){scroll(read==0?1:0);return;}
        if(traceMotion!=null)traceMotion.cancel();
        traceMotion=ValueAnimator.ofFloat(0,1);traceMotion.setDuration(670);
        traceMotion.addUpdateListener(v->scroll((float)v.getAnimatedValue()));traceMotion.start();
    }
    void settle(){
        if(entry!=null)entry.cancel();
        if(still||!ValueAnimator.areAnimatorsEnabled()||(getContext() instanceof Surface&&!((Surface)getContext()).motion())||!style.matches("interference|canopy"))return;
        entry=ValueAnimator.ofFloat(0,1);
        entry.setDuration(810);entry.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});
        entry.start();
    }
    @Override protected void onDetachedFromWindow(){if(entry!=null)entry.cancel();if(traceMotion!=null)traceMotion.cancel();super.onDetachedFromWindow();}
    private void pen(int color,float opacity,float weight){
        p.setShader(null);p.setColor(color);p.setAlpha(Math.round(opacity*255));
        p.setStrokeWidth(weight);p.setStyle(weight==0?Paint.Style.FILL:Paint.Style.STROKE);
    }
    private void wash(Canvas c,int color,float x,float y,float r,float opacity){
        pen(color,opacity,0);
        p.setShader(new RadialGradient(x,y,r,color,color&0xffffff,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);p.setShader(null);
    }
    @Override protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();if(w==0||h==0)return;
        c.drawColor(paper);c.save();
        float k=w/400f,H=h/k;
        c.scale(k,k);
        switch(style){
            case "interference":
                if(field!=null && c.isHardwareAccelerated() && Build.VERSION.SDK_INT>=33){
                    pen(ink,1,0);p.setShader(field.get(400,(int)H,dark,shift,progress));c.drawRect(0,0,400,H,p);p.setShader(null);
                }else if(still&&!c.isHardwareAccelerated()){
                    stillField(c,H);
                }else{
                    for(int j=0;j<2;j++){
                        float x=j==0?86+shift*90:314;
                        float y=H*(j==0?.32f:.66f);
                        for(int i=0;i<38;i++){
                            pen(tint,(1-i/38f)*.48f,1.4f);
                            c.drawCircle(x,y,4+i*6+3*progress,p);
                        }
                    }
                }
                pen(tint,.105f,.55f);
                for(int i=0;i<400;i+=25)c.drawLine(i,0,i,H,p);
                for(int j=0;j<H;j+=25)c.drawLine(0,j,400,j,p);
                for(int i=0;i<4;i++){
                    float x=i%2==0?25:375,y=i<2?H*.20f:H*.78f;
                    pen(tint,.78f,.9f);c.drawLine(x-5,y,x+5,y,p);c.drawLine(x,y-5,x,y+5,p);
                }
                break;
            case "ink":
                wash(c,light,350,140,440,.23f);
                pen(tint,.17f,.7f);
                for(int i=0;i<15;i++)c.drawLine(0,H*.57f+i*31,400,H*.57f+i*31,p);
                break;
            case "canopy":leaf(c,H);break;
            case "folio":vellum(c,H);break;
            case "lattice":
                wash(c,light,388,H*.57f,335,.33f);
                pen(tint,.19f,0);
                for(int y=14;y<H;y+=18)for(int x=14;x<400;x+=18)c.drawCircle(x,y,.85f,p);
                pen(tint,.28f,.6f);c.drawLine(12,0,12,H,p);c.drawLine(388,0,388,H,p);
                break;
            case "gallery":
                wash(c,dark?0xffcd9861:0xffddb67e,200,H*.29f,365,dark?.30f:.39f);
                pen(ink,.06f,.45f);
                for(float i=0;i<400;i+=2.35f)c.drawLine(i,0,i,H,p);
                break;
        }
        if(ruled){
            pen(tint,.18f,.8f);
            for(float y=H*.4f;y<H;y+=34)c.drawLine(24,y,376,y,p);
        }
        if(grain!=null){pen(ink,1,0);p.setShader(grain);c.drawRect(0,0,400,H,p);p.setShader(null);}
        c.restore();
    }
    // Launcher and share images use a software canvas. Sample the same two wave
    // sources as the live shader, leaving a quiet band for the reading.
    private void stillField(Canvas c,float h){
        int w=360,rows=Math.max(1,Math.round(h*w/400));
        int[] pixels=new int[w*rows];
        for(int y=0;y<rows;y++){
            double v=(double)y/rows;
            double mask=fade(.07,.17,Math.abs(v-.456))*fade(.10,.195,v)*(1-fade(.70,.80,v));
            for(int x=0;x<w;x++){
                double u=(double)x/w;
                double a=Math.hypot(u-.25-.21*shift,(y-.305*rows)/w);
                double b=Math.hypot(u-.75,(y-.67*rows)/w);
                double mix=.5+.25*(Math.cos(112*a+6)+Math.cos(112*b+6));
                double f=(.12+mix*mix*1.65)*Math.exp(-4.2*Math.min(a,b));
                double hot=Math.exp(-90*Math.min(a,b));
                pixels[y*w+x]=dark?Color.rgb(channel(.015+mask*(.015*f+.16*f*f+1.9*hot)),
                        channel(.045+mask*(.32*f+.83*f*f+1.9*hot)),channel(.104+mask*(.72*f+.95*f*f+1.9*hot))):
                        Color.rgb(channel(.92-mask*(.71*f+hot)),channel(.97-mask*(.47*f+hot)),channel(1-mask*(.19*f+hot)));
            }
        }
        Bitmap wave=Bitmap.createBitmap(pixels,w,rows,Bitmap.Config.ARGB_8888);
        c.drawBitmap(wave,null,new RectF(0,0,400,h),new Paint(Paint.FILTER_BITMAP_FLAG));wave.recycle();
    }
    private static int channel(double x){return (int)Math.min(255,Math.max(0,x*255));}
    private static double fade(double low,double high,double x){
        double f=Math.max(0,Math.min(1,(x-low)/(high-low)));
        return f*f*(3-2*f);
    }
    private void vellum(Canvas c,float h){
        pen(ink,1,0);
        p.setShader(new LinearGradient(0,0,400,0,
                new int[]{dark?0xff120b08:0xffc3965a,paper,dark?0xff352015:0xfff8ebce,paper,dark?0xff160d07:0xffdebe88},
                new float[]{0,.1f,.47f,.9f,1},Shader.TileMode.CLAMP));
        c.drawRect(0,0,400,h,p);
        rng.setSeed(101);
        for(int i=0;i<45;i++){
            float x=rng.nextFloat()*400,y=rng.nextFloat()*h;
            wash(c,light,x,y,4+rng.nextFloat()*82,.09f);
        }
        pen(tint,.70f,.8f);c.drawLine(6,0,6,h,p);c.drawLine(22,0,22,h,p);
        c.drawLine(392,0,392,h,p);c.drawLine(395,0,395,h,p);
        pen(tint,.7f,1.38f);path.reset();path.moveTo(9,0);
        for(int y=0;y<h;y+=22){
            path.lineTo(9,y+15);path.lineTo(19,y+15);path.lineTo(19,y+5);path.lineTo(14,y+5);
            path.lineTo(14,y+10);path.moveTo(19,y+15);path.lineTo(19,y+21);path.lineTo(9,y+21);
        }
        c.drawPath(path,p);
        pen(tint,.085f,.9f);
        for(int i=0;i<7;i++)c.drawCircle(391,h*.81f,66+4*i,p);
        for(int i=0;i<72;i++){
            c.save();c.rotate(i*5,391,h*.81f);c.drawLine(391,h*.81f-90,391,h*.81f-(i%9==0?9:72),p);c.restore();
        }
    }
    private void dew(Canvas c,float x,float y,float radius){
        pen(ink,.23f,0);c.drawCircle(x+radius*.11f,y+radius*.21f,radius,p);
        pen(tint,1,0);
        p.setShader(new RadialGradient(x+radius*.28f,y+radius*.56f,radius*1.67f,
                new int[]{0xfff3ffdf,0xb6a8d761,0x35237633,0xb0144217},null,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,radius,p);
        pen(Color.WHITE,.96f,0);c.drawCircle(x-radius*.32f,y-radius*.46f,radius*.16f,p);
        pen(Color.WHITE,.75f,.9f);c.drawCircle(x,y,radius,p);
    }
    private void leaf(Canvas c,float h){
        wash(c,light,325,h*.42f,360,.59f);
        wash(c,dark?0xff288774:0xff709e49,0,h*.42f,238,.52f);
        wash(c,dark?0xff719344:0xffb0ca54,238,h*.17f,224,.35f);
        float mid=272+24*(1-progress);
        for(int side=-1;side<=1;side+=2){
            for(int i=-6;i<46;i++){
                float f=i/36f,sy=f*h,sx=mid+136*(.5f-f);
                float end=side<0?-30:430;
                for(int j=0;j<9;j++){
                    float d=(j/9f)*h/36;
                    pen(tint,j==0?.32f:.102f,j==0?1.4f:.57f);
                    path.reset();path.moveTo(sx,sy+d);
                    path.cubicTo(sx+side*65,sy-25+d,end-side*80,sy-144+d,end,sy-165+d);
                    c.drawPath(path,p);
                }
            }
        }
        pen(light,.71f,9);c.drawLine(mid-68,h,mid+68,0,p);
        pen(tint,.82f,2.8f);c.drawLine(mid-68,h,mid-68+136*read,h*(1-read),p);
        if(!compact||still){
            dew(c,102,h*.338f,23);dew(c,139,h*.312f,8);dew(c,227,h*.28f,11);
            dew(c,193,h*.344f,5);dew(c,308,h*.355f,13);
        }
        pen(0xfffcffcc,.5f,1.4f);c.drawLine(mid-65,h,mid+71,0,p);
    }
    @androidx.annotation.RequiresApi(33)
    private static final class Field {
        final RuntimeShader shader=new RuntimeShader(
            "uniform float2 size; uniform float night, offset, phase;"+
            "half4 main(float2 px){float2 uv=px/size;float2 q=px/size.x;"+
            "float a=length(q-float2(.25+.21*offset,.305*size.y/size.x));"+
            "float b=length(q-float2(.75,.67*size.y/size.x));"+
            "float w=cos(112.*a+phase*6.)+cos(112.*b+phase*6.);"+
            "float m=exp(-4.2*min(a,b)); float f=(.12+pow(.5+.25*w,2.)*1.65)*m;"+
            "float core=exp(-90.*min(a,b));float mask=smoothstep(.07,.17,abs(uv.y-.456))*smoothstep(.10,.195,uv.y)*(1.-smoothstep(.70,.80,uv.y));"+
            "float3 d=float3(.015,.045,.104)+float3(.015,.32,.72)*f+float3(.16,.83,.95)*f*f+core*1.9;"+
            "float3 l=float3(.92,.97,1.)-float3(.71,.47,.19)*f-core;"+
            "return half4(mix(mix(float3(.92,.97,1.),float3(.015,.045,.104),night),mix(l,d,night),mask),1.);}");
        Shader get(int w,int h,boolean night,float offset,float f){
            shader.setFloatUniform("size",w,h);shader.setFloatUniform("night",night?1f:0f);
            shader.setFloatUniform("offset",offset);shader.setFloatUniform("phase",f);return shader;
        }
    }
}
