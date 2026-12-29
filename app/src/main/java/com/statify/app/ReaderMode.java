package com.statify.app;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;
import com.statify.app.ReaderCatalog.Entry;
import static com.statify.app.MainActivity.*;

/** A composition inside the signed-in reader. It has no account, saved or writing store of its own. */
final class ReaderMode {
    static final String PAGE="Reading";
    final MainActivity a;
    private long ticket,window,openedWindow;
    private String opened;
    private Entry today,entry;
    private ReaderPack pack;
    private ReaderPaper ground;
    private JSONObject item;
    private LinearLayout body;
    private String style;
    private int paper,ink,tint,light;
    private float wave;
    private boolean dark,large,full;
    ReaderMode(MainActivity host){a=host;}
    private int dp(float value){return Math.round(value*a.getResources().getDisplayMetrics().density);}
    private float width(){return a.getResources().getDisplayMetrics().widthPixels/a.getResources().getDisplayMetrics().density;}
    private boolean signed(){
        return a.live.client.active()&&!a.live.ending&&Agreement.current(a.prefs)&&a.usage.answered();
    }
    void save(android.os.Bundle out){
        out.putString("subjectId",opened);out.putLong("subjectWindow",openedWindow);
    }
    void restore(android.os.Bundle state){
        opened=state.getString("subjectId");openedWindow=state.getLong("subjectWindow");
    }
    void profile(){a.body.addView(scene(true),-1,dp(120));}
    private long lastRequest;
    private String requestUser,requestDay;
    void fetch(boolean manual){
        if(!signed()||!a.live.client.networkLibrary())return;
        String user=a.live.client.uid(),day=Visits.date(a.currentWindow()).toString();
        long now=android.os.SystemClock.elapsedRealtime();
        if(!manual&&user.equals(requestUser)&&day.equals(requestDay)&&now-lastRequest<60000)return;
        lastRequest=now;requestUser=user;requestDay=day;
        long request=++ticket;
        a.live.client.readerDay(day).addOnCompleteListener(task->{
            if(!task.isSuccessful()||a.isDestroyed()||a.isFinishing()||request!=ticket||!signed()
                    ||!user.equals(a.live.client.uid())||!day.equals(Visits.date(a.currentWindow()).toString()))return;
            try{
                JSONObject payload=new JSONObject(task.getResult());
                if(!day.equals(payload.getString("day")))return;
                String raw=payload.toString();
                ReaderCatalog.parse(a,raw);
                boolean changed=!raw.equals(a.prefs.getString(ReaderCatalog.KEY,""))||a.prefs.getLong(ReaderCatalog.UNTIL,0)<=System.currentTimeMillis();
                a.prefs.edit().putString(ReaderCatalog.KEY,raw)
                    .putLong(ReaderCatalog.UNTIL,System.currentTimeMillis()+86400000L).apply();
                if(!changed||a.live.busy||a.reading!=null||a.live.draft!=null||LINE.equals(a.page))return;
                if(HOME.equals(a.page)||PAGE.equals(a.page)||TOPICS.equals(a.page)||SAVED.equals(a.page)||ReaderGuide.TITLE.equals(a.page))a.draw(0);
            }catch(Exception invalid){ /* Keep the last bounded local calendar until expiry. */ }
        });
    }
    void addChoices(List<String> options,List<String> names,Set<String> available){
        if(!signed())return;
        ReaderCatalog data=ReaderCatalog.get(a);
        for(String key:ReaderCatalog.IDS)if(data.ready(key,a.currentWindow())){
            available.add(key);options.add(key);names.add(data.packs.get(key).name);
        }
    }
    Entry current(){return today;}
    boolean immersive(){return full;}
    void prepare(){
        today=entry=null;full=false;ground=null;
        if(!signed()||WELCOME.equals(a.page)||Agreement.screen(a.page))return;
        ReaderCatalog data=ReaderCatalog.get(a);
        Set<String> choices=INTRO.equals(a.page)||CUSTOM.equals(a.page)?a.selection:a.book.categories();
        window=a.currentWindow();today=data.current(choices,window);
        entry=today;
        if(PAGE.equals(a.page)){
            entry=data.rows.get(opened);window=openedWindow;
        }else if(LINE.equals(a.page)&&a.live.writing!=null){
            Entry linked=data.rows.get(a.live.writing.thoughtId);
            if(linked!=null)entry=linked;
        }
        if(entry==null)return;
        full=!TOPICS.equals(a.page)&&(choices.size()==1||PAGE.equals(a.page)&&!choices.contains(entry.category));
        pack=entry.pack;style=pack.scene;item=entry.data;
        large=width()<350||a.getResources().getConfiguration().fontScale>1.25f;
        dark=a.dark;wave=a.prefs.getFloat(ReaderCatalog.WAVE,0);
        if(!full)return;
        int[] colors=pack.palette[dark?1:0];
        paper=a.PAPER=colors[0];ink=a.INK=colors[1];tint=a.MUTED=colors[2];light=colors[3];
        a.SOFT=androidx.core.graphics.ColorUtils.blendARGB(paper,ink,.22f);
        a.GRAY=androidx.core.graphics.ColorUtils.blendARGB(paper,ink,.08f);
        a.regular=pack.body;a.display=pack.display;
        a.stage.setBackgroundColor(paper);a.scroll.setBackgroundColor(0);
        ground=new ReaderPaper(a,style,colors,dark,false);
        ground.position(wave);
        if(LINE.equals(a.page))ground.rules();
        if(HOME.equals(a.page)){if(a.motion())ground.settle();}
        else ground.setAlpha(is("folio")?.58f:.20f);
        a.content.addView(ground,0,new FrameLayout.LayoutParams(-1,-1));
    }
    private boolean valid(Entry e){
        Entry live=ReaderCatalog.find(a,e.id);
        return signed()&&live!=null&&live.text.equals(e.text);
    }
    void open(Entry e,long at){
        if(!valid(e)){a.reset(HOME);return;}
        opened=e.id;openedWindow=at;a.open(PAGE);
    }
    void pin(WidgetTap tap){
        Entry match=ReaderCatalog.find(a,tap.id);
        Entry target=match==null?today:match;
        long at=match==null?a.currentWindow():tap.window;
        if(target==null){a.reset(HOME);return;}
        if(tap.destination==StatifyWidgets.Kind.WRITE)a.startWriting(target.pause(a,at));
        else open(target,at);
    }
    boolean home(){
        if(today==null)return false;
        body=a.body;
        LinearLayout header=a.pinHeader(null,null);
        ProfileAvatar profile=new ProfileAvatar(a,true);a.click(profile,()->a.open(PROFILE));
        header.addView(profile,dp(48),dp(48));
        a.icon(header,"Saved",Glyph.SAVE,()->a.open(SAVED));
        a.icon(header,"Settings",Glyph.SETTINGS,()->a.open(OPTIONS));
        if(!full){
            a.artwork(1,165,false);
            a.click(a.label(entry.text,30,a.INK,18),()->open(today,a.shownWindow));
            actions(false);return true;
        }
        body.setPadding(dp(is("folio")?37:23),dp(8),dp(23),dp(20));
        add(centered(small(Math.floorMod(window,4)==1?"Morning":"Evening")),10);
        switch(style){
            case "folio":archive();break;
            case "interference":optics();break;
            case "lattice":bench();break;
            case "ink":correspondence();break;
            case "canopy":botany();break;
            default:gallery();
        }
        space(8);actions(false);space(6);rule(8);
        Entry extra=ReaderCatalog.get(a).entry(entry.category,window,true);
        if(extra!=null)add(control("One more thing   ↗",()->open(extra,a.shownWindow)),6);
        return true;
    }
    void writing(PauseBook.Item note){
        if(!full||!entry.id.equals(note.thoughtId))return;
        if(is("gallery")||is("lattice")){
            a.body.addView(scene(true),-1,dp(110));
            a.center(is("gallery")?pack.source:"NaCl    /    FIELD NOTES",14,tint,8);
        }
        if(is("folio"))a.label("Notes in the margin",16,tint,14);
        if(is("ink"))a.label("Your reply",16,tint,14);
        a.label(item.optString("close"),21,ink,14);
    }
    void writingProgress(int length){
        if(full&&LINE.equals(a.page)&&is("canopy")&&a.motion())ground.scroll(Math.min(1f,length*.015f));
    }
    void shelf(LinearLayout info,Entry e,int[] colors){
        ReaderPack p=e.pack;
        if(p.scene.equals("interference")){
            View band=new View(a);
            band.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xff6342ae,0xff2672cb,0xff11a291,0xffecc459,0xffde6262}));
            info.addView(band,-1,dp(4));return;
        }
        ReaderScene plate=new ReaderScene(a,p.scene,colors[2],colors[3],p.painting,true);
        plate.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        info.addView(plate,-1,dp(p.scene.equals("gallery")?132:76));
        if(p.scene.equals("folio"))info.addView(a.type("17 December 1903",14,colors[2],true));
        if(p.scene.equals("lattice"))info.addView(a.type("NaCl",17,colors[2],true));
    }
    void reading(){
        if(entry==null||!valid(entry)){a.label("This reading is no longer available.",18,a.INK,26);a.button("Today",true,16,()->a.reset(HOME));return;}
        body=a.body;
        if(full&&is("folio"))body.setPadding(dp(12),body.getPaddingTop(),0,body.getPaddingBottom());
        if(full&&!is("interference")&&!is("canopy"))body.addView(scene(true),-1,dp(180));
        if(full){
            if(is("canopy")&&a.motion()){
                ReaderPaper leaf=ground;
                a.scroll.setOnScrollChangeListener((v,x,y,ox,oy)->
                    leaf.scroll(Math.min(1f,(float)y/Math.max(1,body.getHeight()-v.getHeight()))));
            }
            if(is("interference"))a.label("OPTICS    /    LIGHT WAVES",14,tint,12);
            if(is("folio"))a.center("Kitty Hawk   ·   17 December 1903",14,tint,10);
            if(is("lattice"))a.label("NaCl    /    Sodium chloride",16,tint,12);
            if(is("ink"))a.label("A LETTER    /    AFTER EPICTETUS",14,tint,12);
        }
        a.label(entry.text,29,a.INK,24);
        JSONArray pair=item.optJSONArray("reading");
        for(int i=0;i<2;i++){
            TextView paragraph=a.label(pair.optString(i),18,a.INK,18);
            paragraph.setLineSpacing(0,1.28f);
            if(full&&(is("lattice")||is("folio")&&i==1)){
                paragraph.setPadding(dp(24),dp(12),dp(24),dp(12));
                ((LinearLayout.LayoutParams)paragraph.getLayoutParams()).topMargin=dp(12);
                paragraph.setBackgroundColor(alpha(light,30));
            }
        }
        if(full&&is("ink"))a.label("YOUR REPLY",14,tint,20);
        a.label(item.optString("close"),22,a.MUTED,22);
        Entry e=entry;
        TextView source=a.label(pack.source,15,a.MUTED,18);
        source.setMinHeight(dp(52));a.click(source,()->a.openSource(e.url));
        actions(true);
        a.button("Report this reading",false,12,()->report(e));
    }
    void report(Entry e){
        new android.app.AlertDialog.Builder(a).setTitle("Report this reading?")
            .setMessage("Send just the reading ID for review. Your private writing stays out of the report.")
            .setNegativeButton("Cancel",null).setPositiveButton("Report",(d,i)->{
                if(!valid(e))return;
                String user=a.live.client.uid();
                a.live.client.readerReport(e.id).addOnCompleteListener(result->{
                    if(a.isDestroyed()||!signed()||!user.equals(a.live.client.uid()))return;
                    if(!result.isSuccessful()){a.toast("Couldn’t send your report. Try again.");return;}
                    a.prefs.edit().remove(ReaderCatalog.KEY).remove(ReaderCatalog.UNTIL).apply();
                    a.toast("Reported for review");fetch(true);
                    if(PAGE.equals(a.page))a.back();else if(SAVED.equals(a.page))a.draw(0);
                });
            }).show();
    }
    private void actions(boolean detail){
        Entry e=entry;long at=window;
        LinearLayout tools=a.row(12);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        if(!detail){
            TextView read=a.pill("Read more",true,()->open(e,at));
            if(large)body.addView(read,body.indexOfChild(tools),new LinearLayout.LayoutParams(-1,-2));
            else a.flex(tools,read);
        }
        a.icon(tools,"Write",Glyph.WRITE,()->{if(valid(e))a.startWriting(e.pause(a,at));});
        a.saveControl(tools,e.pause(a,at));
        a.icon(tools,"Share",Glyph.SHARE,()->{if(valid(e))ThoughtShare.openEntry(a,e,wave);});
    }
    private void shifted(){a.prefs.edit().putFloat(ReaderCatalog.WAVE,wave).apply();}
    private boolean is(String preset){return preset.equals(style);}
    private int alpha(int argb,int a){return (argb&0xffffff)|(a<<24);}
    private GradientDrawable panel(int bg,int edge,float radius){
        GradientDrawable d=new GradientDrawable();d.setColor(bg);d.setCornerRadius(dp(radius));
        if(edge!=0)d.setStroke(Math.max(1,dp(.85f)),edge);return d;
    }
    private TextView centered(TextView v){v.setGravity(Gravity.CENTER);return v;}
    private TextView code(String s){
        TextView t=text(s,12,tint,false);t.setTypeface(Typeface.MONOSPACE);t.setLetterSpacing(.07f);return t;
    }
    private void rule(int top){
        View v=new View(a);v.setBackgroundColor(alpha(tint,107));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.topMargin=dp(top);body.addView(v,lp);
    }
    private LinearLayout line(){
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);return row;
    }
    private TextView text(CharSequence words,int size,int color,boolean strong){
        TextView t=new TextView(a);t.setTypeface(strong?pack.display:pack.body);
        t.setText(words);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setLetterSpacing(size>=24?-.035f:0);t.setLineSpacing(0,size>=24?1.04f:1.18f);
        t.setGravity(Gravity.CENTER_VERTICAL);t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);return t;
    }
    private void add(View v,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);body.addView(v,lp);
    }
    private void space(int min){
        body.addView(new View(a),new LinearLayout.LayoutParams(-1,dp(min),1));
    }
    private void tap(View v,Runnable action){
        v.setFocusable(true);v.setOnClickListener(ignored->action.run());
        android.util.TypedValue attr=new android.util.TypedValue();
        a.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,attr,true);
        v.setForeground(androidx.core.content.ContextCompat.getDrawable(a,attr.resourceId));
    }
    private void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private TextView small(String title){
        TextView v=text(title.toUpperCase(Locale.ROOT),12,tint,true);v.setLetterSpacing(.14f);return v;
    }
    private ReaderScene scene(boolean still){
        ReaderScene art=new ReaderScene(a,pack.scene,tint,light,pack.painting,still);
        art.setContentDescription(pack.alt);return art;
    }
    private TextView heading(int size){
        TextView title=text(item.optString("text"),size,ink,true);
        if(is("ink"))title.setLineSpacing(0,1.23f);
        if(is("folio")||is("interference"))title.setLetterSpacing(-.015f);
        if(is("gallery"))title.setLetterSpacing(-.052f);
        title.setMinHeight(dp(48));tap(title,()->open(entry,window));return title;
    }
    private void title(int size,boolean middle){
        TextView title=heading(size);if(middle)centered(title);add(title,10);
    }
    private void framed(ReaderScene art,int height){
        body.addView(art,-1,dp(large?120:height));
        tap(art,()->open(entry,window));art.setContentDescription(pack.alt+" Open reading.");
    }
    private TextView control(String label,Runnable action){
        TextView button=centered(text(label,15,tint,true));button.setMinHeight(dp(48));tap(button,action);return button;
    }
    private void archive(){
        rule(0);space(9);
        TextView heading=centered(small("History     ·     17 December 1903"));heading.setLetterSpacing(.1f);add(heading,0);
        ReaderScene art=scene(false);framed(art,250);
        add(centered(text("Kitty Hawk    ✦    J. T. Daniels",14,tint,true)),0);
        title(34,true);
        add(control("Inspect photograph   ⊕",art::explore),6);
    }
    private void optics(){
        space(12);
        View source=new View(a);
        source.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        body.addView(source,-1,dp(large?88:125));
        source.setOnTouchListener((v,e)->{
            if(e.getAction()==MotionEvent.ACTION_DOWN||e.getAction()==MotionEvent.ACTION_MOVE){
                v.getParent().requestDisallowInterceptTouchEvent(true);
                wave=Math.max(-1,Math.min(1,e.getX()/v.getWidth()*2-1));ground.position(wave);
            }else if(e.getAction()==MotionEvent.ACTION_UP)shifted();
            return true;
        });
        LinearLayout calm=new LinearLayout(a);calm.setOrientation(LinearLayout.VERTICAL);
        if(large)calm.setBackgroundColor(alpha(paper,235));
        calm.addView(centered(code("PHYSICS   /   INTERFERENCE")),-1,-2);
        TextView h=centered(heading(35));h.setPadding(0,dp(14),0,dp(12));calm.addView(h,-1,-2);add(calm,0);
        space(22);
        TextView move=control("Shift source   ⇄",()->{wave=wave>0?-.7f:.75f;ground.position(wave);ground.settle();shifted();});
        move.setBackground(panel(alpha(paper,235),alpha(tint,90),26));
        LinearLayout row=line();row.setGravity(Gravity.CENTER);row.addView(move,large?-1:dp(172),-2);add(row,4);
    }
    private void bench(){
        space(14);
        LinearLayout tile=new LinearLayout(a);tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(panel(alpha(paper,232),tint,3));tile.setPadding(dp(16),dp(14),dp(16),dp(18));
        tile.addView(code("CHEMISTRY   /   "+pack.compound.optString("formula")));
        TextView quote=heading(38);quote.setPadding(0,dp(8),0,0);tile.addView(quote,-1,-2);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.rightMargin=dp(large?0:29);body.addView(tile,lp);
        ReaderScene art=scene(false);tap(art,()->open(entry,window));
        LinearLayout rack=line(),tiles=new LinearLayout(a);tiles.setOrientation(large?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        TextView[] keys=new TextView[2];
        for(int i=0;i<2;i++){
            int n=i;JSONObject atom=pack.compound.optJSONArray("elements").optJSONObject(i);
            String sym=atom.optString("symbol");
            android.text.SpannableString label=new android.text.SpannableString(atom.optInt("number")+"\n"+sym+"\n"+atom.optString("name"));
            label.setSpan(new android.text.style.RelativeSizeSpan(2.3f),3,3+sym.length(),0);
            int signal=i==0?(dark?0xffaccaff:0xff244985):tint;
            TextView cell=text(label,13,signal,true);keys[i]=cell;cell.setLineSpacing(0,.98f);
            cell.setPadding(dp(10),dp(6),dp(10),dp(8));cell.setBackground(panel(paper,signal,3));
            cell.setContentDescription("Highlight "+atom.optString("name")+" ions");
            tap(cell,()->{
                art.select(n);
                cell.announceForAccessibility(art.selected()<0?"All ions":atom.optString("name")+" ions highlighted");
                for(int k=0;k<2;k++){
                    keys[k].setSelected(k==art.selected());
                    keys[k].setBackground(panel(k==art.selected()?ink:paper,tint,3));
                    keys[k].setTextColor(k==art.selected()?paper:(k==0?(dark?0xffaccaff:0xff244985):tint));
                }
            });
            if(i==1)tiles.addView(new View(a),dp(6),dp(6));
            if(large)flex(tiles,cell);else tiles.addView(cell,dp(89),-2);
        }
        if(large){add(tiles,10);framed(art,120);}
        else{
            rack.addView(tiles,-2,-2);
            rack.addView(art,new LinearLayout.LayoutParams(0,dp(237),1));add(rack,10);
        }
        LinearLayout legend=line();if(large)legend.setOrientation(LinearLayout.VERTICAL);
        TextView key=code(pack.compound.optString("name")+"  ·  NaCl");
        if(large)legend.addView(key);else flex(legend,key);
        TextView rotate=control("Rotate   ↻",art::explore);rotate.setMinWidth(dp(84));legend.addView(rotate);add(legend,0);
    }
    private void botany(){
        space(10);
        add(small("Biology    /    Field notes"),8);
        View leaf=new View(a);
        leaf.setContentDescription("Light up the veins");
        tap(leaf,()->ground.trace());
        body.addView(leaf,-1,dp(large?120:155));
        TextView h=heading(34);h.setPadding(dp(20),dp(18),dp(22),dp(20));
        GradientDrawable surface=panel(alpha(paper,234),alpha(tint,100),0);
        surface.setCornerRadii(new float[]{dp(32),dp(32),dp(4),dp(4),dp(32),dp(32),dp(4),dp(4)});
        h.setBackground(surface);add(h,14);
        add(control("Trace the veins   ↗",ground::trace),8);
    }
    private void correspondence(){
        space(12);LinearLayout letter=new LinearLayout(a);letter.setOrientation(LinearLayout.VERTICAL);
        letter.setBackground(panel(dark?0xff292e37:0xfffffef9,alpha(ink,22),3));
        letter.setPadding(dp(22),dp(25),dp(22),dp(51));letter.setElevation(dp(3));
        letter.addView(small("Philosophy    /    A letter"));
        TextView quote=heading(31);quote.setPadding(0,dp(26),0,dp(27));letter.addView(quote,-1,-2);
        letter.addView(text("After Epictetus",16,tint,false));add(letter,0);
        LinearLayout reply=new LinearLayout(a);reply.setOrientation(LinearLayout.VERTICAL);
        reply.setPadding(dp(20),dp(20),dp(20),dp(26));
        reply.setBackground(panel(dark?0xff1d2330:0xffeff3f9,alpha(tint,64),2));reply.setElevation(dp(5));
        reply.addView(small("Your reply"));
        TextView prompt=text(item.optString("close"),19,ink,false);prompt.setPadding(0,dp(9),0,dp(9));reply.addView(prompt);
        reply.setOnTouchListener(new View.OnTouchListener(){
            float start;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){start=e.getY();if(!large)v.getParent().requestDisallowInterceptTouchEvent(true);}
                if(e.getAction()==MotionEvent.ACTION_UP&&start-e.getY()>dp(28)){v.performClick();return true;}
                return false;
            }
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=-dp(27);lp.leftMargin=dp(21);
        body.addView(reply,lp);tap(reply,()->a.startWriting(entry.pause(a,window)));reply.setContentDescription("Write a reply");
        if(a.motion()){
            reply.setPivotY(0);reply.setRotationX(22);reply.animate().rotationX(0).setDuration(560).start();
        }
    }
    private void gallery(){
        space(8);ReaderScene image=scene(false);
        framed(image,Math.round(width()*.81f));
        if(!large){
            LinearLayout.LayoutParams border=(LinearLayout.LayoutParams)image.getLayoutParams();
            border.setMargins(-dp(24),0,-dp(24),0);image.setLayoutParams(border);
        }
        add(control("View brushwork   ⊕",image::explore),0);
        add(small("Art    /    The Met"),10);
        title(37,false);add(text(pack.source,15,tint,false),12);
    }
}
