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
import java.util.function.BooleanSupplier;

/** A single reversible timeline. The existing thought and orbit travel intact. */
final class ReadingLayer {
    final MainActivity host;
    final View anchor;
    final FrameLayout panel;
    final LinearLayout page;
    final ScrollView scroll;
    final Glyph close;
    private final String reader;
    private final ArrayList<Runnable> hidden=new ArrayList<>();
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
        reader=host.live.client.uid();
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
        close=new Glyph(host,"M4 4L20 20M4 20L20 4",host.INK,24);
        close.setBackground(host.capsule(host.PAPER,host.dark?0xff38342d:0xffddd5c5));
        close.setClipToOutline(true);
        close.setFocusableInTouchMode(true);
        buttonRole(close);
        close.setContentDescription("Close "+name.toLowerCase(Locale.ROOT));
        host.click(close,this::close);
        close.setForeground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x22888888),null,host.capsule(Color.WHITE,0)));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(host.dp(48),host.dp(48),Gravity.TOP|Gravity.END);
        lp.setMargins(0,host.dp(8),host.dp(16),0);
        panel.addView(close,lp);
        for(int i=0;i<host.content.getChildCount();i++){
            View view=host.content.getChildAt(i);
            int accessibility=view.getImportantForAccessibility();
            boolean focusable=view.isFocusable();
            int focus=view instanceof ViewGroup?((ViewGroup)view).getDescendantFocusability():0;
            hidden.add(()->{
                view.setImportantForAccessibility(accessibility);
                view.setFocusable(focusable);
                if(view instanceof ViewGroup)((ViewGroup)view).setDescendantFocusability(focus);
            });
            view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            view.setFocusable(false);
            if(view instanceof ViewGroup)((ViewGroup)view).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }
    }

    private void buttonRole(View button){
        button.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View view,
                    android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(view,info);
                info.setClassName(Button.class.getName());
            }
        });
    }

    TextView paragraph(String text,int size,int color,boolean bold){
        TextView label=host.type(text,size,color,bold);
        label.setLineSpacing(0,1.3f);
        label.setPadding(host.dp(24),host.dp(20),host.dp(24),0);
        page.addView(label);
        appearing.add(label);
        return label;
    }
    private void credit(String kind,String id,String title){
        paragraph("Written and checked with AI",14,host.MUTED,false);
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
        ViewGroup from=(ViewGroup)v.getParent();
        int index=from.indexOfChild(v);
        ViewGroup.LayoutParams original=v.getLayoutParams();
        int w=v.getWidth(),h=v.getHeight(),x=origin(v)[0];
        View spacer=new View(host){
            @Override protected void onMeasure(int width,int height){setMeasuredDimension(w,h);}
        };
        from.removeView(v);
        from.addView(spacer,index,original);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h);
        lp.topMargin=top;lp.leftMargin=x;
        panel.addView(v,panel.getChildCount()-1,lp);
        return ()->{
            panel.removeView(v);
            v.setScaleX(1);v.setScaleY(1);v.setTranslationX(0);v.setTranslationY(0);
            from.removeView(spacer);from.addView(v,index,original);
        };
    }

    private PauseBook.Item savedThought;

    // Saved can contain local or old editions without sensitivity metadata.
    // Only an exact, unexpired edition can authorise sharing or additional reading.
    private boolean publicEdition(PauseBook.Item item,String title){
        int slot=Integer.parseInt(item.edition.substring(11));
        long window=EditionBook.window(java.time.LocalDate.parse(item.edition.substring(0,10)),slot);
        EditionThought cached=EditionThought.cached(host.prefs,window);
        return cached!=null&&!cached.sensitive&&cached.thoughtId.equals(item.thoughtId)
                &&cached.thought.equals(title)&&available("thought",item.thoughtId);
    }

    void savedThought(PauseBook.Item item,String title){
        savedThought=item;
        int slot=Integer.parseInt(item.edition.substring(11));
        String[] extra=publicEdition(item,title)?Reflection.find(host,title):null;
        if(extra!=null&&!extra[0].equals(item.thoughtId))extra=null;
        thought(null,anchor,title,slot,extra,()->{
            if(host.live.client.active()&&reader.equals(host.live.client.uid()))host.startWriting(savedThought);
        });
    }

    void savedActions(LinearLayout actions,PauseBook.Item item){
        savedThought=item;
        String id=item.publicId(host),title=item.title(host);
        host.flex(actions,new View(host));
        if(title==null)return;
        host.saveControl(actions,item);
        if(publicEdition(item,title))host.icon(actions,"Share thought",Glyph.SHARE,()->{
            if(publicEdition(item,title))ThoughtShare.open(host,title,Integer.parseInt(item.edition.substring(11)),host.dark);
        });
        if(!id.isEmpty())host.icon(actions,"Report this thought",Glyph.FLAG,()->{
            if(available("thought",id))host.reportReading("thought",id,title);
        });
    }

    // Keep actions in reach independently of the scroll position.
    private LinearLayout thoughtFooter(Runnable write){
        LinearLayout footer=host.column();
        footer.setBackgroundColor(host.PAPER);
        footer.setClickable(true);
        footer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        View hairline=new View(host);hairline.setBackgroundColor(host.SOFT);
        footer.addView(hairline,-1,1);
        LinearLayout actions=new LinearLayout(host);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(host.dp(16),host.dp(4),host.dp(16),0);
        if(savedThought==null)host.reflectionActions(actions);
        else savedActions(actions,savedThought);
        for(int i=0;i<actions.getChildCount();i++){
            View control=actions.getChildAt(i);
            if(control.isClickable())buttonRole(control);
        }
        footer.addView(actions,-1,host.dp(52));
        TextView action=host.pill("Write about it",true,()->{
            if(closing||disposed)return;
            dispose();write.run();
        });
        buttonRole(action);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(host.dp(24),host.dp(8),host.dp(24),host.dp(16));
        footer.addView(action,lp);
        panel.addView(footer,panel.getChildCount()-1,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        footer.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            FrameLayout.LayoutParams layout=(FrameLayout.LayoutParams)scroll.getLayoutParams();
            if(layout.bottomMargin!=b-t){layout.bottomMargin=b-t;scroll.setLayoutParams(layout);}
        });
        return footer;
    }

    // An unpaired thought can still be read, saved and written about. No second text is inferred.
    void thought(Orbit source,TextView line,Runnable write){
        thought(source,line,line.getText().toString(),Math.floorMod(host.shownWindow,4),null,write);
    }

    private void thought(Orbit source,View line,String text,int slot,String[] reflection,Runnable write){
        int[] at=origin(line);
        float originY=at[1]+line.getHeight()/2f;
        closeMs=CLOSE_MS;
        scroll.setFillViewport(true);
        page.setGravity(Gravity.CENTER_VERTICAL);
        page.setPadding(0,host.dp(56),0,host.dp(24));
        Orbit art=new Orbit(host,slot,host.INK);
        art.setFrozen(!host.motion());
        art.useButterfly(host.dark,Visits.count(host.prefs),false);
        int height=Math.max(host.dp(96),Math.min(host.dp(215),host.content.getHeight()/4));
        page.addView(art,-1,height);
        String period=slot==3?"Evening thought":"Morning thought";
        TextView label=host.type(period,15,accent(),true);
        label.setPadding(host.dp(24),host.dp(20),host.dp(24),0);
        page.addView(label,-1,-2);
        TextView quote=host.type(text,text.length()>92?32:38,host.INK,true);
        quote.setPadding(host.dp(24),host.dp(10),host.dp(24),host.dp(24));
        if(android.os.Build.VERSION.SDK_INT>=29)
            quote.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
        ViewCompat.setAccessibilityHeading(quote,true);
        page.addView(quote,-1,-2);
        if(reflection!=null)reflectionText(reflection,text);
        LinearLayout footer=thoughtFooter(write);
        if(source!=null){
            source.setFrozen(true);
            restore=()->source.setFrozen(!host.motion());
        }
        start(OPEN_MS,ms->{
            float p=flight(ms,OPEN_MS);
            panel.setPivotY(originY);
            panel.setScaleX(.94f+.06f*p);
            panel.setScaleY(.94f+.06f*p);
            panel.setAlpha(flight(ms,280));
            float top=quote.getTop()+quote.getHeight()/2f;
            quote.setTranslationY((originY-top)*(1-p));
            quote.setPivotX(host.dp(24));quote.setScaleX(.88f+.12f*p);quote.setScaleY(.88f+.12f*p);
            art.setAlpha(p);label.setAlpha(p);close.setAlpha(p);
            for(View paragraph:appearing)paragraph.setAlpha(p);
            footer.setAlpha(flight(ms,540));
        });
    }

    private void reflectionText(String[] entry,CharSequence title){
        String[] paragraphs=entry[1].split("\n\n");
        for(int i=0;i<paragraphs.length;i++){
            boolean ask=i==paragraphs.length-1;
            paragraph(paragraphs[i],ask?21:18,ask?(host.dark?0xffefc683:0xff765018):host.INK,ask);
        }
        credit("reflection",entry[0],"Reflection · "+entry[0]+" · "+title);
    }

    void reflect(Orbit art,String[] entry,Runnable write) {
        TextView quote=(TextView)anchor;
        quote.animate().cancel();
        quote.setTranslationY(0);quote.setAlpha(1);
        int y=origin(quote)[1],oy=origin(art)[1];
        int h=quote.getHeight();
        Runnable putArt=lift(art,oy),putText=lift(quote,y);
        quote.setPivotX(0);quote.setPivotY(0);
        quote.setOnClickListener(v->close());
        ViewCompat.replaceAccessibilityAction(quote,
            androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
            "Close reflection",(v,args)->v.performClick());
        // Keep the lifted heading and butterfly in sync with the scrolling page.
        int target=host.dp(68);
        int space=(int)Math.ceil(h*.72f);
        View glow=new View(host);
        GradientDrawable light=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{host.dark?0x62d8a75e:0x28e9b65b,0x00e9b65b});
        light.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        light.setGradientRadius(host.dp(225));glow.setBackground(light);
        panel.addView(glow,0,new FrameLayout.LayoutParams(-1,host.dp(450)));
        page.setPadding(0,target+space+host.dp(8),0,host.dp(36));
        reflectionText(entry,quote.getText());
        LinearLayout footer=thoughtFooter(write);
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
            art.setTranslationX(Math.max(0,Math.min(host.dp(96),panel.getWidth()/2f-host.dp(106)))*b);
            art.setTranslationY((host.dp(31)-oy-art.getHeight()/2f)*b-scroll.getScrollY());
            art.setScaleX(1-.80f*b);art.setScaleY(1-.80f*b);
            close.setAlpha(q);
            footer.setAlpha(flight(ms,650));
            reveal(ms,420);
        });
    }

    private static final int OPEN_MS=950, CLOSE_MS=850;

    private int accent(){return host.dark?0xffffcf6b:0xff7c540c;}

    private TextView dailyText(String text,int size,int color,boolean bold,int before) {
        TextView label=paragraph(text,size,color,bold);
        label.setPadding(host.dp(26),host.dp(before),host.dp(26),0);
        label.setLineSpacing(0,size>=25?1.04f:size>=20?1.15f:1.26f);
        if(size>=20&&android.os.Build.VERSION.SDK_INT>=29)
            label.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
        return label;
    }

    private boolean available(String kind,String id){
        return !closing&&!disposed&&host.live.client.active()&&reader.equals(host.live.client.uid())
                &&!OnlineLibrary.hidden(kind,id);
    }

    /** The in-app bookmark is separate from exporting the public image. */
    private LinearLayout bookmark(String label,BooleanSupplier available,BooleanSupplier saved,Runnable toggle){
        LinearLayout actions=new LinearLayout(host);
        actions.setGravity(Gravity.CENTER);
        LinearLayout save=new LinearLayout(host);
        save.setGravity(Gravity.CENTER);
        save.setMinimumHeight(host.dp(48));
        save.setPadding(host.dp(9),0,host.dp(9),0);
        save.setClipToOutline(true);
        Glyph icon=new Glyph(host,Glyph.SAVE,host.INK,21);
        save.addView(icon,host.dp(22),host.dp(22));
        TextView text=host.type("",15,host.INK,true);
        text.setGravity(Gravity.CENTER);
        text.setPadding(host.dp(4),0,0,0);
        // Keep adjacent actions in place when the label changes.
        text.setMinWidth(host.dp(5)+(int)Math.ceil(text.getPaint().measureText("Saved")));
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        save.addView(text,-2,-2);
        Runnable update=()->{
            boolean selected=saved.getAsBoolean();
            save.setContentDescription((selected?"Remove saved ":"Save ")+label);
            save.setSelected(selected);
            save.setBackground(host.capsule(selected?host.dark?0x30ffcf6b:0x20d2930f:0,host.SOFT));
            text.setText(selected?"Saved":"Save");
            icon.p.setColor(selected?accent():host.INK);
            icon.p.setStyle(selected?Paint.Style.FILL_AND_STROKE:Paint.Style.STROKE);
            icon.invalidate();
        };
        update.run();
        host.click(save,()->{
            if(!available.getAsBoolean())return;
            boolean before=saved.getAsBoolean();
            toggle.run();
            if(before==saved.getAsBoolean())return;
            update.run();
            host.bookmarkChanged();
            host.toast(before?"Removed from Saved":"Saved on this phone");
        });
        actions.addView(save,-2,-2);
        return actions;
    }

    void story(GoodThing original) {
        if(!available("news",original.id)){dispose();return;}
        GoodThing corrected=DailyCard.library(host).restore("bundled:"+original.id);
        GoodThing item=corrected==null?original:corrected;
        BooleanSupplier available=()->available("news",item.id);
        String artKey=WisdomArt.storyKey(item);
        dailyText(MainActivity.SAVED.equals(host.page)?"One good thing":"One good thing today",15,accent(),true,6);
        ViewCompat.setAccessibilityHeading(dailyText(item.title,27,host.INK,true,6),true);
        dailyText(item.text,17,host.INK,false,15);
        if ("roman".equals(artKey)) {
            dailyText("There are 300 stars in this drawing. Each one stands for a million.",
                    17,host.INK,false,15);
        }
        dailyText(GoodThing.BYLINE,14,host.MUTED,false,16);
        if ("NASA".equals(item.source))dailyText(GoodThing.DISCLAIMER,13,host.MUTED,false,5);

        LinearLayout actions=bookmark("good thing",available,()->host.live.goods.saved(item),
                ()->host.live.goods.toggle(item));
        host.icon(actions,"Share good thing",Glyph.SHARE,()->{
            if(available.getAsBoolean())ThoughtShare.openGoodThing(host,item,host.dark);
        });
        host.icon(actions,"Report a mistake",Glyph.FLAG,()->{
            if(available.getAsBoolean())host.reportReading("news",item.id,item.title+" · "+item.source);
        });
        daily(artKey,"Read at "+item.source,item.url,actions,available);
    }

    void wisdom(DailyCard.Wisdom original){
        DailyCard.Wisdom book=DailyCard.library(host).restoreWisdom(original.id);
        if(book==null||!available("wisdom",book.id)){dispose();return;}
        BooleanSupplier available=()->available("wisdom",book.id);
        dailyText(book.origin()+" · "+book.reference,15,accent(),true,6);
        ViewCompat.setAccessibilityHeading(dailyText(book.line,23,host.INK,true,6),true);
        dailyText("Translated by "+book.translator,14,host.MUTED,false,12);
        for(String part:book.explanation.split("\n\n")){
            boolean question=part.endsWith("?");
            dailyText(part,17,question?accent():host.INK,question,15);
        }
        dailyText("Explanation written and checked with AI",14,host.MUTED,false,16);
        LinearLayout actions=bookmark("wisdom",available,()->host.live.goods.saved(book),
                ()->host.live.goods.toggle(book));
        host.icon(actions,"Save or share wisdom image",Glyph.SHARE,()->{
            if(available.getAsBoolean())ThoughtShare.open(host,book.line+"\n\n"+book.origin()+" · "+
                    book.reference+"\n"+book.translator,3,host.dark);
        });
        host.icon(actions,"Report a mistake",Glyph.FLAG,()->{
            if(available.getAsBoolean())host.reportReading("wisdom",book.id,book.name+" · "+book.reference);
        });
        daily(book.art,"See source",book.url,actions,available);
    }

    /** Keep the image and controls still on roomy phones. At larger type or short
     * heights the complete page scrolls, with the close button above its viewport. */
    private void daily(String artKey,String sourceLabel,String url,LinearLayout actions,BooleanSupplier available) {
        closeMs=CLOSE_MS;
        int[] at=origin(anchor);
        Rect startBounds=new Rect(at[0],at[1],at[0]+anchor.getWidth(),at[1]+anchor.getHeight());
        if(!startBounds.intersect(0,0,host.content.getWidth(),host.content.getHeight())){
            startBounds.set(0,host.content.getHeight()-1,host.content.getWidth(),host.content.getHeight());
        }
        int bg=host.dark?0xff070707:0xfffffefb;
        panel.setBackgroundColor(bg);
        close.setBackground(host.capsule(bg,host.dark?0xff38342d:0xffddd5c5));
        WisdomArt art=new WisdomArt(host,artKey,false);
        int width=host.content.getWidth(),height=host.content.getHeight();
        int artHeight=Math.min(host.dp(292),Math.max(host.dp(144),Math.round(height*.36f)));
        int unspecified=View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED);
        actions.measure(unspecified,unspecified);
        int sides=Math.max(0,Math.min(host.dp(22),(width-actions.getMeasuredWidth())/2));
        TextView source=host.pill(sourceLabel,true,()->{
            if(available.getAsBoolean())host.openSource(url);
        });
        LinearLayout footer=new LinearLayout(host);
        footer.setPadding(sides,host.dp(10),sides,host.dp(18));
        footer.setGravity(Gravity.CENTER);
        int oneLine=(int)Math.ceil(source.getPaint().measureText(sourceLabel))+
                source.getPaddingLeft()+source.getPaddingRight()+host.dp(10)+actions.getMeasuredWidth();
        boolean stacked=oneLine>width-2*sides;
        if(stacked){
            footer.setOrientation(LinearLayout.VERTICAL);
            footer.addView(source,-1,-2);
            actions.setPadding(0,host.dp(6),0,0);
        }else{
            host.flex(footer,source);
            actions.setPadding(host.dp(10),0,0,0);
        }
        buttonRole(source);
        for(int i=0;i<actions.getChildCount();i++)buttonRole(actions.getChildAt(i));
        footer.addView(actions,-2,-2);
        page.setPadding(0,0,0,host.dp(20));
        LinearLayout column=host.column();
        panel.removeView(scroll);
        panel.addView(column,0,new FrameLayout.LayoutParams(-1,-1));
        footer.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),unspecified);
        boolean pinFooter=height-footer.getMeasuredHeight()>=host.dp(240);
        boolean compact=stacked||height<host.dp(590)||host.getResources().getConfiguration().fontScale>1.2f;
        if(compact){
            column.setPadding(0,host.dp(56),0,0);
            page.addView(art,0,new LinearLayout.LayoutParams(-1,artHeight));
        }else{
            column.setPadding(0,host.dp(44),0,0);
            column.addView(art,-1,artHeight);
        }
        if(pinFooter){
            column.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
            column.addView(footer,-1,-2);
        }else{
            page.addView(footer,-1,-2);
            column.addView(scroll,-1,-1);
        }
        Orbit orbit=MainActivity.HOME.equals(host.page)?host.todayArt:null;
        if(orbit!=null)orbit.setFrozen(true);
        restore=()->{art.rest(false);if(orbit!=null)orbit.setFrozen(!host.motion());};
        panel.setClipToOutline(true);
        panel.setOutlineProvider(new ViewOutlineProvider(){
            @Override public void getOutline(View v, Outline out){
                float left=1-flight(time,OPEN_MS);
                out.setRoundRect(Math.round(startBounds.left*left),Math.round(startBounds.top*left),
                    Math.round(v.getWidth()+(startBounds.right-v.getWidth())*left),
                    Math.round(v.getHeight()+(startBounds.bottom-v.getHeight())*left),host.dp(24)*left);
            }
        });
        start(Math.max(WisdomArt.DURATION_MS,930+170*(appearing.size()-1)+1100),ms->{
            panel.invalidateOutline();
            panel.setAlpha(closing&&returnFrom>0?
                    Math.min(ease(returnFrom,0,150),ms/returnFrom*CLOSE_MS/300f):ease(ms,0,150));
            close.setAlpha(flight(ms,OPEN_MS));
            footer.setAlpha(flight(ms,OPEN_MS));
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
        for(Runnable undo:hidden)undo.run();
        host.reading=null;
        if(closing)host.readingClosed();
        anchor.requestFocus();
        anchor.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
    }
}
