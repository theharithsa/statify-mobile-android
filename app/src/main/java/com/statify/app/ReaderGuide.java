package com.statify.app;

import android.graphics.Paint;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import androidx.core.view.ViewCompat;
import androidx.core.view.OneShotPreDrawListener;

/** The first reading and its Settings replay share one real, city-bound edition. */
final class ReaderGuide {
    static final String TITLE="How to use Statify";
    private static final int WHY=0, OPEN=1, READ=2, WRITE=3, RETURN=4, MORE=5;
    private static final int ENTER_MS=310, SAVE_MS=340, HINT_MS=4000, PULSE_MS=220;
    private final MainActivity a;
    private int step,offset;
    private long window=-1;
    private HomeEdition edition;
    private SpaceFacts.Fact fact;
    private LinearLayout footer,header;
    private GuideLandscape art;
    private View hintTarget;
    private String reader;
    private boolean showing;
    private final Runnable hint=this::pulse;
    private void pulse(){
        View target=hintTarget;
        if(target==null||!target.isAttachedToWindow()||!target.hasWindowFocus()||!a.motion())return;
        target.animate().scaleX(1.025f).scaleY(1.025f).setDuration(PULSE_MS)
                .setInterpolator(Surface.EASE).withEndAction(()->target.animate()
                        .scaleX(1).scaleY(1).setDuration(PULSE_MS).setInterpolator(Surface.EASE));
    }

    ReaderGuide(MainActivity host){a=host;}
    static void welcome(MainActivity a){
        Orbit wings=a.artwork(1,Math.min(224,Math.max(130,a.height()/4)),false);
        wings.setFrozen(!a.motion());wings.useButterfly(a.dark,12,false);
        a.label("A minute for you.",34,a.INK,12);
        TextView why=a.label("One thought each morning and evening. Tap it to read more, write privately or save it for a day you need it.",17,a.MUTED,12);
        why.setLineSpacing(0,1.25f);
    }
    void save(Bundle out){
        out.putInt("guideStep",step);out.putLong("guideWindow",window);
        out.putInt("guideOffset",a.scroll.getScrollY());
    }
    void restore(Bundle state){
        step=state.getInt("guideStep");window=state.getLong("guideWindow",-1);
        offset=state.getInt("guideOffset");
    }
    private void clearHint(){
        a.clock.removeCallbacks(hint);
        if(hintTarget!=null){
            hintTarget.animate().cancel();
            hintTarget.setScaleX(1);hintTarget.setScaleY(1);
            hintTarget=null;
        }
    }
    void detach(){
        clearHint();
        if(showing)offset=a.scroll.getScrollY();
        showing=false;
        art=null;header=footer=null;
    }
    void reset(){step=WHY;window=-1;offset=0;edition=null;fact=null;reader=null;}
    boolean previous(){
        if(!showing||step==WHY)return false;
        turn(step-1);return true;
    }

    boolean canStay(){
        if(!showing||a.live.busy||a.live.ending||!a.live.client.active()
                ||!reader.equals(a.live.client.uid())||window!=a.currentWindow())return false;
        if(step==WHY&&edition==null&&fact==null&&!a.live.waiting){
            EditionThought ready=a.live.get(window);
            if(ready!=null||!a.live.waiting)edition=new HomeEdition(a,ready);
        }
        return fact!=null?fact==a.universe.guideFact():edition!=null&&edition.current();
    }
    void show(){
        boolean first=window==-1;
        if(!a.universe.inside())HomeEdition.sky(a);
        a.homeEdition=null;
        reader=a.live.client.uid();
        if(!first&&window!=a.currentWindow()){step=OPEN;offset=0;}
        window=a.shownWindow=a.currentWindow();
        fact=a.universe.guideFact();
        edition=null;
        if(fact==null){
            EditionThought shown=a.live.get(window);
            if(shown!=null||!a.live.waiting)edition=new HomeEdition(a,shown);
        }
        // Only the middle scrolls. The exit and the next action stay reachable at 200% text.
        LinearLayout root=a.column();
        a.scroll.setVerticalFadingEdgeEnabled(true);
        a.scroll.setFadingEdgeLength(a.dp(14));
        a.content.removeView(a.scroll);
        a.content.addView(root,-1,-1);
        header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header,-1,-2);
        root.addView(a.scroll,new LinearLayout.LayoutParams(-1,0,1));
        footer=a.column();root.addView(footer,-1,-2);
        art=new GuideLandscape(a);
        showing=true;
        render(0,first);
    }
    private boolean current(){
        if(!showing||!TITLE.equals(a.page)||a.live.busy||a.live.ending||!a.live.client.active()
                ||!reader.equals(a.live.client.uid()))return false;
        if(window!=a.currentWindow()||(fact!=null?fact!=a.universe.guideFact():edition!=null&&!edition.current())){
            step=OPEN;offset=0;a.draw(0);return false;
        }
        return true;
    }
    private void turn(int to){
        if(!current()||to==step)return;
        int direction=Integer.compare(to,step);
        step=to;offset=0;
        render(direction,true);
    }
    private void render(int direction,boolean animate){
        clearHint();
        final int page=step;
        boolean motion=animate&&a.motion();
        header.removeAllViews();footer.removeAllViews();
        a.body.animate().cancel();a.body.removeAllViews();
        a.body.setPadding(0,0,0,a.dp(14));
        header.setPadding(a.dp(24),a.dp(6),a.dp(18),0);
        if(step==WHY){
            TextView brand=a.mark(header,25);
            brand.setMaxLines(1);
            brand.setAutoSizeTextTypeUniformWithConfiguration(14,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        else {
            TextView back=control("Back",()->previous());
            back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);a.flex(header,back);
        }
        header.addView(control("Skip",a::back));
        footer.setPadding(a.dp(24),a.dp(6),a.dp(24),a.dp(16));
        a.scroll.scrollTo(0,0);
        a.body.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        a.body.setOnClickListener(null);a.body.setClickable(false);a.body.setFocusable(false);
        if(step==WHY||step==OPEN){
            a.space();
            int height=Math.min(290,Math.max(105,a.height()-456));
            a.body.addView(art,-1,a.dp(height));
            art.move(step==WHY?1f:2f,motion);
            a.space();
        }
        if(step==WHY){
            eyebrow("YOUR DAILY PAUSE");
            title("A quiet minute,\ntwice a day.");
            copy("Read one thought at 6 am and another at 6 pm in "+City.restore(a.prefs).city+". Take a moment to notice how you feel.");
            a.body.setOnClickListener(v->{if(step==page)turn(OPEN);});
            a.body.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            primary("Read today’s words",()->turn(OPEN));
        }else if(step==WRITE&&(fact!=null||edition!=null)){
            a.space();
            a.body.addView(new WisdomArt(a,"write",true),-1,a.dp(Math.min(220,Math.max(112,a.height()-470))));
            a.space();
            eyebrow("PRIVATE WRITING");
            title("What came to mind?");
            copy("Open Write to put it into words. Sharing the reading never includes your note.");
            copy(a.universe.inside()?"Keep as a star puts it in Saved. Let it drift gives you 24 hours to recover it on this phone.":
                    "Choose Keep it to find your note in Saved. With Let it go, you have 24 hours to recover it on this phone.");
            TextView write=control("Write",()->{
                if(step==WRITE&&current())a.startWriting(item());
            });
            footer.addView(write,-1,-2);
            primary("Continue",()->turn(RETURN));
        }else if(step==MORE){
            eyebrow("AT YOUR OWN PACE");
            title("Make it yours.");
            tip("Choose what you read","In Settings, open Personalisation to change your topics and thought style. Your city sets the clock for both editions.");
            if(!a.universe.inside())tip("Look below the thought","When available, tap One good thing in the morning or One wise line in the evening. You can switch Daily card off in Settings.");
            tip("Share the words","When Share is available, choose a Story, portrait or square image. Your private writing stays out of the picture.");
            tip("Find a favourite","Open "+(a.universe.inside()?"Your sky":"your profile")+", then Saved. Scroll the timeline or choose a date on the calendar.");
            tip("Read on your schedule","Set reminders in Settings → Notifications. To pin a reading or a writing shortcut, open Settings → Home screen widgets.");
            primary("Start my day",()->a.reset(MainActivity.HOME));
        }else if(step==RETURN){
            a.space();
            Orbit wings=a.artwork(Math.floorMod(window,4),Math.min(236,Math.max(110,a.height()-480)),false);
            wings.setFrozen(!a.motion());wings.useButterfly(a.dark,Visits.count(a.prefs),motion);
            a.space();
            eyebrow("YOUR BUTTERFLY");
            title("Come back anytime.");
            copy("Your first visit each day adds a gold line. Miss a day and you lose nothing.");
            copy("Tap "+(a.universe.inside()?"Your sky":"your profile picture")+", then Saved, to revisit readings and notes. There are a few Easter eggs, too.");
            footer.addView(control("More ways to use Statify",()->turn(MORE)),-1,-2);
            primary("Start my day",()->a.reset(MainActivity.HOME));
        }else if(fact==null&&edition==null){
            a.space();a.center("Finding today’s words…",17,a.MUTED,8);a.space();
        }else {
            String words=fact!=null?fact.text:edition.words();
            if(step==OPEN){
                eyebrow(Math.floorMod(window,4)==1?"THIS MORNING":"THIS EVENING");
                TextView quote=title(words);
                quote.setMinimumHeight(a.dp(48));
                a.click(quote,()->{if(step==OPEN)turn(READ);});
                buttonRole(quote);hintTarget=quote;
                copy("Tap the words to open this reading.");
                primary("Open reading",()->turn(READ));
            }else{
                eyebrow("TODAY’S READING");
                title(words).setTextSize(25);
                a.body.addView(new Horizon(a,a.dark,a.zone(),a.motion()),-1,a.dp(55));
                if(fact!=null){
                    paragraph(fact.first);paragraph(fact.second);paragraph(fact.close);
                    source(fact.source,fact.url);
                }else{
                    String[] entry=edition.explanation();
                    if(entry!=null){
                        for(String paragraph:entry[1].split("\n\n"))paragraph(paragraph);
                        if(entry.length>2)source("Read the source",entry[2]);
                    }else copy("You can stop here. If the words bring something to mind, tap Write on the home screen to give it a place.");
                }
                bookmark(false);
            }
        }
        if(step!=READ&&step!=MORE)a.space();
        if(offset>0){
            int restore=offset;
            OneShotPreDrawListener.add(a.scroll,()->{if(page==step)a.scroll.scrollTo(0,restore);});
        }
        if(direction!=0&&motion){
            a.body.setTranslationY(direction*a.dp(12));a.body.setAlpha(.42f);
            a.body.animate().translationY(0).alpha(1).setDuration(ENTER_MS).setInterpolator(Surface.EASE);
        }else{a.body.setTranslationY(0);a.body.setAlpha(1);}
        ViewCompat.setAccessibilityPaneTitle(a.content,step==MORE?"More ways to use Statify":TITLE+", "+(step+1)+" of 5");
        if(motion&&hintTarget!=null)a.clock.postDelayed(hint,HINT_MS);
    }

    private void bookmark(boolean justSaved){
        footer.removeAllViews();
        boolean saved=a.live.client.saved.marked(item());
        LinearLayout line=new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setMinimumHeight(a.dp(60));
        Glyph icon=new Glyph(a,Glyph.SAVE,a.INK,23);
        if(saved)icon.p.setStyle(Paint.Style.FILL_AND_STROKE);
        line.addView(icon,a.dp(42),a.dp(48));
        String location=a.universe.inside()?"Your sky":"Profile";
        TextView label=a.type(saved?"Find it in "+location+" → Saved":"Save for later",16,a.INK,true);
        a.flex(line,label);
        line.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if(!saved){
            a.click(line,()->{
                if(step!=READ||!current())return;
                PauseBook.Item bound=item();
                if(!a.live.client.saved.marked(bound)&&a.changeBookmark(bound,true)==null)return;
                if(showing&&step==READ)bookmark(true);
            });
            buttonRole(line);
        }
        footer.addView(line,-1,-2);
        primary("Continue",()->turn(WRITE));
        if(justSaved&&a.motion()){
            icon.setTranslationY(-a.dp(10));icon.setScaleX(.7f);icon.setScaleY(.7f);
            icon.animate().translationY(0).scaleX(1).scaleY(1).setDuration(SAVE_MS).setInterpolator(Surface.EASE);
        }
    }
    private PauseBook.Item item(){return fact==null?edition.item():a.universe.item(fact);}
    private void source(String name,String url){
        TextView link=a.label(name+" ↗",16,a.INK,14);
        link.setMinHeight(a.dp(52));a.click(link,()->{if(current())a.openSource(url);});buttonRole(link);
    }
    private void eyebrow(String text){
        TextView label=a.label(text,12,a.dark?0xffffcf6b:0xff785210,18);
        label.setLetterSpacing(.12f);label.setTypeface(a.display);
    }
    private TextView title(String words){
        TextView title=a.label(words,words.length()>85?28:32,a.INK,12);
        ViewCompat.setAccessibilityHeading(title,true);
        title.setLineSpacing(0,1.09f);return title;
    }
    private void tip(String name,String detail){
        ViewCompat.setAccessibilityHeading(a.label(name,21,a.INK,24),true);
        a.label(detail,16,a.MUTED,7).setLineSpacing(0,1.28f);
    }
    private void copy(String words){a.label(words,17,a.MUTED,14).setLineSpacing(0,1.25f);}
    private void paragraph(String words){a.label(words,17,a.INK,14).setLineSpacing(0,1.34f);}
    private TextView control(String text,Runnable action){
        TextView button=a.type(text,16,a.INK,true);
        button.setMinWidth(a.dp(60));button.setMinHeight(a.dp(48));button.setGravity(Gravity.CENTER);
        a.click(button,action);buttonRole(button);return button;
    }
    private void primary(String text,Runnable action){
        int bound=step;
        TextView button=a.pill(text,true,()->{if(showing&&step==bound)action.run();});
        button.setTextSize(17);button.setMinHeight(a.dp(56));buttonRole(button);
        footer.addView(button,-1,-2);
        if(step==WHY)hintTarget=button;
    }
    private static void buttonRole(View target){
        target.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View view,AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(view,info);
                info.setClassName(Button.class.getName());
            }
        });
    }
}
