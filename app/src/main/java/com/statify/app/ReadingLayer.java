package com.statify.app;

import android.animation.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.LinearInterpolator;
import android.widget.*;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import java.util.*;

/** A single reversible timeline. The existing thought and orbit travel intact. */
final class ReadingLayer {
    final MainActivity host;
    final View anchor;
    final FrameLayout panel;
    final LinearLayout page;
    final ScrollView scroll;
    final TextView close;
    private final ArrayList<View> hidden=new ArrayList<>();
    private final ArrayList<View> appearing=new ArrayList<>();
    private ValueAnimator clock;
    private float time,returnFrom;
    private int closeMs=1050;
    private int returnScroll;
    private float flight(float ms,int duration){
        if(!closing || returnFrom==0)return ease(ms,0,duration);
        float t=ms/returnFrom;
        return ease(returnFrom,0,duration)*t*t*(3-2*t);
    }
    private boolean closing,disposed;
    private Runnable restore=()->{};
    private interface Timeline { void seek(float ms); }
    private Timeline timeline;

    ReadingLayer(MainActivity host,View anchor,String name) {
        this.host=host;
        this.anchor=anchor;
        panel=new FrameLayout(host);
        panel.setBackgroundColor(host.PAPER);
        panel.setClickable(true);
        ViewCompat.setAccessibilityPaneTitle(panel,name);
        scroll=new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        page=host.column();
        page.setPadding(0,host.dp(62),0,host.dp(40));
        scroll.addView(page);
        panel.addView(scroll);
        close=host.type("×",31,host.INK,false);
        close.setGravity(Gravity.CENTER);
        close.setContentDescription("Close "+name.toLowerCase(Locale.ROOT));
        host.click(close,this::close);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(host.dp(48),host.dp(48),Gravity.TOP|Gravity.END);
        lp.setMargins(0,host.dp(4),host.dp(12),0);
        panel.addView(close,lp);
        for(int i=0;i<host.content.getChildCount();i++){
            View view=host.content.getChildAt(i);
            if(view.getImportantForAccessibility()==View.IMPORTANT_FOR_ACCESSIBILITY_AUTO){
                hidden.add(view);
                view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            }
        }
    }

    TextView paragraph(String text,int size,int color,boolean bold){
        TextView label=host.type(text,size,color,bold);
        label.setLineSpacing(0,1.3f);
        label.setPadding(host.dp(24),host.dp(20),host.dp(24),0);
        page.addView(label);
        appearing.add(label);
        return label;
    }
    void credit(String kind,String id,String title){
        paragraph(title.startsWith("Reflection ·")?"Written and checked with AI":"Explanation written and checked with AI",14,host.MUTED,false);
        TextView report=paragraph("Report a mistake",15,host.INK,true);
        report.setMinHeight(host.dp(48));
        report.setPadding(host.dp(24),0,host.dp(24),0);
        report.setGravity(Gravity.CENTER_VERTICAL);
        host.click(report,()->host.reportReading(kind,id,title));
    }

    private int[] origin(View view){
        int[] v=new int[2],p=new int[2];
        view.getLocationInWindow(v);
        host.content.getLocationInWindow(p);
        return new int[]{v[0]-p[0],v[1]-p[1]};
    }

    // Hold the original layout space, including when the reader scrolled before tapping.
    private Runnable lift(View v,int top){
        LinearLayout from=(LinearLayout)v.getParent();
        int index=from.indexOfChild(v);
        ViewGroup.LayoutParams original=v.getLayoutParams();
        View spacer=new View(host);
        int w=v.getWidth(),h=v.getHeight();
        from.removeView(v);
        from.addView(spacer,index,new LinearLayout.LayoutParams(w,h));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h);
        lp.topMargin=top;
        panel.addView(v,panel.getChildCount()-1,lp);
        return ()->{
            panel.removeView(v);
            v.setScaleX(1);v.setScaleY(1);v.setTranslationX(0);v.setTranslationY(0);
            from.removeView(spacer);from.addView(v,index,original);
        };
    }

    void reflect(Orbit art,String[] entry,Runnable write) {
        TextView quote=(TextView)anchor;
        quote.animate().cancel();
        quote.setTranslationY(0);quote.setAlpha(1);
        int y=origin(quote)[1],oy=origin(art)[1];
        int h=quote.getHeight(),width=quote.getWidth();
        Runnable putArt=lift(art,oy),putText=lift(quote,y);
        quote.setPivotX(0);quote.setPivotY(0);
        quote.setOnClickListener(v->close());
        ViewCompat.replaceAccessibilityAction(quote,
            androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
            "Close reflection",(v,args)->v.performClick());
        // Move the same instance into a scrolling header after its flight.
        int target=host.dp(68);
        int space=(int)Math.ceil(h*.72f);
        View glow=new View(host);
        GradientDrawable light=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{host.dark?0x62d8a75e:0x28e9b65b,0x00e9b65b});
        light.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        light.setGradientRadius(host.dp(225));glow.setBackground(light);
        panel.addView(glow,0,new FrameLayout.LayoutParams(-1,host.dp(450)));
        page.setPadding(0,target+space+host.dp(8),0,host.dp(36));
        String[] paragraphs=entry[1].split("\n\n");
        for(int i=0;i<paragraphs.length;i++){
            boolean ask=i==paragraphs.length-1;
            paragraph(paragraphs[i],ask?21:18,ask?(host.dark?0xffefc683:0xff765018):host.INK,ask);
        }
        credit("reflection",entry[0],"Reflection · "+entry[0]+" · "+quote.getText());
        TextView action=host.pill("Write about it",true,()->{dispose();write.run();});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(host.dp(24),host.dp(20),host.dp(24),0);
        page.addView(action,lp);appearing.add(action);
        float shift=target-y;
        scroll.setOnScrollChangeListener((v,x,sy,oldX,oldY)->{
            quote.setTranslationY(shift*ease(time,0,1050)-sy);
            art.setTranslationY((host.dp(31)-oy-art.getHeight()/2f)*ease(time,0,1250)-sy);
        });
        restore=()->{
            scroll.setOnScrollChangeListener(null);
            putText.run();putArt.run();
            if(host.goodPanel!=null){host.goodPanel.setTranslationY(0);host.goodPanel.setAlpha(1);}
            host.bindReflection(quote,art,entry);
        };
        start(420+170*(appearing.size()-1)+1100,ms->{
            float q=flight(ms,1050),b=flight(ms,1250),g=flight(ms,1300);
            if(host.goodPanel!=null){
                float drop=flight(ms,800);
                host.goodPanel.setTranslationY(host.dp(190)*drop);
                host.goodPanel.setAlpha(1-drop);
            }
            panel.getBackground().setAlpha((int)(255*flight(ms,600)));
            glow.setScaleX(1-.28f*g);glow.setScaleY(1-.28f*g);glow.setTranslationY(-host.dp(150)*g);
            glow.setAlpha(g);
            quote.setTranslationY(shift*q-scroll.getScrollY());quote.setTranslationX(host.dp(7)*q);
            quote.setScaleX(1-.28f*q);quote.setScaleY(1-.28f*q);
            art.setTranslationX((panel.getWidth()/2f-host.dp(91))*b);
            art.setTranslationY((host.dp(31)-oy-art.getHeight()/2f)*b-scroll.getScrollY());
            art.setScaleX(1-.74f*b);art.setScaleY(1-.74f*b);
            close.setAlpha(q);
            reveal(ms,420);
        });
    }

    void wisdom(DailyCard.Wisdom book){
        closeMs=850;
        Rect startBounds=new Rect();
        int[] screen=new int[2];
        host.content.getLocationOnScreen(screen);
        if(anchor.getGlobalVisibleRect(startBounds))startBounds.offset(-screen[0],-screen[1]);
        else startBounds.set(0,host.content.getHeight()-1,host.content.getWidth(),host.content.getHeight());
        panel.setBackgroundColor(host.dark?0xff0b0a08:0xfffffdf9);
        close.setBackground(host.capsule(host.GRAY,0));
        WisdomArt art=new WisdomArt(host,book.art,false);
        page.setPadding(0,host.dp(24),0,host.dp(42));
        page.addView(art,-1,host.dp(Math.min(258,Math.max(165,host.height()/3))));
        paragraph(book.origin()+" · "+book.reference,15,host.dark?0xffefc683:0xff765018,true);
        TextView line=paragraph(book.line,25,host.INK,true);
        ViewCompat.setAccessibilityHeading(line,true);
        TextView link=paragraph(book.translator+" ↗",15,host.MUTED,false);
        link.setMinHeight(host.dp(48));
        host.click(link,()->host.openSource(book.url));
        for(String part:book.explanation.split("\n\n")){
            boolean question=part.endsWith("?");
            paragraph(part,17,question?(host.dark?0xffefc683:0xff765018):host.INK,question);
        }
        paragraph("Statify’s reading of this passage.",14,host.MUTED,false);
        credit("wisdom",book.id,book.name+" · "+book.reference);
        host.todayArt.setFrozen(true);
        restore=()->{art.rest(false);host.todayArt.setFrozen(!host.motion());};
        panel.setClipToOutline(true);
        panel.setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View v, Outline out){
                float left=1-flight(time,950);
                out.setRoundRect(Math.round(startBounds.left*left),Math.round(startBounds.top*left),
                    Math.round(v.getWidth()+(startBounds.right-v.getWidth())*left),
                    Math.round(v.getHeight()+(startBounds.bottom-v.getHeight())*left),host.dp(28)*left);
            }
        });
        start(Math.max(WisdomArt.DURATION_MS,930+170*(appearing.size()-1)+1100),ms->{
            panel.invalidateOutline();
            close.setAlpha(flight(ms,950));
            art.seek((long)ms);
            art.rest(!closing&&ms>=WisdomArt.DURATION_MS);
            reveal(ms,930);
        });
    }

    private float ease(float ms,int delay,int duration){
        return Surface.EASE.getInterpolation(Math.max(0,Math.min(1,(ms-delay)/duration)));
    }
    private void reveal(float ms,int delay){
        for(int i=0;i<appearing.size();i++){
            float f=ease(ms,delay+170*i,1100);
            View v=appearing.get(i);
            v.setAlpha(f);
            v.setTranslationY(host.dp(26)*(1-f));
        }
    }
    private void start(int duration,Timeline seek){
        timeline=seek;
        host.content.addView(panel,-1,-1);
        seek.seek(0);
        OneShotPreDrawListener.add(panel,()->{
            if(disposed||closing)return;
            animate(duration,duration);
            close.requestFocus();
            close.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
        });
    }
    private void animate(float target,long duration){
        if(clock!=null)clock.cancel();
        if(!host.motion()||duration<=0){
            time=target;timeline.seek(time);
            if(closing)dispose();
            return;
        }
        clock=ValueAnimator.ofFloat(time,target);
        clock.setDuration(duration);
        clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(a->{
            time=(float)a.getAnimatedValue();
            if(closing && returnFrom>0)scroll.scrollTo(0,Math.round(returnScroll*time/returnFrom));
            timeline.seek(time);
            if(closing&&time<=0)dispose();
        });
        clock.start();
    }
    void close(){
        if(closing||disposed)return;
        closing=true;
        returnFrom=time;returnScroll=scroll.getScrollY();
        animate(0,Math.min((long)time,closeMs));
    }
    void dispose(){
        if(disposed)return;
        disposed=true;
        if(clock!=null)clock.cancel();
        restore.run();
        host.content.removeView(panel);
        for(View view:hidden)view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        host.reading=null;
        anchor.requestFocus();
        anchor.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
    }
}
