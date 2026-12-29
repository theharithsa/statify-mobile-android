package com.statify.app;

import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.graphics.text.LineBreaker;
import android.os.Build;
import java.util.Random;

/** A public fact only. The illustration comes from the same seed and scene as the reader. */
final class SpaceCard {
    private SpaceCard(){}
    static void stars(Canvas c,float width,float height,String seed){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Random random=new Random(seed.hashCode());
        float u=Math.min(width,height)/200;
        for(int i=0;i<112;i++){
            float x=random.nextFloat()*width,y=random.nextFloat()*height;
            p.setColor(i%9==0?0xffffcf6b:0xffcde5fc);p.setAlpha(38+random.nextInt(110));
            c.drawCircle(x,y,(.25f+random.nextFloat()*.55f)*u,p);
        }
    }

    static Bitmap draw(Context app,Bitmap sky,SpaceScene scene,String text,String source,
                       String slot,boolean night,int height){
        Bitmap card=Bitmap.createBitmap(1080,height,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(card);
        int paper=night?0xff050810:0xfff3f5fa,ink=night?0xfff8f9ff:0xff101621;
        int accent=night?0xffffcf6b:0xff77520b,muted=night?0xffb0bed3:0xff485268;
        c.drawColor(paper);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        float top=height*.475f;
        if(sky!=null){
            float h=1080f*sky.getHeight()/sky.getWidth();
            c.drawBitmap(sky,null,new RectF(0,(top-h*.51f)*.5f,1080,(top-h*.51f)*.5f+h),paint);
        }else{
            c.drawColor(0xff080e20);stars(c,1080,top,scene.name);
            SpaceMark.draw(c,scene,540,top*.46f,top*.95f,0xffcce7ff);
        }
        paint.setShader(new LinearGradient(0,top*.52f,0,top,paper&0xffffff,paper,Shader.TileMode.CLAMP));
        c.drawRect(0,top*.52f,1080,height,paint);
        if(sky!=null&&scene.kind==10){
            c.save();
            c.translate(540,top*(scene.name.equals("station")?.48f:.4f));
            float unit=Math.min(top/316f,2.5f);
            c.scale(unit,unit);c.rotate(-12);
            SpaceSky.drawCraft(c,new Paint(Paint.ANTI_ALIAS_FLAG),scene,1);
            c.restore();
        }
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);
        Typeface body=app.getResources().getFont(R.font.body);
        p.setTypeface(body);p.setLetterSpacing(.13f);p.setTextSize(26);p.setColor(accent);
        String label="far".equals(slot)?"ONE FAR THING":"morning".equals(slot)?"MORNING SKY":"EVENING SKY";
        c.drawText(label,92,top,p);
        p.setTextAlign(Paint.Align.RIGHT);p.setLetterSpacing(.01f);p.setColor(muted);
        c.drawText(SpaceFacts.credit(source),988,top,p);
        p.setTextAlign(Paint.Align.LEFT);p.setColor(ink);p.setLetterSpacing(-.035f);
        p.setTypeface(app.getResources().getFont(R.font.space_medium));
        StaticLayout lines;
        int size=height>1400?96:84;
        do{
            p.setTextSize(size);
            StaticLayout.Builder layout=StaticLayout.Builder.obtain(text,0,text.length(),p,896).setIncludePad(false);
            if(Build.VERSION.SDK_INT>=29)layout.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
            lines=layout.build();
            size-=2;
        }while(lines.getHeight()>height*.292f&&size>=26);
        c.save();c.translate(92,top+height*.043f);lines.draw(c);c.restore();
        float y=height*.87f;
        p.setColor(night?0x38ffffff:0x33000000);c.drawRect(92,y-66,988,y-64,p);
        p.setColor(ink);p.setTypeface(app.getResources().getFont(R.font.display));p.setTextSize(41);
        Mark.draw(Mark.artwork(app,ink),c,124,y,64);
        c.drawText("Statify",168,y+14,p);
        p.setTypeface(body);p.setLetterSpacing(0);p.setTextSize(30);p.setColor(muted);
        p.setTextAlign(Paint.Align.RIGHT);c.drawText("statify.today",988,y+10,p);
        return card;
    }
}
