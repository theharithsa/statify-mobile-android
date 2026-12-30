package com.statify.app;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import androidx.core.view.WindowCompat;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import static com.statify.app.MainActivity.*;
import static com.statify.app.SpaceFacts.Fact;

/** Owns only the alternate presentation. Account, dates, bookmarks and notes use the reader's normal stores. */
final class SpaceMode {
    static final String FACT="Go closer", FAR="One far thing";
    static final int GROUND=0xff020305, TEXT=0xfff4f7ff, GOLD=0xffffcf6b, CYAN=0xffa8e1ec;
    private final MainActivity a;
    final SpaceSound sound;
    private SpacePictures pictures;
    private SpaceFacts library;
    private SpaceSky sky;
    private Fact today,far,opened,historical;
    private boolean immersive, mixed, failed, entered, travelling, leaving;
    private String lastPage;
    private long lastWindow, calendarRequest;
    private SpaceJourney journey;
    private final Runnable refresh=this::fetch;

    SpaceMode(MainActivity host) {
        a=host;
        sound=new SpaceSound(host);
    }
    float progress(){
        ZonedDateTime t=ZonedDateTime.now(a.zone());
        return ((t.getHour()+18)%12*60+t.getMinute())/720f;
    }
    private boolean morning(){return Math.floorMod(a.currentWindow(),4)==1;}
    private boolean active(){return !failed&&SpaceFacts.open(a.prefs);}
    boolean chip(){
        if(!active())return false;
        long window=a.currentWindow();
        return facts().forWindow(window,false)!=null&&facts().forWindow(window,true)!=null;
    }
    private SpaceFacts facts(){
        if(library==null)library=new SpaceFacts(a,a.prefs);
        return library;
    }
    private SpacePictures pictures(){
        if(pictures==null)pictures=new SpacePictures(a);
        return pictures;
    }
    void fetch(){
        a.subjects.fetch(false);
        if(SpaceFacts.preview(a.prefs)||!Agreement.current(a.prefs)||!a.live.client.active()||
                !a.live.client.networkLibrary()||!a.usage.answered())return;
        long ticket=++calendarRequest;
        String user=a.live.client.uid();
        String day=Visits.date(a.currentWindow()).toString();
        a.live.client.spaceCalendar(day).addOnCompleteListener(result->{
            if(ticket!=calendarRequest||!result.isSuccessful()||a.isDestroyed()||a.isFinishing()||!a.live.client.active()||
                    !user.equals(a.live.client.uid()))return;
            Map<String,Object> data=result.getResult();
            if(!(data.get("open") instanceof Boolean))return;
            boolean open=Boolean.TRUE.equals(data.get("open"));
            String json=open?new JSONObject(data).toString():"";
            if(json.length()>110000)return;
            if(open==active()&&json.equals(a.prefs.getString(SpaceFacts.CALENDAR,"")))return;
            a.prefs.edit().putBoolean(SpaceFacts.OPEN,open).putString(SpaceFacts.CALENDAR,json).apply();
            library=null;
            if(!open){sound.stop();cancelJourney();a.selection.remove(SpaceFacts.TOPIC);}
            if(a.live.busy||LINE.equals(a.page))return;
            if(!open&&(FACT.equals(a.page)||FAR.equals(a.page)))a.reset(HOME);
            else if(TOPICS.equals(a.page)||HOME.equals(a.page)||ReaderGuide.TITLE.equals(a.page)||immersive)a.draw(0);
        });
    }
    void resume(){
        if(immersive||journey!=null)sound.resume();
        if(sky!=null)sky.start();
        music();
        a.clock.removeCallbacks(refresh);a.clock.post(refresh);
    }
    void pause(){
        a.clock.removeCallbacks(refresh);
        sound.hide();
        if(sky!=null)sky.stop();
        if(journey!=null)journey.freeze();
    }
    void destroy(){
        cancelJourney();sound.hide();
        if(pictures!=null)pictures.close();
    }
    void prepare(){
        if(sky!=null)sky.stop();
        sky=null;
        travelling=false;
        long window=a.currentWindow();
        Set<String> choices=new EditionBook(a.prefs).categories();
        boolean pending=INTRO.equals(a.page)||CUSTOM.equals(a.page);
        if(pending)choices=a.selection;
        boolean selected=active()&&choices.contains("space")&&a.live.client.active()&&Agreement.current(a.prefs);
        today=selected?facts().forWindow(window,false):null;
        far=selected?facts().forWindow(window,true):null;
        boolean ready=today!=null&&far!=null;
        mixed=ready&&SpaceFacts.mixed(choices,window);
        immersive=ready&&SpaceFacts.only(choices)&&!TOPICS.equals(a.page)&&!WELCOME.equals(a.page)&&!Agreement.screen(a.page);
        if(immersive){
            a.dark=true;a.PAPER=GROUND;a.INK=TEXT;a.MUTED=0xffc3cddd;a.SOFT=0x2effffff;a.GRAY=0xff141e30;
            a.scroll.setBackgroundColor(GROUND);a.stage.setBackgroundColor(GROUND);
            androidx.core.view.WindowInsetsControllerCompat control=WindowCompat.getInsetsController(a.getWindow(),a.stage);
            control.setAppearanceLightStatusBars(false);control.setAppearanceLightNavigationBars(false);
        }
        if(!immersive&&journey==null)sound.hide();
        if(HOME.equals(a.page)){opened=null;historical=null;}
        if(detail()){
            Fact selectedFact=opened;
            opened=null;
            if(selectedFact!=null&&ready)
                for(Fact f:facts().facts)if(f.id.equals(selectedFact.id))opened=f;
            if(ready&&selectedFact!=null&&selectedFact==historical&&visible(historical))opened=historical;
            if(opened==null)opened=FAR.equals(a.page)?far:today;
        }
        music();
    }

    void music(){
        if(journey!=null){if(journey.frozen)journey.resume();return;}
        boolean enabled=immersive&&(HOME.equals(a.page)||FACT.equals(a.page)||FAR.equals(a.page)
                ||PROFILE.equals(a.page)||INTRO.equals(a.page)||OPTIONS.equals(a.page));
        if(enabled)sound.resume();
        sound.play(enabled?(morning()?R.raw.universe_morning:R.raw.universe_evening):0,
                enabled?SpaceScene.seedOf((opened==null?today:opened).id):0);
    }
    void toggle(){
        a.prefs.edit().putBoolean("universe.sound",!sound.enabled()).apply();
        music();a.draw(0);
    }
    void continueWith(TextView origin,Runnable after){
        if(!SpaceFacts.only(a.selection)||!chip()||!a.motion()||a.prefs.getBoolean("universe.travelled",false)){
            after.run();return;
        }
        if(journey!=null)return;
        Fact target=facts().forWindow(a.currentWindow(),false);
        if(target==null){after.run();return;}
        journey=new SpaceJourney(a,origin,target,pictures(),()->{
            journey=null;
            a.prefs.edit().putBoolean("universe.travelled",true).apply();
            sound.stop();after.run();
        });
        journey.begin();sound.resume();sound.play(R.raw.universe_journey,.5f);
    }
    boolean skip(){if(journey==null)return false;journey.finish(true);return true;}
    private void cancelJourney(){if(journey!=null)journey.finish(false);journey=null;}
    boolean inside(){return immersive;}
    boolean detail(){return FACT.equals(a.page)||FAR.equals(a.page);}
    boolean isSkyEdition(){return immersive||mixed;}
    boolean canOpenPin(){return today!=null&&far!=null&&active();}
    Fact pinned(WidgetTap tap,SpaceFacts book){
        if(!canOpenPin()||tap.window>a.currentWindow())return null;
        Fact shown=(book==null?facts():book).forWindow(tap.window,false);
        return shown!=null&&shown.id.equals(tap.id)&&visible(shown)?shown:null;
    }
    void usePin(WidgetTap tap,Fact exact){
        if(!canOpenPin())return;
        Fact fact=exact!=null?exact:today;
        if(tap.destination==StatifyWidgets.Kind.WRITE){
            long window=exact!=null?tap.window:a.currentWindow();
            a.startWriting(a.pauses.item(Edition.id(window),"",fact.text));
        }else{
            if(exact!=null&&!facts().facts.contains(exact))historical=exact;
            open(fact,false);
        }
    }
    boolean home(){
        if(!immersive&&!mixed)return false;
        if(immersive)universeHome();else ordinaryFact();
        return true;
    }
    void fallback(){
        failed=true;immersive=mixed=false;sound.stop();a.begin();
    }
    private void ordinaryFact(){
        LinearLayout header=a.pinHeader(null,null);
        ProfileAvatar profile=new ProfileAvatar(a,true);
        a.click(profile,()->a.open(PROFILE));header.addView(profile,a.dp(48),a.dp(48));
        a.icon(header,"Settings",Glyph.SETTINGS,()->a.open(OPTIONS));
        a.artwork(morning()?1:3,200,false);
        a.click(a.label(today.text,32,a.INK,16),()->open(today,false));
        actions(today,"Stay with this thought",()->open(today,false));
        a.button("Write",true,18,()->write(today));
    }
    private void open(Fact f,boolean other){
        opened=f;a.open(other?FAR:FACT);
    }
    Fact guideFact(){return isSkyEdition() && today!=null && visible(today) ? today : null;}
    PauseBook.Item item(Fact fact){
        return a.pauses.item(Edition.id(a.currentWindow()),"",fact.text);
    }
    private void write(Fact fact){a.startWriting(item(fact));}
    private void share(Fact fact){ThoughtShare.openSpace(a,fact);}
    private TextView medium(TextView t){
        t.setTypeface(a.getResources().getFont(R.font.space_medium));
        t.setLineSpacing(0,1.1f);t.setLetterSpacing(-.039f);return t;
    }
    private void actions(Fact fact,String label,Runnable open){
        LinearLayout row=a.row(10);
        TextView closer=a.type(label,16,immersive?CYAN:a.INK,true);
        if(immersive){
            closer.setText(label+"   ───");
            closer.setContentDescription(label);
        }
        closer.setMinHeight(a.dp(48));closer.setGravity(Gravity.CENTER_VERTICAL);
        a.click(closer,open);a.flex(row,closer);
        a.icon(row,"Share",Glyph.SHARE,()->share(fact));
        if(immersive && a.getResources().getConfiguration().fontScale<=1.25f){
            TextView share=a.type("Share",15,a.MUTED,false);
            share.setGravity(Gravity.CENTER);share.setMinHeight(a.dp(48));
            share.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            a.click(share,()->share(fact));row.addView(share);
        }
    }
    private SpaceSky background(Fact fact,boolean close){
        sky=new SpaceSky(a,pictures(),fact,morning(),close);
        return sky;
    }
    private void universeHome(){
        LinearLayout root=a.body;
        FrameLayout panorama=new FrameLayout(a);
        root.addView(panorama,-1,-2);
        SpaceSky background=background(today,false);
        panorama.addView(background,-1,-1);
        LinearLayout panel=a.column();
        panorama.addView(panel,-1,-2);
        a.body=panel;
        LinearLayout top=a.row(4);top.setPadding(a.dp(24),a.dp(4),a.dp(10),0);
        TextView title=a.type("Statify",20,TEXT,true);a.flex(top,title);
        String wave=sound.enabled()?"M4 10V14M8 6V18M12 3V21M16 6V18M20 10V14":"M4 12H20M5 5L19 19";
        a.icon(top,sound.enabled()?"Music on. Turn off":"Music off. Turn on",wave,this::toggle);
        ProfileAvatar profile=new ProfileAvatar(a,true);
        profile.setContentDescription("Your sky");a.click(profile,()->a.open(PROFILE));
        top.addView(profile,a.dp(48),a.dp(48));
        a.icon(top,"Settings",Glyph.SETTINGS,()->a.open(OPTIONS));
        int days=Visits.count(a.prefs);
        int height=(int)(a.getResources().getDisplayMetrics().heightPixels/a.getResources().getDisplayMetrics().density);
        boolean compact=height<740;
        int hero=Math.max(122,Math.min(244,height-525));
        SpaceWings wings=new SpaceWings(a,days);panel.addView(wings,-1,a.dp(hero));
        wings.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        wings.setContentDescription("Butterfly made of stars");
        wings.setOnClickListener(v->{wings.beat();sound.bell();});
        TextView count=a.label(days+(days==1?" day here.":" days here.")+" Today’s star is gold.",14,a.MUTED,6);
        android.text.SpannableString countLine=new android.text.SpannableString(count.getText());
        countLine.setSpan(new android.text.style.ForegroundColorSpan(GOLD),0,countLine.toString().indexOf('.')+1,0);
        count.setText(countLine);
        TextView text=medium(a.label(today.text,compact?30:34,TEXT,10));a.click(text,()->open(today,false));
        actions(today,"Go closer",()->open(today,false));
        View quiet=new View(a);
        panel.addView(quiet,-1,a.dp(compact?82:108));
        quiet.setOnClickListener(v->background.sparkle(background.getWidth()*.78f,background.getHeight()*.66f));
        quiet.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        TextView next=a.label(morning()?"The sky changes at 6 pm":"The sky changes at 6 am",13,a.MUTED,0);
        next.setShadowLayer(a.dp(4),0,0,GROUND);next.setGravity(Gravity.END);next.setPadding(a.dp(24),0,a.dp(24),a.dp(compact?82:110));
        // Keep the horizon below the text even when accessibility fonts reflow the headline.
        panel.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(v.getHeight()>0)background.align((quiet.getTop()+quiet.getHeight()*.44f)/v.getHeight(),
                    (next.getTop()+next.getHeight()*.21f)/v.getHeight());
        });
        a.body=root;
        LinearLayout doors=a.row(10);doors.setBaselineAligned(false);
        door(doors,FAR,far.name,far,()->open(far,true));
        View divider=new View(a);divider.setBackgroundColor(a.SOFT);doors.addView(divider,1,a.dp(90));
        door(doors,"Write","Keep it, or let it drift",null,()->write(today));
        long window=a.currentWindow();
        if(a.motion()&&(!entered||lastWindow!=window||!HOME.equals(lastPage))){
            for(int i=0;i<panel.getChildCount();i++)a.rise(panel.getChildAt(i),i*50);
            background.setAlpha(0);background.animate().alpha(1).setDuration(1000);
        }
        entered=true;lastWindow=window;
    }
    private void door(LinearLayout row,String title,String subtitle,Fact fact,Runnable action){
        LinearLayout box=a.column();box.setGravity(Gravity.CENTER);box.setMinimumHeight(a.dp(106));
        box.setPadding(a.dp(7),0,a.dp(7),0);
        if(fact==null)box.addView(new Glyph(a,Glyph.WRITE,TEXT,24),a.dp(40),a.dp(40));
        else box.addView(new SpaceMark(a,fact.scene),a.dp(66),a.dp(40));
        TextView t=a.type(title,15,TEXT,true);t.setGravity(Gravity.CENTER);box.addView(t);
        TextView sub=a.type(subtitle,13,a.MUTED,false);sub.setGravity(Gravity.CENTER);sub.setPadding(0,a.dp(5),0,0);
        box.addView(sub);a.flex(row,box);a.click(box,action);
    }
    void reading(){
        final Fact f=opened;
        if(f==null||!active()){a.clock.post(()->a.reset(HOME));return;}
        if(immersive){
            SpaceSky picture=background(f,true);
            int width=(int)(a.getResources().getDisplayMetrics().widthPixels/a.getResources().getDisplayMetrics().density);
            int h=a.dp(Math.min(465,Math.max(294,(int)(width*.96))));
            a.body.addView(picture,-1,h);
        }
        medium(a.label(f.text,30,a.INK,14));
        for(String p:new String[]{f.first,f.second,f.close}){
            TextView t=a.label(p,17,p.equals(f.close)&&immersive?GOLD:a.INK,17);
            t.setTextSize(16.5f);t.setLineSpacing(0,1.35f);
        }
        TextView link=a.label(SpaceFacts.credit(f.source),15,immersive?CYAN:a.INK,18);
        link.setContentDescription(SpaceFacts.credit(f.source)+". Open the "+f.source+" page");
        link.setMinHeight(a.dp(58));a.click(link,()->a.openSource(f.url));
        LinearLayout actions=a.row(10);
        a.saveControl(actions,item(f));
        a.icon(actions,"Share",Glyph.SHARE,()->share(f));
        a.icon(actions,"Report this fact",Glyph.FLAG,()->report(f));
        a.button("Write about it",true,14,()->write(f));
        if(immersive&&facts().facts.size()>1)a.button("Travel on",false,10,()->travel(f));
    }
    private void report(Fact f){
        new android.app.AlertDialog.Builder(a).setTitle("Report this fact?")
                .setMessage("Send the fact ID for another check. No writing is shared.")
                .setNegativeButton("Cancel",null).setPositiveButton("Report",(d,i)->{
                    if(SpaceFacts.preview(a.prefs)){a.toast("Preview only. No report sent.");return;}
                    a.live.client.reportSpace(f.id).addOnCompleteListener(r->{
                        if(r.isSuccessful()){historical=null;a.toast("Reported for review");if(opened==f)a.back();fetch();}
                        else a.toast("Couldn’t send your report. Try again.");
                    });
                }).show();
    }
    private boolean visible(Fact f){
        return f.day.isEmpty()||f.day.compareTo(Visits.date(a.currentWindow()).toString())<=0;
    }
    private void travel(Fact from){
        if(travelling)return;
        List<Fact> available=new ArrayList<>();
        Set<String> seen=new HashSet<>(a.prefs.getStringSet("universe.seen",Collections.emptySet()));
        seen.add(from.id);
        for(Fact f:facts().facts)if(visible(f)&&!seen.contains(f.id)&&!f.scene.name.equals(from.scene.name))available.add(f);
        if(available.isEmpty()){
            seen.clear();seen.add(from.id);
            for(Fact f:facts().facts)if(visible(f)&&!f.id.equals(from.id))available.add(f);
        }
        if(available.isEmpty())return;
        a.prefs.edit().putStringSet("universe.seen",seen).apply();
        Fact target=available.get(0);
        travelling=true;
        pictures().request(target,morning(),progress(),1,0,b->{});
        FrameLayout before=a.content;
        if(a.motion()){
            if(sky!=null)sky.animate().scaleX(1.38f).scaleY(1.38f).setDuration(980);
            before.animate().alpha(.08f).setDuration(980);
        }
        a.clock.postDelayed(()->{
            if(a.content!=before||a.isDestroyed()||!travelling)return;
            opened=target;a.draw(0);
            if(a.motion()){a.content.setAlpha(0);a.content.animate().alpha(1).setDuration(640);}
        },a.motion()?1000:0);
    }
    void profile(){
        SpaceWings wings=new SpaceWings(a,Visits.count(a.prefs));a.body.addView(wings,-1,a.dp(216));
        wings.setOnClickListener(v->wings.beat());
    }
    void settings(){
        a.switchOption("Music",sound::enabled,this::toggle);
        a.option("Come back to Earth","",()->{
            leaving=true;a.live.restore();a.selection.clear();a.live.sync=false;
            a.live.save();
        });
    }
    boolean returned(){
        if(!leaving)return false;
        leaving=false;
        if(!a.prefs.getStringSet("categories",Collections.emptySet()).isEmpty())return false;
        a.reset(HOME);a.open(CUSTOM);a.open(TOPICS);return true;
    }
    void drawn(){lastPage=a.page;}
}
