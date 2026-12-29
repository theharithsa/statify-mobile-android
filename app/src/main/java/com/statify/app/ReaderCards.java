package com.statify.app;

import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.View;


/** Fixed canvases shared by the reading, launcher and PNG exporter. */
final class ReaderCards {
    enum Kind {
        STORY(360,640), PORTRAIT(360,450), SQUARE(360,360),
        THOUGHT(350,230), DAYS(164,164), WRITE(164,164), ALL(350,350);
        final int w,h;
        Kind(int w,int h){this.w=w;this.h=h;}
        boolean widget(){return ordinal()>=THOUGHT.ordinal();}
    }
    private final Context ctx;
    private final ReaderPack pack;
    private final String words,count,daysLabel;
    private final boolean night;
    private final int[] colors;
    private final int paper,ink,tint;
    private final float shift;
    private final Paint brush=new Paint(3);
    private Canvas c;

    ReaderCards(Context ctx,ReaderPack pack,String title,boolean night,float shift,int visits){
        this.ctx=ctx;this.pack=pack;this.night=night;this.shift=shift;
        words=title;count=Integer.toString(visits);daysLabel=count+(visits==1?" day":" days");
        colors=pack.palette[night?1:0];paper=colors[0];ink=colors[1];tint=colors[2];
    }
    private boolean is(String scene){return scene.equals(pack.scene);}
    Bitmap render(Kind kind){
        return render(kind,kind.w,kind.h);
    }
    Bitmap render(Kind kind,int w,int h){
        if(!kind.widget()&&(kind.w!=w||kind.h!=h))throw new IllegalArgumentException();
        int density=kind.widget()?2:3;
        android.util.DisplayMetrics dm=ctx.getResources().getDisplayMetrics();
        if(kind.widget()&&w*h*4>.55*dm.widthPixels*dm.heightPixels)density=1;
        Bitmap b=Bitmap.createBitmap(w*density,h*density,Bitmap.Config.ARGB_8888);
        c=new Canvas(b);c.scale(density,density);
        if(kind.widget()){
            Path outline=new Path();
            outline.addRoundRect(0,0,w,h,Math.min(24,h*.24f),Math.min(24,h*.24f),Path.Direction.CW);
            c.clipPath(outline);
        }
        ReaderPaper surface=new ReaderPaper(ctx,pack.scene,colors,night,true);
        surface.position(shift);
        view(surface,0,0,w,h);
        switch(kind){
            case DAYS:case WRITE: shortcut(kind,w,h);break;
            case ALL:case THOUGHT: widget(w,h,kind==Kind.ALL);break;
            default: share(h);
        }
        c=null;
        return b;
    }
    private void view(View v,float x,float y,int w,int h){
        int s=c.save();c.translate(x,y);c.clipRect(0,0,w,h);
        // Draw at export resolution so the grain and type stay crisp.
        v.layout(0,0,w*2,h*2);c.scale(.5f,.5f);v.draw(c);c.restoreToCount(s);
    }
    private void plate(float x,float y,int w,int h){
        if(is("interference")||is("canopy"))return;
        view(new ReaderScene(ctx,pack.scene,tint,colors[3],pack.painting,true),x,y,w,h);
    }
    private void block(float l,float t,float r,float b,float radius,int color,int opacity){
        brush.setColor(color);brush.setAlpha(opacity);
        c.drawRoundRect(l,t,r,b,radius,radius,brush);
    }
    private void label(String s,float x,float y,float w,float h,float max,int color,boolean strong,boolean center){
        TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(strong?pack.display:pack.body);p.setColor(color);
        p.setLetterSpacing(strong?-.026f:0);
        for(float size=max;size>=6;size-=.5f){
            p.setTextSize(size);
            StaticLayout layout=StaticLayout.Builder.obtain(s,0,s.length(),p,(int)w)
                    .setIncludePad(false).setAlignment(center?Layout.Alignment.ALIGN_CENTER:Layout.Alignment.ALIGN_NORMAL)
                    .setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED).build();
            if(layout.getHeight()>h)continue;
            boolean fits=true;
            for(int i=0;i<layout.getLineCount();i++)if(layout.getLineWidth(i)>w+.05f)fits=false;
            if(!fits)continue;
            int saved=c.save();c.translate(x,y+(h-layout.getHeight())/2);layout.draw(c);c.restoreToCount(saved);return;
        }
        throw new IllegalArgumentException("Card text does not fit");
    }
    private void share(int h){
        int left=is("folio")?40:26, width=360-left-26;
        boolean tall=h==640;
        int top=tall?76:22,bottom=h-(tall?92:20);
        Mark.draw(Mark.artwork(ctx,ink),c,left+11,top+10,21);
        label("Statify",left+28,top,width/2,20,16,ink,true,false);
        label(pack.name.toUpperCase(java.util.Locale.ROOT),217,top,125,20,11,tint,false,true);
        int start=top+32,end=bottom-39,space=end-start;
        if(is("interference")||is("canopy")){
            float y=is("canopy")?h*.57f:h*.455f;
            float radius=tall?79:h==450?64:55;
            block(17,y-radius,343,y+radius,is("canopy")?23:0,paper,239);
            label(words,31,y-radius+9,298,2*radius-18,tall?33:29,ink,true,is("interference"));
        }else if(is("lattice")||is("ink")){
            int box=space*44/100;
            block(left-4,start,338,start+box,2,is("ink")?(night?0xff303038:0xfffffdf6):paper,247);
            label(words,left+9,start+6,width-17,box-12,tall?34:29,ink,true,false);
            int art=space-box;
            if(is("lattice")){
                int side=Math.min(54,art/2-5);
                for(int i=0;i<2;i++){
                    int y=start+box+art/2+(i-1)*(side+3);
                    block(left,y,left+side,y+side,2,tint,42);
                    label(i==0?"11":"17",left+5,y+1,side-8,side*.32f,10,tint,false,false);
                    label(i==0?"Na":"Cl",left+5,y+side*.29f,side-8,side*.67f,25,ink,true,false);
                }
                plate(left+side,start+box,width-side,art);
            }else plate(left,start+box,width,art);
        }else{
            int art=space*(is("gallery")?61:58)/100;
            plate(left,start,width,art);
            label(words,left,start+art+4,width,space-art-4,tall?35:29,ink,true,is("folio"));
        }
        block(left,bottom-36,334,bottom-35.35f,0,tint,118);
        label(pack.source,left,bottom-31,width,31,12,ink,false,false);
    }
    private void shortcut(Kind kind,int w,int h){
        boolean days=kind==Kind.DAYS;
        float side=Math.min(w,h);
        if(h<86||w>h*1.65f){
            block(0,0,w,h,0,paper,210);
            glyph(days,w*.18f,h*.5f,side*.36f);
            label(days?daysLabel:"Write",w*.34f,4,w*.61f,h-8,22,ink,true,false);
            return;
        }
        float x=w*(is("folio")?.18f:.13f);
        if(is("interference")||is("canopy"))block(0,0,w,h,0,paper,96);
        if(is("gallery")||is("folio")||is("lattice")||is("ink"))plate(w*.5f,h*.045f,(int)(w*.45f),(int)(h*.325f));
        glyph(days,x+side*.085f,h*.24f,side*.17f);
        if(days){
            label(count,x,h*.37f,w-x,h*.35f,side*.33f,ink,true,false);
            label(count.equals("1")?"day":"days",x,h*.72f,w-x,h*.17f,side*.135f,ink,false,false);
        }else{
            block(x,h*.55f,w-x,h*.55f+.75f,0,tint,145);
            label("Write",x,h*.61f,w-2*x,h*.29f,side*.195f,ink,true,false);
        }
    }
    private void glyph(boolean days,float x,float y,float size){
        if(days)Mark.draw(Mark.artwork(ctx,ink),c,x,y,size);
        else{
            int save=c.save();c.translate(x-size/2,y-size/2);c.scale(size/24,size/24);
            Paint line=new Paint(Paint.ANTI_ALIAS_FLAG);line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(1.7f);line.setStrokeJoin(Paint.Join.ROUND);line.setColor(ink);
            c.drawPath(androidx.core.graphics.PathParser.createPathFromPathData(Glyph.WRITE),line);
            c.restoreToCount(save);
        }
    }
    private void widget(int w,int h,boolean all){
        int base=all?Math.round(h*226f/350):h;
        int left=Math.round(w*(is("folio")?.114f:.074f)),right=w-Math.max(9,w/16);
        boolean tiny=w<210||base<150;
        boolean art=!is("interference")&&!is("canopy")&&!tiny;
        if(!art){
            if(tiny)block(0,0,w,base,0,paper,197);
            else{
                brush.setShader(new LinearGradient(0,0,w,0,new int[]{paper,paper,paper&0xffffff},
                        new float[]{0,.51f,.92f},Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,base,brush);brush.setShader(null);
            }
        }
        int area=right-left,available=tiny?area:area*(art?60:72)/100;
        if(art)plate(left+available,base*.11f,area-available,(int)(base*.62f));
        if(!tiny)label(pack.name,left,base*.07f,available,base*.15f,14,tint,true,false);
        label(words,left,tiny?base*.13f:base*.23f,available,base*(tiny?.56f:.49f),tiny?18:25,ink,true,false);
        label(pack.source,left,base*.735f,art||tiny?area:available,base*.215f,tiny?10:12,ink,false,false);
        if(!all)return;
        float y=(base+h)/2f;
        block(0,base,w,h,0,paper,216);
        block(0,base,w,base+1,0,tint,90);
        block(w/2f,y-24,w/2f+1,y+24,0,tint,90);
        for(int i=0;i<2;i++){
            float x=w*(.25f+i*.5f);
            glyph(i==0,x,y-15,23);
            label(i==0?daysLabel:"Write",x-w*.22f,y+2,w*.44f,29,18,ink,true,true);
        }
    }
}
