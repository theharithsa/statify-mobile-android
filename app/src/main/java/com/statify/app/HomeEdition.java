package com.statify.app;

import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.core.view.ViewCompat;
import java.time.LocalDate;

/** The same edition stays bound to its words while either reading page is open. */
final class HomeEdition {
    private final MainActivity a;
    private final long window;
    private final EditionThought shown;
    private final String thought,id;
    private final boolean evening;
    private final LocalDate day;
    private final int gold;
    private final int accent;
    private final int slot;
    private View thoughtTarget, writeTarget;

    // Shortcuts use the same guarded actions as a tap on the current edition.
    View widgetTarget(StatifyWidgets.Kind kind){
        switch(kind){
            case THOUGHT:return thoughtTarget;
            case WRITE:return writeTarget;
            default:return null;
        }
    }

    HomeEdition(MainActivity host, EditionThought edition) {
        a=host;
        window=a.shownWindow;
        shown=edition;
        day=Visits.date(window);
        slot=Math.floorMod(window,4);
        evening=slot==3;
        thought=shown==null ? ThoughtLibrary.forWindow(a,window,a.live.client) : shown.thought;
        id=shown==null?VisibleThought.id(a.prefs,window):shown.thoughtId;
        gold=a.dark?0xffffcf6b:0xffd2930f;
        accent=a.dark?0xffffcf6b:0xff7c540c;
    }

    static void sky(MainActivity a) {
        a.PAPER=a.dark?0xff070707:0xfffffefb;
        a.INK=a.dark?0xfffdfaf4:0xff1c1a17;
        a.MUTED=a.dark?0xffb9b4aa:0xff6a645a;
        a.SOFT=a.dark?0xff38342d:0xffddd5c5;
        a.content.setBackgroundColor(0);
        a.scroll.setBackgroundColor(0);
        a.stage.setBackground(a.sky=new ReaderSky(a));
    }

    String words(){return thought;}
    String[] explanation(){
        if(shown!=null&&shown.sensitive)return null;
        String[] entry=Reflection.find(a,thought);
        return entry!=null&&entry[0].equals(id)?entry:null;
    }

    void draw() {
        int days=Visits.count(a.prefs);
        int scaleCost=(int)(120*Math.max(0,a.getResources().getConfiguration().fontScale-1));
        int hero=Math.max(120,Math.min(262,a.height()-556-scaleCost));
        Orbit orbit=a.todayArt=a.artwork(slot,hero,false);
        boolean first=day.equals(a.live.drawVisit);
        orbit.useButterfly(a.dark,days,first);
        if(first)androidx.core.view.OneShotPreDrawListener.add(orbit,()->{
            if(a.todayArt==orbit && day.equals(a.live.drawVisit))a.live.drawVisit=null;
        });
        LinearLayout visit=a.row(0);
        visit.setPadding(a.dp(26),0,a.dp(26),0);
        View line=new View(a);line.setBackground(a.capsule(gold,0));
        visit.addView(line,a.dp(18),a.dp(3));
        TextView count=a.type("  "+days+(days==1?" day here.":" days here."),14,a.INK,true);
        visit.addView(count);
        TextView goldLine=a.type(" Today’s line is gold.",14,a.MUTED,false);
        float needed=count.getPaint().measureText(count.getText().toString())
                +goldLine.getPaint().measureText(goldLine.getText().toString())+a.dp(68);
        if(needed>a.dp(a.getResources().getConfiguration().screenWidthDp)){
            goldLine.setPadding(a.dp(24),a.dp(3),a.dp(24),0);
            a.body.addView(goldLine,-1,-2);
        }else a.flex(visit,goldLine);
        int width=a.getResources().getConfiguration().screenWidthDp;
        int size=thought.codePointCount(0,thought.length())>92?28:Math.min(36,Math.max(33,Math.round(33*width/392f)));
        TextView quote=a.label(thought,size,a.INK,18);
        quote.setPadding(a.dp(26),a.dp(18),a.dp(26),a.dp(5));
        quote.setLetterSpacing(-.04f);
        quote.setMinHeight(a.dp(48));
        ViewCompat.setAccessibilityHeading(quote,true);
        if(android.os.Build.VERSION.SDK_INT>=29)quote.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
        // The reader lifts this exact text, including its live layout and tap target.
        String[] reflection=explanation();
        a.bindReflection(quote,orbit,reflection);
        thoughtTarget=quote;
        LinearLayout tools=a.row(0);
        tools.setPadding(a.dp(26),0,a.dp(26),0);
        LinearLayout hint=new LinearLayout(a);
        hint.setGravity(Gravity.CENTER_VERTICAL);
        hint.setMinimumHeight(a.dp(48));
        String label=reflection==null?"Open thought":"Stay with this thought";
        TextView open=a.type(label,16,accent,true);
        hint.addView(open,-2,-2);
        View dash=new View(a);dash.setBackground(a.capsule(accent,0));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(a.dp(30),a.dp(2));
        lp.leftMargin=a.dp(12);hint.addView(dash,lp);
        a.click(hint,quote::performClick);
        a.flex(tools,hint);
        if(a.motion()){
            dash.setPivotX(0);
            dash.setScaleX(.25f);
            dash.animate().scaleX(1f).setDuration(1530).setInterpolator(Surface.EASE);
        }
        if(canShare()){
            LinearLayout share=new LinearLayout(a);
            share.setGravity(Gravity.CENTER);
            share.setMinimumHeight(a.dp(48));
            share.setMinimumWidth(a.dp(48));
            share.setPadding(a.dp(10),0,0,0);
            share.addView(new Glyph(a,Glyph.SHARE,a.INK,21),a.dp(24),a.dp(24));
            TextView shareLabel=a.type("Share",15,a.INK,true);
            shareLabel.setPadding(a.dp(5),0,0,0);
            share.addView(shareLabel,-2,-2);
            share.setContentDescription("Share thought");
            a.click(share,()->{if(active())share();});
            tools.addView(share,-2,-2);
        }
        a.sharedCount=a.center("",14,a.MUTED,0);
        a.sharedCount.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        a.updatePresence();
        a.space();
        LinearLayout previous=a.body;
        land=a.column();previous.addView(land,-1,-2);
        a.body=land;
        a.body.addView(new Horizon(a,a.dark,a.zone(),a.motion()),-1,a.dp(64));
        TextView next=a.label("Next edition at "+(evening?"6 am":"6 pm"),13,a.MUTED,0);
        next.setGravity(Gravity.END);
        a.goodPanel=a.column();
        a.goodPanel.setPadding(a.dp(14),a.dp(9),a.dp(14),a.dp(8));
        a.body.addView(a.goodPanel,-1,-2);
        doors();
        a.body=previous;
    }

    private LinearLayout land;
    void horizon(float progress){
        if(land==null)return;
        land.setTranslationY(a.dp(250)*progress);
        land.setAlpha(1-progress);
    }

    boolean current(){
        if(!a.live.client.active()||window!=a.currentWindow()||a.live.needsRefresh(window))return false;
        String visible=VisibleThought.id(a.prefs,window);
        if(!java.util.Objects.equals(id,visible)||id!=null&&OnlineLibrary.hidden("thought",id))return false;
        if(shown==null)return id==null||VisibleThought.local(a.prefs,window);
        EditionThought actual=a.live.current;
        return !VisibleThought.local(a.prefs,window)&&shown.matches(City.restore(a.prefs))
                &&shown.expiresMs>System.currentTimeMillis()
                &&(actual==null||actual.thoughtId.equals(id)&&actual.sensitive==shown.sensitive&&actual.thought.equals(thought));
    }
    private boolean active(){
        return a.reading==null&&!a.live.busy&&MainActivity.HOME.equals(a.page)&&current();
    }

    private LinearLayout door(String art, String title, String caption, Runnable tap){
        LinearLayout side=a.column();
        side.setMinimumHeight(a.dp(48));
        side.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        side.setPadding(a.dp(7),0,a.dp(7),a.dp(5));
        side.addView(new WisdomArt(a,art,true),a.dp(94),a.dp(74));
        TextView heading=a.type(title,17,a.INK,true);
        heading.setGravity(Gravity.CENTER_HORIZONTAL);
        heading.setPadding(0,a.dp(6),0,a.dp(3));side.addView(heading,-1,-2);
        TextView detail=a.type(caption,13,a.MUTED,false);
        detail.setGravity(Gravity.CENTER_HORIZONTAL);
        side.addView(detail,-1,-2);
        a.click(side,tap);
        return side;
    }

    // The tour may describe both editions but can only open the card Home would show now.
    Companion companion(boolean night){
        if(night!=evening||restricted()||!a.live.goods.visible())return null;
        LocalDate date=a.live.client.cardDate(day);
        DailyCard.Wisdom book=evening?DailyCard.library(a).evening(date):null;
        GoodThing story=evening?null:a.live.goods.forDay(date,a.zone().getId());
        if(book==null&&story==null)return null;
        if(book!=null?OnlineLibrary.hidden("wisdom",book.id):OnlineLibrary.hidden("news",story.id))return null;
        return new Companion(book,story);
    }
    boolean restricted(){return shown!=null&&shown.sensitive;}
    final class Companion {
        final DailyCard.Wisdom book;
        private final GoodThing story;
        Companion(DailyCard.Wisdom book,GoodThing story){this.book=book;this.story=story;}
        String art(){return evening?book.art:WisdomArt.storyKey(story);}
        void open(View anchor){
            if(a.reading!=null||!anchor.isAttachedToWindow()||!current())return;
            Companion now=companion(evening);
            if(now==null||!(evening?book.id.equals(now.book.id):story.id.equals(now.story.id)))return;
            a.reading=new ReadingLayer(a,anchor,evening?"Wisdom":"Good thing");
            if(evening)a.reading.wisdom(now.book);
            else a.reading.story(now.story);
            a.usage.record(evening?Usage.Action.WISDOM:Usage.Action.GOOD_NEWS);
        }
    }

    // Only the two doors change when a public news download finishes.
    void doors(){
        if (a.goodPanel==null || !MainActivity.HOME.equals(a.page) || a.reading!=null || window!=a.shownWindow) return;
        writeTarget=null;
        a.goodPanel.removeAllViews();
        if(window!=a.currentWindow()||City.restore(a.prefs)==null)return;
        LinearLayout pair=new LinearLayout(a){
            // A wrapped daily heading still leaves both descriptions on the same baseline.
            @Override protected void onMeasure(int width,int height){
                super.onMeasure(width,height);
                if(getChildCount()!=3)return;
                View title=((LinearLayout)getChildAt(0)).getChildAt(1);
                View writeTitle=((LinearLayout)getChildAt(2)).getChildAt(1);
                if(writeTitle.getMinimumHeight()!=title.getMeasuredHeight()){
                    writeTitle.setMinimumHeight(title.getMeasuredHeight());
                    super.onMeasure(width,height);
                }
            }
        };
        pair.setBaselineAligned(false);
        a.goodPanel.addView(pair,-1,-2);
        Companion card=companion(evening);
        if(card!=null){
            LinearLayout left=door(card.art(),evening?"One wise line":"One good thing",
                    evening?card.book.origin():"Today’s story",()->{
                if(active())card.open(pair.getChildAt(0));
            });
            pair.addView(left,new LinearLayout.LayoutParams(0,-1,1));
            View split=new View(a);split.setBackgroundColor(a.SOFT);
            pair.addView(split,a.dp(1),-1);
        }
        PauseBook.Item current=item();
        LinearLayout write=door("write","Write", !current.line.isEmpty()?"Edit writing":
                day.toString().equals(a.live.pausedDate)?"You paused today.":"Keep it, or let it go",()->{
            if(active())a.startWriting(item());
        });
        writeTarget=write;
        pair.addView(write,new LinearLayout.LayoutParams(0,-1,1));
    }

    PauseBook.Item item(){
        String edition=Edition.id(window);
        PauseBook.Item local=shown==null?a.pauses.offline(edition,VisibleThought.id(a.prefs,window),thought,a)
                :a.pauses.item(edition,shown.thoughtId,thought);
        if(shown!=null&&shown.sensitive)local=local.restrict();
        return a.live.client.history.enabled()&&local.thoughtId.equals(a.live.syncedSaves.get(edition))
                ?local.bookmark(true):local;
    }

    boolean canShare(){return id!=null&&(shown==null||!shown.sensitive);}

    private void share(){
        if(!current()||!canShare()){a.reset(MainActivity.HOME);return;}
        ThoughtShare.open(a,thought,slot,a.dark);
    }

    void actions(LinearLayout actions){
        if(!current())return;
        if(a.reportable(shown)&&!shown.sensitive){
            if(!a.book.voted(shown)){
                a.icon(actions,"Helpful",Glyph.HEART,()->{if(current())a.vote(shown,true,actions);});
                a.icon(actions,"Less like this",Glyph.LESS,()->{if(current())a.vote(shown,false,actions);});
            }else a.savedVote(actions);
        }
        a.flex(actions,new View(a));
        a.saveControl(actions,item(),this);
        if(canShare())a.icon(actions,"Share thought",Glyph.SHARE,this::share);
        if(id!=null&&!OnlineLibrary.hidden("thought",id))a.icon(actions,"Report this thought",Glyph.FLAG,
                ()->{if(current())a.reportReading("thought",id,thought);});
    }
}
