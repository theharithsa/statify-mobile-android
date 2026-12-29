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
    private static final int WHY=0, OPEN=1, READ=2, WRITE=3, PRIVACY=4, SAVED=5,
            MORNING=6, EVENING=7, WIDGETS=8, RETURN=9, MORE=10, INDEX=11;
    private static final String[] CHAPTERS={"Your daily pause","Today’s words","Read and save",
            "Private writing","Encryption & sync","Saved & Calendar","One good thing",
            "Verses & wisdom","Home screen widgets","Your butterfly","Make it yours"};
    private static final int ENTER_MS=310, SAVE_MS=340, HINT_MS=4000, PULSE_MS=220;
    private final MainActivity a;
    private int step,offset,origin,originScroll,widget,growth;
    private long window=-1;
    private HomeEdition edition;
    private SpaceFacts.Fact fact;
    private ReaderCatalog.Entry subject;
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
        out.putInt("guideOffset",showing?a.scroll.getScrollY():offset);
        out.putInt("guideOrigin",origin);out.putInt("guideOriginY",originScroll);
        out.putInt("guideWidget",widget);out.putInt("guideGrowth",growth);
    }
    void restore(Bundle state){
        step=state.getInt("guideStep");window=state.getLong("guideWindow",-1);
        offset=state.getInt("guideOffset");
        origin=state.getInt("guideOrigin");originScroll=state.getInt("guideOriginY");
        widget=state.getInt("guideWidget");growth=state.getInt("guideGrowth");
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
    void reset(){widget=growth=origin=originScroll=0;step=WHY;window=-1;offset=0;edition=null;fact=null;subject=null;reader=null;}
    boolean previous(){
        if(!showing||step==WHY)return false;
        if(step==INDEX)turn(origin);
        else turn(step-1);
        return true;
    }

    boolean canStay(){
        if(!showing||a.live.busy||a.live.ending||!a.live.client.active()
                ||!reader.equals(a.live.client.uid())||window!=a.currentWindow())return false;
        if((step==WHY||step==INDEX)&&edition==null&&fact==null&&!a.live.waiting){
            EditionThought ready=a.live.get(window);
            if(ready!=null||!a.live.waiting)edition=new HomeEdition(a,ready);
        }
        if(subject!=null)return ReaderCatalog.find(a,subject.id)==subject;
        return fact!=null?fact==a.universe.guideFact():edition!=null&&edition.current();
    }
    void show(){
        boolean first=window==-1;
        if(!a.universe.inside()&&!a.subjects.immersive())HomeEdition.sky(a);
        a.homeEdition=null;
        reader=a.live.client.uid();
        if(!first&&window!=a.currentWindow()){step=OPEN;offset=0;}
        window=a.shownWindow=a.currentWindow();
        subject=a.subjects.current();
        fact=a.universe.guideFact();
        edition=null;
        if(fact==null&&subject==null){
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
        if(to==INDEX){origin=step;originScroll=a.scroll.getScrollY();}
        int direction=Integer.compare(to,step);
        offset=step==INDEX&&to==origin?originScroll:0;
        step=to;
        render(direction,true);
    }
    private void render(int direction,boolean animate){
        clearHint();
        final int page=step;
        boolean motion=animate&&a.motion();
        header.removeAllViews();footer.removeAllViews();
        a.body.animate().cancel();a.body.removeAllViews();
        a.body.setPadding(0,0,0,a.dp(14));
        boolean large=a.getResources().getConfiguration().fontScale>1.4f;
        header.setPadding(a.dp(large?16:24),a.dp(6),a.dp(large?16:18),0);
        if(step==WHY&&large){
            LinearLayout mark=new LinearLayout(a);
            mark.addView(new Mark(a,a.INK),a.dp(25),a.dp(25));a.flex(header,mark);
        }else if(step==WHY){
            TextView brand=a.mark(header,25);
            brand.setMaxLines(1);
            brand.setAutoSizeTextTypeUniformWithConfiguration(14,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        else {
            TextView back=control("Back",this::previous);
            back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);a.flex(header,back);
        }
        if(step!=INDEX){
            TextView jump=control("Chapters",()->turn(INDEX));
            jump.setPadding(a.dp(5),0,a.dp(large?16:5),0);
            if(large)jump.setTextSize(14);
            header.addView(jump);
        }
        header.addView(control("Skip",a::back));
        footer.setPadding(a.dp(24),a.dp(6),a.dp(24),a.dp(16));
        a.scroll.setVerticalScrollBarEnabled(step==INDEX);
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
        }else if(step==WRITE&&(subject!=null||fact!=null||edition!=null)){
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
            next();
        }else if(step==INDEX){
            eyebrow("HOW TO USE STATIFY");
            title("Chapters");
            for(int i=0;i<CHAPTERS.length;i++){
                int to=i;
                LinearLayout line=a.row(0);
                line.setMinimumHeight(a.dp(55));
                TextView number=a.type(i<9?"0"+(i+1):String.valueOf(i+1),13,a.MUTED,false);
                number.setMinWidth(a.dp(36));line.addView(number);
                a.flex(line,a.type(CHAPTERS[i],18,a.INK,i==origin));
                Glyph arrow=new Glyph(a,i==origin?"M5 12L10 17L19 7":"M9 5L16 12L9 19",a.INK,18);
                line.addView(arrow,a.dp(26),a.dp(48));
                line.setSelected(i==origin);
                line.setContentDescription(CHAPTERS[i]);
                a.click(line,()->turn(to));buttonRole(line);a.divider(0);
            }
            primary("Resume guide",this::previous);
        }else if(step==PRIVACY){
            study(true);
            eyebrow("ENCRYPTION & SYNC");
            title("Private by design.");
            copy("Your phone encrypts kept notes. Backup uses end-to-end encryption, so Statify can’t read them.");
            copy("Link a phone in Manage devices.");
            copy("Keep your recovery key safe. Find it in Writing & backup.");
            action("Open Saved & sync",()->a.open(DeviceSync.PAGE));next();
        }else if(step==SAVED){
            study(false);
            eyebrow("SAVED");
            title("Find a day again.");
            copy("Tap "+(a.universe.inside()?"Your sky":"your profile picture")+", then Saved. Use the timeline or Calendar.");
            copy("Choose Writing for notes. Tap a thought for its explanation.");
            copy("Bookmarks and encrypted notes sync separately.");
            action("Open Saved",a::openSaved);next();
        }else if(step==MORNING||step==EVENING){
            daily(step==EVENING);
        }else if(step==WIDGETS){
            widgets();
        }else if(step==RETURN){
            butterfly(motion);
        }else if(step==MORE){
            eyebrow("AT YOUR OWN PACE");
            title("Make it yours.");
            tip("Choose what you read","In Settings, open Personalisation to change your topics and thought style. Your city sets the clock for both editions.");
            tip("Share the words","When Share is available, choose a Story, portrait or square image. Your private writing stays out of the picture.");
            tip("Read on your schedule","Set reminders in Settings → Notifications. You can return to any chapter from Settings → How to use Statify.");
            primary("Start my day",()->a.reset(MainActivity.HOME));
        }else if(fact==null&&edition==null&&subject==null){
            a.space();a.center("Finding today’s words…",17,a.MUTED,8);a.space();
        }else {
            String words=subject!=null?subject.text:fact!=null?fact.text:edition.words();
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
                if(subject!=null){
                    paragraph(subject.data.optJSONArray("reading").optString(0));
                    paragraph(subject.data.optJSONArray("reading").optString(1));
                    paragraph(subject.data.optString("close"));source(subject.credit(),subject.url);
                }else if(fact!=null){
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
        if(step!=READ&&step!=MORE&&step!=INDEX)a.space();
        if(offset>0){
            int restore=offset;
            OneShotPreDrawListener.add(a.scroll,()->{if(page==step)a.scroll.scrollTo(0,restore);});
        }
        if(direction!=0&&motion){
            a.body.setTranslationY(direction*a.dp(12));a.body.setAlpha(.42f);
            a.body.animate().translationY(0).alpha(1).setDuration(ENTER_MS).setInterpolator(Surface.EASE);
        }else{a.body.setTranslationY(0);a.body.setAlpha(1);}
        ViewCompat.setAccessibilityPaneTitle(a.content,step==INDEX?"Chapters":CHAPTERS[step]+", "+(step+1)+" of "+CHAPTERS.length);
        if(motion&&hintTarget!=null)a.clock.postDelayed(hint,HINT_MS);
    }

    private void next(){
        int to=step+1;
        primary("Continue",()->turn(to));
    }
    private void action(String name,Runnable run){
        int bound=step;
        footer.addView(control(name,()->{
            if(step==bound&&a.reading==null&&current())run.run();
        }),-1,-2);
    }
    private void study(boolean lock){
        a.space();
        a.body.addView(new GuideIllustration(a,lock),-1,a.dp(Math.min(174,Math.max(96,a.height()-530))));
        a.space();
    }
    void refreshCard(){
        if(!showing||a.reading!=null||(step!=MORNING&&step!=EVENING)||!current())return;
        offset=a.scroll.getScrollY();
        render(0,false);
    }
    private void daily(boolean night){
        HomeEdition.Companion card=edition==null?null:edition.companion(night);
        a.space();
        WisdomArt image=new WisdomArt(a,card!=null?card.art():night?"lotus":"dawn",false);
        image.seek(WisdomArt.DURATION_MS);
        image.rest(true);
        a.body.addView(image,-1,a.dp(Math.min(240,Math.max(115,a.height()-512))));
        a.space();
        eyebrow(night?"EVENING  ·  6 PM":"MORNING  ·  6 AM");
        title(night?"One wise line":"One good thing");
        if(night){
            copy("Tap the evening card below your thought for a verse, its translation and the story behind it.");
            copy("Tap See source for the original. Bookmark it for Saved → Wisdom.");
        }else{
            copy("A hopeful story to start the day. Tap the morning card below your thought to read it and check its source.");
            copy("Bookmark it to read again in Saved → Good things.");
        }
        if(card!=null){
            String name=night?"Open tonight’s reading":"Open today’s story";
            action(name,()->card.open(image));
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            image.setContentDescription(name+" illustration");
            a.click(image,()->{if(current())card.open(image);});buttonRole(image);
        }
        else copy(a.live.goods.enabled()?"Look below regular thoughts when available. Manage Daily card in Settings.":"To see stories and verses with your thoughts, turn on Daily card in Settings.");
        next();
    }

    private void widgets(){
        StatifyWidgets.Kind[] kinds=StatifyWidgets.Kind.values();
        StatifyWidgets.Kind kind=kinds[widget];
        String words=subject!=null?subject.text:fact!=null?fact.text:edition==null||edition.restricted()?null:edition.words();
        a.space();
        View preview=subject!=null?ReaderWidgets.example(a,kind,subject):GuideIllustration.widget(a,kind,window,words,fact==null?null:fact.scene);
        android.graphics.drawable.GradientDrawable backdrop=a.capsule(a.SOFT,0);
        backdrop.setCornerRadius(a.dp(24));preview.setBackground(backdrop);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(-1,a.dp(Math.min(236,Math.max(135,a.height()-504))));
        layout.setMargins(a.dp(24),a.dp(12),a.dp(24),0);
        a.body.addView(preview,layout);
        LinearLayout switcher=a.row(8);
        a.icon(switcher,"Previous widget",Glyph.BACK,()->switchWidget(-1));
        String label=fact!=null&&kind==StatifyWidgets.Kind.THOUGHT?"Today’s sky":
                fact!=null&&kind==StatifyWidgets.Kind.WRITE?"Write":a.getString(kind.title);
        TextView name=a.type(label,20,a.INK,true);
        name.setGravity(Gravity.CENTER);a.flex(switcher,name);
        a.icon(switcher,"Next widget","M9 5L16 12L9 19",()->switchWidget(1));
        eyebrow("WIDGETS  ·  "+(widget+1)+" / "+kinds.length);
        ViewCompat.setAccessibilityHeading(name,true);
        String reading=fact==null?"thought":"fact";
        switch(kind){
            case THOUGHT:copy("Tap for the "+reading+" you see, even after the edition changes. If withdrawn, today’s opens instead.");break;
            case DAYS:copy("See how many days you’ve visited. Only opening Statify counts. Looking at a widget never adds a day.");break;
            case WRITE:copy("Tap to start writing in Statify. Your notes never appear on the widget.");break;
            case ALL:copy("Tap the "+reading+", your day count or the writing shortcut separately. One widget gives you all three.");break;
        }
        copy("Use the arrows to preview. Pin here or in Settings → Home screen widgets.");
        action("Choose a widget",()->{a.usage.record(Usage.Action.WIDGETS);WidgetPicker.show(a);});
        next();
    }
    private void switchWidget(int direction){
        if(step!=WIDGETS||!current())return;
        widget=Math.floorMod(widget+direction,StatifyWidgets.Kind.values().length);
        offset=a.scroll.getScrollY();
        render(direction,true);
    }

    private void butterfly(boolean motion){
        int[] days={1,12,Butterfly.LINES,Butterfly.LINES*2};
        int actual=Visits.count(a.prefs);
        a.space();
        Orbit wings=a.artwork(Math.floorMod(window,4),Math.min(236,Math.max(106,a.height()-534)),false);
        wings.setFrozen(!a.motion());wings.useButterfly(a.dark,days[growth],motion);
        a.space();
        eyebrow("GROWTH PREVIEW  ·  TAP A DAY");
        LinearLayout choices=a.row(8);
        for(int i=0;i<days.length;i++){
            int index=i;
            TextView choice=control(String.valueOf(days[i]),()->{
                if(step!=RETURN||growth==index||!current())return;
                growth=index;
                wings.useButterfly(a.dark,days[index],false);
                if(a.motion()){
                    wings.setScaleX(.94f);wings.setScaleY(.94f);
                    wings.animate().scaleX(1).scaleY(1).setDuration(ENTER_MS).setInterpolator(Surface.EASE);
                }
                for(int n=0;n<choices.getChildCount();n++)highlight((TextView)choices.getChildAt(n),n==index);
            });
            choice.setContentDescription("Day "+days[i]);
            highlight(choice,growth==i);a.flex(choices,choice);
        }
        title("Your butterfly grows.");
        copy("Open Statify on a new day to add a line. Once the wings fill, lines turn gold.");
        copy(actual+(actual==1?" day":" days")+" here. Miss a day and you lose nothing. Widget views don’t count.");
        copy("There are a few Easter eggs, too.");
        action("More ways to use Statify",()->turn(MORE));
        primary("Start my day",()->a.reset(MainActivity.HOME));
    }
    private void highlight(TextView button,boolean selected){
        button.setSelected(selected);button.setTextColor(selected?a.PAPER:a.INK);
        button.setBackground(selected?a.capsule(a.INK,0):null);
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
    private PauseBook.Item item(){return subject!=null?subject.pause(a,window):fact==null?edition.item():a.universe.item(fact);}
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
    private void copy(String words){
        boolean compact=a.height()<700&&step>=PRIVACY;
        a.label(words,compact?16:17,a.MUTED,compact?10:14).setLineSpacing(0,compact?1.2f:1.25f);
    }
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
