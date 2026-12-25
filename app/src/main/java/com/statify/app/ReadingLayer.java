package com.statify.app;

import android.animation.*;
import android.graphics.*;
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
    private static final int TITLE_MS=1050, WINGS_MS=1250, SKY_MS=1300;
    private static final int WORDS_DELAY=420, PARAGRAPH_DELAY=170, RISE_MS=1100;
    private static final float TITLE_SCALE=.74f;
    private int closeMs=TITLE_MS;
    private int returnScroll;
    private float flight(float ms,int duration){
        if(!closing || returnFrom==0)return ease(ms,0,duration);
        // Reverse immediately from the actual progress of each element, even mid-flight.
        return ease(returnFrom,0,duration)*(1-Surface.EASE.getInterpolation(1-ms/returnFrom));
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

    // Only an exact, unexpired, non-sensitive edition can authorise sharing.
    private boolean publicEdition(PauseBook.Item item,String title){
        if(item.quoteOnly)return false;
        int slot=Integer.parseInt(item.edition.substring(11));
        long window=EditionBook.window(java.time.LocalDate.parse(item.edition.substring(0,10)),slot);
        EditionThought cached=EditionThought.cached(host.prefs,window);
        return cached!=null&&!cached.sensitive&&cached.thoughtId.equals(item.thoughtId)
                &&cached.thought.equals(title)&&available("thought",item.thoughtId);
    }

    void widgetThought(PauseBook.Item item,String title,String[] reflection){
        savedThought=item;
        int slot=Integer.parseInt(item.edition.substring(11));
        thought(null,anchor,title,slot,reflection,()->{
            if(host.live.client.active()&&reader.equals(host.live.client.uid()))host.startWriting(savedThought);
        });
    }
    void savedThought(PauseBook.Item item,String title){
        savedThought=item;
        int slot=Integer.parseInt(item.edition.substring(11));
        String[] extra=SavedThought.reflection(host,item,title);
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
            if(host.sky!=null)host.sky.reader(0,flight(ms,280));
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
            TextView body=paragraph(paragraphs[i],17,ask?accent():host.INK,ask);
            body.setPadding(host.dp(26),host.dp(i==0?16:17),host.dp(26),0);
            body.setLineSpacing(0,1.38f);
        }
        if(entry.length>2){
            TextView book=paragraph("Read the source ↗",15,host.INK,true);
            book.setMinHeight(host.dp(48));
            buttonRole(book);
            host.click(book,()->host.openSource(entry[2]));
        }
        credit("reflection",entry[0],"Reflection · "+entry[0]+" · "+title);
    }

    // An optional reading is never a synthetic edition, history entry or visit.
    void libraryReflection(String title,String[] entry){
        paragraph(title,25,host.INK,true);
        reflectionText(entry,title);
        closeMs=230;
        start(320,ms->{
            float p=flight(ms,320);
            panel.setAlpha(p);
            panel.setTranslationY(host.dp(16)*(1-p));
        });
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
        // Keep the original quote and butterfly. The surrounding chrome leaves the
        // canvas first, then the body rises into the space below the compact heading.
        HomeEdition home=host.homeEdition;
        ReaderSky sky=host.sky;
        View chrome=host.navigation;
        ScrollView under=host.scroll;
        List<View> lower=new ArrayList<>();
        for(int i=0;i<host.content.getChildCount();i++){
            View child=host.content.getChildAt(i);
            if(child!=chrome&&child!=under)lower.add(child);
        }
        panel.setBackgroundColor(Color.TRANSPARENT);
        int target=host.dp(62);
        int header=target+(int)Math.ceil(h*TITLE_SCALE)+host.dp(8);
        int available=host.content.getHeight()-host.dp(150);
        // On a short display or a long line the title scrolls with the paragraphs.
        boolean pinned=available-header>=host.dp(218);
        if(pinned)((FrameLayout.LayoutParams)scroll.getLayoutParams()).topMargin=header;
        else {
            // The transparent scroll surface must also receive drags that start on
            // the lifted title. Leave Close and the action bar above it.
            scroll.bringToFront();
            close.bringToFront();
        }
        scroll.setFadingEdgeLength(host.dp(24));
        scroll.setVerticalFadingEdgeEnabled(true);
        page.setPadding(0,pinned?0:header,0,host.dp(36));
        reflectionText(entry,quote.getText());
        LinearLayout footer=thoughtFooter(write);
        float shift=target-y;
        float wingShift=host.dp(41)-oy-art.getHeight()/2f;
        float wingX=Math.max(0,Math.min(host.dp(96),host.content.getWidth()/2f-host.dp(108)));
        if(!pinned)scroll.setOnScrollChangeListener((v,x,sy,oldX,oldY)->{
            quote.setTranslationY(shift*flight(time,TITLE_MS)-sy);
            art.setTranslationY(wingShift*flight(time,WINGS_MS)-sy);
        });
        // The lifted quote can receive a second tap. Its original ripple must not
        // grow into an opaque block during the move.
        android.graphics.drawable.Drawable feedback=quote.getForeground();
        quote.setForeground(null);
        restore=()->{
            scroll.setOnScrollChangeListener(null);
            putText.run();putArt.run();
            quote.setForeground(feedback);
            home.horizon(0);
            chrome.setTranslationY(0);chrome.setAlpha(1);
            under.setAlpha(1);
            for(View v:lower){v.setTranslationY(0);v.setAlpha(1);}
            host.bindReflection(quote,art,entry);
        };
        start(WORDS_DELAY+PARAGRAPH_DELAY*(appearing.size()-1)+RISE_MS,ms->{
            float q=flight(ms,TITLE_MS),b=flight(ms,WINGS_MS);
            float fade=flight(ms,480),drop=flight(ms,850);
            chrome.setTranslationY(-host.dp(20)*flight(ms,700));
            chrome.setAlpha(1-fade);
            under.setAlpha(1-fade);
            home.horizon(drop);
            for(View v:lower){v.setTranslationY(host.dp(64)*drop);v.setAlpha(1-fade);}
            if(sky!=null)sky.reader(flight(ms,SKY_MS),0);
            int scrollY=pinned?0:scroll.getScrollY();
            quote.setTranslationY(shift*q-scrollY);
            quote.setTranslationX(quote.getPaddingLeft()*(1-TITLE_SCALE)*q);
            quote.setScaleX(1-(1-TITLE_SCALE)*q);quote.setScaleY(quote.getScaleX());
            art.setTranslationX(wingX*b);
            art.setTranslationY(wingShift*b-scrollY);
            art.setScaleX(1-.80f*b);art.setScaleY(art.getScaleX());
            close.setAlpha(flight(ms,520));
            float tools=closing&&returnFrom>0?ease(returnFrom,220,530)*(1-Surface.EASE.getInterpolation(1-ms/returnFrom)):ease(ms,220,530);
            footer.setTranslationY(host.dp(24)*(1-tools));footer.setAlpha(tools);
            reveal(ms,WORDS_DELAY);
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
            if(host.sky!=null)host.sky.reader(0,flight(ms,OPEN_MS));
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
            int start=delay+PARAGRAPH_DELAY*i;
            float f=closing&&returnFrom>0?ease(returnFrom,start,RISE_MS)*
                    (1-ease((1-ms/returnFrom)*Math.min(closeMs,returnFrom),0,330)):ease(ms,start,RISE_MS);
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
            if(closing && returnFrom>0)scroll.scrollTo(0,Math.round(returnScroll*(1-Surface.EASE.getInterpolation(1-time/returnFrom))));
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
        if(host.sky!=null)host.sky.reader(0,0);
        host.reading=null;
        if(closing)host.readingClosed();
        anchor.requestFocus();
        anchor.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
    }
}
