package com.statify.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.*;
import android.widget.*;

/** A reader-controlled introduction. Always leave sign-in and setup reachable. */
final class ReaderGuide {
    static final String TITLE="How to use Statify";
    private final MainActivity a;
    private final boolean setup;
    private final LinearLayout slide;
    private final TextView previous, next;
    private final Dots dots;
    private int index;
    private final String[][] welcome={
        {"A minute for you.","Statify gives you one thought at 6 am and another at 6 pm. Read at your own pace. There’s no feed to catch up on."},
        {"Tap to go deeper.","Choose your city and interests. Tap the words on your home screen to open the reflection behind them."},
        {"Make it yours.","Tap Write to put a feeling into words. Keep it in Saved or let it go. You can also share the reading as an image."},
        {"Come back anytime.","Your butterfly grows on days you visit. Missing a day takes nothing away. There are a few Easter eggs, too."}
    };
    private final String[][] tips={
        {"Start with the words.","Tap a thought to read more. Scroll down for Write and, when available, a story or a line of wisdom."},
        {"Keep what matters.","Tap the bookmark to keep a reading. Tap your profile picture, then Saved, to find it by date."},
        {"Write for yourself.","Tap Write to respond privately. Keep your words or let them go. Sharing a reading leaves your writing out."},
        {"Set your own pace.","Change topics in Settings → Personalisation. Pin a reading in Home screen widgets. There are Easter eggs, too."}
    };
    ReaderGuide(MainActivity host,boolean setup){
        a=host;this.setup=setup;
        if(setup&&a.universe.inside()){
            tips[0]=new String[]{"Start with the sky.","Tap Go closer to read the story behind a fact. Scroll down for One far thing or Write."};
        }
        slide=new LinearLayout(a){
            float startX,startY;
            @Override public boolean onTouchEvent(MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:startX=e.getX();startY=e.getY();return true;
                    case MotionEvent.ACTION_UP:
                        float dx=e.getX()-startX;
                        if(Math.abs(dx)>a.dp(42)&&Math.abs(dx)>Math.abs(e.getY()-startY))
                            show(index+(dx<0?1:-1));
                        else performClick();
                        return true;
                    default:return true;
                }
            }
            @Override public boolean performClick(){super.performClick();return true;}
        };
        slide.setOrientation(LinearLayout.VERTICAL);
        slide.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        a.body.addView(slide,-1,-2);
        LinearLayout buttons=a.row(6);
        previous=control(buttons,"Back",Gravity.START,()->show(index-1));
        dots=new Dots(a);buttons.addView(dots,a.dp(72),a.dp(48));
        next=control(buttons,"Next",Gravity.END,()->show((index+1)%welcome.length));
        show(0);
    }
    private TextView control(LinearLayout bar,String title,int gravity,Runnable action){
        TextView view=a.type(title,15,a.INK,true);view.setMinHeight(a.dp(48));
        view.setGravity(gravity|Gravity.CENTER_VERTICAL);a.click(view,action);a.flex(bar,view);return view;
    }
    private void show(int page){
        if(page<0||page>=welcome.length)return;
        int direction=Integer.compare(page,index);
        index=page;
        String[] text=(setup?tips:welcome)[index];
        slide.removeAllViews();
        int height=setup?92:Math.max(112,Math.min(230,a.height()/4));
        if(index==0&&!setup){
            Orbit butterfly=new Orbit(a,1,a.INK,false);
            butterfly.setFrozen(!a.motion());butterfly.useButterfly(a.dark,12,false);
            slide.addView(butterfly,-1,a.dp(height));
        }else slide.addView(new Drawing(a,index,setup),-1,a.dp(height));
        TextView title=a.type(text[0],setup?25:34,a.INK,true);
        title.setPadding(a.dp(24),a.dp(10),a.dp(24),0);slide.addView(title);
        TextView copy=a.type(text[1],setup?16:17,a.MUTED,false);
        copy.setPadding(a.dp(24),a.dp(10),a.dp(24),0);
        copy.setLineSpacing(0,1.23f);copy.setMinLines(setup?3:4);slide.addView(copy);
        previous.setVisibility(index==0?View.INVISIBLE:View.VISIBLE);
        next.setText(index==welcome.length-1?"Start over":"Next");
        dots.setContentDescription("Page "+(index+1)+" of "+welcome.length);dots.invalidate();
        slide.animate().cancel();
        if(direction!=0&&a.motion()){
            slide.setAlpha(.25f);slide.setTranslationX(direction*a.dp(24));
            slide.animate().alpha(1).translationX(0).setDuration(290)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
    }
    private final class Dots extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Dots(MainActivity a){super(a);}
        @Override protected void onDraw(Canvas c){
            float x=(getWidth()-a.dp(54))/2f,y=getHeight()/2f,r=a.dp(3);
            for(int i=0;i<welcome.length;i++){
                float width=i==index?a.dp(18):2*r;
                p.setColor(i==index?a.INK:a.SOFT);
                c.drawRoundRect(x,y-r,x+width,y+r,r,r,p);x+=width+a.dp(6);
            }
        }
    }
    private static final class Drawing extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path outline=new Path();
        private final int ink,accent,page;
        private final boolean setup;
        Drawing(MainActivity a,int page,boolean setup){
            super(a);ink=a.INK;accent=a.dark?0xffffcf6b:0xffb47200;this.page=page;this.setup=setup;
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override protected void onDraw(Canvas c){
            float u=Math.min(getWidth()/300f,getHeight()/148f);
            c.translate(getWidth()/2f,getHeight()/2f);c.scale(u,u);
            p.setStyle(Paint.Style.STROKE);p.setColor(ink);p.setStrokeWidth(2.4f);
            if(page==3){
                c.rotate(-17);
                for(int i=0;i<5;i++)c.drawOval(-108+i*8,-28-i*7,108-i*8,28+i*7,p);
                p.setColor(accent);p.setStyle(Paint.Style.FILL);c.drawCircle(0,0,14,p);c.drawCircle(108,0,6,p);
            }else if(page==2){
                Path path=outline;path.reset();path.moveTo(-106,22);
                path.cubicTo(-52,-108,-85,99,-29,8);path.cubicTo(33,-92,-31,82,31,6);
                path.cubicTo(67,-41,21,48,92,-10);p.setStrokeWidth(3.5f);c.drawPath(path,p);
                p.setColor(accent);c.drawLine(103,-40,103,33,p);
            }else if(page==1&&setup){
                Path mark=outline;mark.reset();mark.moveTo(-28,-44);mark.lineTo(28,-44);mark.lineTo(28,44);
                mark.lineTo(0,23);mark.lineTo(-28,44);mark.close();c.drawPath(mark,p);
                p.setColor(accent);c.drawCircle(0,-15,7,p);
            }else{
                for(int i=0;i<5;i++){p.setColor(i==2?accent:ink);p.setStrokeWidth(i==2?5:2);
                    float w=i==2?96:68-12*Math.abs(i-2);c.drawLine(-w,(i-2)*19,w,(i-2)*19,p);}
                p.setColor(accent);p.setStrokeWidth(2);c.drawCircle(80,0,16,p);c.drawCircle(80,0,24,p);
            }
        }
    }
}
