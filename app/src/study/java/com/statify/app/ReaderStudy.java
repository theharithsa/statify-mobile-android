package com.statify.app;

import android.animation.ValueAnimator;
import android.content.*;
import com.statify.app.StudyCards.Kind;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.ViewCompat;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Local fixture viewer. No account, analytics, external sharing or persisted entries. */
public final class ReaderStudy extends androidx.activity.ComponentActivity {
    private final List<Pack> packs=new ArrayList<>();
    private final Set<String> saved=new LinkedHashSet<>();
    private final Deque<String> stack=new ArrayDeque<>();
    private static final int ENTER_MS=280;
    private static final String SUN="M17 12A5 5 0 1 1 7 12A5 5 0 1 1 17 12M12 1V3M12 21V23M1 12H3M21 12H23M4 4L5.5 5.5M18.5 18.5L20 20M4 20L5.5 18.5M18.5 5.5L20 4";
    private static final String MOON="M20 15A9 9 0 0 1 9 4A9 9 0 1 0 20 15Z";
    private static final String GRID="M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z";
    static final class Pack {
        final String name,scene,alt,source;
        final int[][] palette=new int[2][4];
        final JSONObject[] items=new JSONObject[3];
        Bitmap painting;
        final JSONObject compound;
        final Typeface display,body;
        Pack(Context a,JSONObject row)throws Exception{
            name=row.getString("name");scene=row.getString("scene");
            compound=row.optJSONObject("compound");
            String axes;
            switch(scene){
                case "folio":axes="'wdth' 112, 'wght' 570";break;
                case "lattice":axes="'wdth' 78, 'wght' 760";break;
                case "interference":axes="'wdth' 119, 'wght' 420";break;
                case "ink":axes="'wdth' 100, 'wght' 460";break;
                case "canopy":axes="'wdth' 103, 'wght' 530";break;
                default:axes="'wdth' 97, 'wght' 770";
            }
            display=new Typeface.Builder(a.getAssets(),"flex.ttf").setFontVariationSettings(axes).build();
            body=new Typeface.Builder(a.getAssets(),"flex.ttf").setFontVariationSettings("'wght' 425").build();
            source=row.getString("source");alt=row.getString("alt");
            for(int j=0;j<2;j++)for(int i=0;i<4;i++)
                palette[j][i]=Color.parseColor("#"+row.getJSONArray(j==0?"light":"dark").getString(i));
            for(int i=0;i<3;i++)items[i]=row.getJSONArray("items").getJSONObject(i);
            if(row.has("art")||row.has("plate"))try(InputStream in=a.getAssets().open(row.has("plate")?"flight.jpg":"field.jpg")){
                painting=BitmapFactory.decodeStream(in);
                if(painting==null)throw new IOException();
            }
        }
    }
    static List<Pack> load(Context ctx)throws Exception{
        List<Pack> packs=new ArrayList<>();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(ctx.getAssets().open("study.json"),StandardCharsets.UTF_8))){
            StringBuilder raw=new StringBuilder();
            for(String line;(line=r.readLine())!=null;)raw.append(line);
            JSONObject root=new JSONObject(raw.toString());
            if(root.getInt("version")!=1||!"draft".equals(root.getString("status")))throw new IOException();
            JSONArray rows=root.getJSONArray("packs");
            for(int i=0;i<rows.length();i++)packs.add(new Pack(ctx,rows.getJSONObject(i)));
            if(packs.isEmpty())throw new IOException();
            }
        return packs;
    }
    private StudyPaper ground;
    private String style;
    private boolean large;
    private float wave;
    private boolean confirmSave;
    private FrameLayout stage;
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
        View v=new View(this);v.setBackgroundColor(alpha(tint,107));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.topMargin=dp(top);body.addView(v,lp);
    }
    private LinearLayout body;
    private int index,slot,paper,ink,tint,light,format;
    private boolean dark;
    private Pack pack;
    private JSONObject item;
    private String page="home";
    private int dp(float v){return Math.round(getResources().getDisplayMetrics().density*v);}
    private float width(){return getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density;}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){back();}
        });
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        stage=new FrameLayout(this);setContentView(stage);
        ViewCompat.setOnApplyWindowInsetsListener(stage,(v,w)->{
            androidx.core.graphics.Insets s=w.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            v.setPadding(s.left,s.top,s.right,s.bottom);return w;
        });
        try{packs.addAll(load(this));}catch(Exception unavailable){
            TextView empty=new TextView(this);empty.setText("This study is unavailable.");empty.setGravity(Gravity.CENTER);
            stage.addView(empty);return;
        }
        dark=(getResources().getConfiguration().uiMode&48)==32;
        if(state!=null){
            index=state.getInt("index");slot=state.getInt("slot");dark=state.getBoolean("dark");
            page=state.getString("page");saved.addAll(state.getStringArrayList("saved"));
            stack.addAll(state.getStringArrayList("stack"));format=state.getInt("format");wave=state.getFloat("wave");
        }else if(route(getIntent()))return;
        draw();
    }
    @Override public void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putInt("index",index);b.putInt("slot",slot);b.putBoolean("dark",dark);
        b.putString("page",page);b.putStringArrayList("saved",new ArrayList<>(saved));
        b.putStringArrayList("stack",new ArrayList<>(stack));b.putInt("format",format);b.putFloat("wave",wave);
    }
    private void open(String next){stack.push(page+","+index+","+slot);page=next;draw();}
    private void back(){
        if(stack.isEmpty()){finish();return;}
        String[] last=stack.pop().split(",");
        page=last[0];index=Integer.parseInt(last[1]);slot=Integer.parseInt(last[2]);draw();
    }
    private void read(int i,int n){
        stack.push(page+","+index+","+slot);index=i;slot=n;page="read";draw();
    }
    private void choose(int i){index=i;slot=0;stack.clear();page="home";draw();}
    private LinearLayout line(){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);return row;
    }
    private TextView text(CharSequence words,int size,int color,boolean strong){
        TextView t=new TextView(this);t.setTypeface(strong?pack.display:pack.body);
        t.setText(words);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setLetterSpacing(size>=24?-.035f:0);t.setLineSpacing(0,size>=24?1.04f:1.18f);
        t.setGravity(Gravity.CENTER_VERTICAL);t.setHyphenationFrequency(0);return t;
    }
    private void add(View v,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);body.addView(v,lp);
    }
    private void space(int min){
        body.addView(new View(this),new LinearLayout.LayoutParams(-1,dp(min),1));
    }
    private void tap(View v,Runnable action){
        v.setFocusable(true);v.setOnClickListener(ignored->action.run());
        android.util.TypedValue attr=new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,attr,true);
        v.setForeground(getDrawable(attr.resourceId));
    }
    private Glyph icon(LinearLayout parent,String symbol,String label,Runnable action){
        Glyph g=new Glyph(this,symbol,ink,21);g.setContentDescription(label);tap(g,action);
        parent.addView(g,dp(48),dp(48));return g;
    }
    private void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private TextView pill(String words,boolean selected,Runnable action){
        TextView v=text(words,15,selected?paper:ink,true);v.setMinHeight(dp(50));v.setGravity(Gravity.CENTER);
        v.setPadding(dp(15),dp(8),dp(15),dp(8));
        GradientDrawable d=new GradientDrawable();d.setCornerRadius(dp(is("lattice")?3:is("folio")||is("ink")?1:is("gallery")?7:28));
        if(is("canopy"))d.setCornerRadii(new float[]{dp(24),dp(24),dp(4),dp(4),dp(24),dp(24),dp(4),dp(4)});
        if(!selected)d.setStroke(dp(1),alpha(ink,52));
        d.setColor(selected?ink:(alpha(paper,222)));v.setBackground(d);tap(v,action);return v;
    }
    private TextView small(String title){
        TextView v=text(title.toUpperCase(Locale.ROOT),12,tint,true);v.setLetterSpacing(.14f);return v;
    }
    private void draw(){
        pack=packs.get(index);item=pack.items[slot];
        style=pack.scene;
        large=getResources().getConfiguration().fontScale>1.25||width()<350;
        int[] c=pack.palette[dark?1:0];paper=c[0];ink=c[1];tint=c[2];light=c[3];
        if(page.equals("write"))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        stage.removeAllViews();stage.setBackgroundColor(paper);
        ground=new StudyPaper(this,style,c,dark,false);
        stage.addView(ground,-1,-1);ground.position(wave);
        if(page.equals("home")){
            ground.settle();
            StudyWidget.select(this,item.optString("id"),dark,wave);
        }
        if(page.equals("write"))ground.rules();
        WindowCompat.getInsetsController(getWindow(),stage).setAppearanceLightStatusBars(!dark);
        WindowCompat.getInsetsController(getWindow(),stage).setAppearanceLightNavigationBars(!dark);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        stage.addView(scroll,-1,-1);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(is("folio")?36:24),dp(8),dp(24),dp(14));scroll.addView(body,-1,-2);
        if(is("canopy")&&page.equals("read"))scroll.setOnScrollChangeListener((v,x,y,ox,oy)->ground.scroll((float)y/Math.max(1,body.getHeight()-scroll.getHeight())));
        if(!page.equals("home"))body.setBackgroundColor(alpha(paper,is("folio")?40:is("ink")?94:170));
        LinearLayout bar=line();add(bar,0);
        boolean compact=getResources().getConfiguration().fontScale>1.25||width()<350;
        if(page.equals("home")){
            Mark mark=new Mark(this,ink);bar.addView(mark,dp(29),dp(31));
            if(compact||width()<395){
                mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
                mark.setContentDescription("Statify");
                flex(bar,new View(this));
            }else{
                TextView brand=text(is("folio")?"STATIFY":"Statify",is("folio")?16:21,ink,true);if(is("folio"))brand.setLetterSpacing(.14f);brand.setPadding(dp(8),0,0,0);flex(bar,brand);
            }
            icon(bar,GRID,"Choose subject",()->open("choose"));
            icon(bar,Glyph.SAVE,"Saved",()->open("saved"));
            icon(bar,Glyph.SETTINGS,"Preferences",()->open("settings"));
        }else{
            icon(bar,Glyph.BACK,"Back",this::back);
            String title=page.equals("read")?pack.name:page.equals("choose")?"Subjects":
                    page.equals("saved")?"Saved":page.equals("write")?"Write":
                    page.equals("settings")?"Preferences":page.equals("days")?"Your days":
                    page.equals("guide")?"How to use Statify":page.equals("reminder")?"Reminders":"Share & widgets";
            if(compact){
                flex(bar,new View(this));add(text(title,20,ink,true),8);
            }else flex(bar,text(title,18,ink,true));
        }
        if(!page.equals("write"))icon(bar,dark?SUN:MOON,dark?"Light appearance":"Dark appearance",()->{dark=!dark;draw();});
        switch(page){
            case "choose":picker();break;
            case "saved":shelf();break;
            case "cards":cards();break;
            case "settings":settings();break;
            case "guide":guide();break;
            case "reminder":reminder();break;
            case "days":days();break;
            case "write":writing();break;
            default:reading(page.equals("read"));
        }
        if(ValueAnimator.areAnimatorsEnabled()){
            body.setAlpha(.65f);body.setTranslationY(dp(7));
            body.animate().alpha(1).translationY(0).setDuration(ENTER_MS)
                .setInterpolator(new PathInterpolator(.22f,.8f,.28f,1)).start();
        }
    }
    private StudyScene scene(boolean still){
        StudyScene art=new StudyScene(this,pack.scene,tint,light,pack.painting,still);
        art.setContentDescription(pack.alt);return art;
    }
    private void picker(){
        add(text("What moves you?",32,ink,true),30);
        add(text("Choose a subject to spend a moment with.",17,tint,false),12);
        TopicCloud cloud=new TopicCloud(this);add(cloud,30);
        for(int i=0;i<packs.size();i++){
            int n=i;TextView chip=pill(packs.get(i).name,i==index,()->choose(n));chip.setSelected(i==index);
            cloud.addView(chip,new ViewGroup.LayoutParams(-2,-2));
        }
        space(40);add(text("Design study  ·  Draft readings stay on this device.",14,tint,false),16);
    }
    private String when(){return new String[]{"Morning","Evening","One more"}[slot];}
    private void time(){
        LinearLayout tabs=line();tabs.setGravity(Gravity.CENTER);add(tabs,6);
        if(large)tabs.setOrientation(LinearLayout.VERTICAL);
        for(int i=0;i<2;i++){
            int n=i;String label=i==0?"Morning":"Evening";
            TextView tab=pill(label,n==slot,()->{slot=n;draw();});
            if(is("folio")||is("ink")||is("interference")||is("gallery")){
                tab.setTextColor(n==slot?ink:tint);
                tab.setBackground(null);
                if(n==slot)tab.setPaintFlags(tab.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);
                if(is("interference"))tab.setTypeface(Typeface.MONOSPACE);
                if(is("folio"))tab.setLetterSpacing(.07f);
            }
            tab.setSelected(slot==n);
            if(i==1&&!large){
                if(is("folio"))tabs.addView(centered(text("✦",17,tint,true)),dp(30),dp(40));
                else tabs.addView(new View(this),dp(8),1);
            }
            if(large)tabs.addView(tab,-1,-2);
            else if(is("lattice")||is("gallery"))flex(tabs,tab);else tabs.addView(tab);
        }
    }
    private void reading(boolean detail){
        if(detail){detail();return;}
        if(is("folio"))rule(3);
        time();
        switch(style){
            case "folio":archive();break;
            case "interference":optics();break;
            case "lattice":bench();break;
            case "ink":correspondence();break;
            case "canopy":botany();break;
            default:gallery();
        }
        space(10);actions(false);
        space(10);
        if(!is("interference"))rule(10);
        TextView more=text("One more thing    ↗",16,ink,true);more.setMinHeight(dp(52));add(more,0);
        if(is("folio")||is("interference"))centered(more);
        tap(more,()->read(index,2));
    }
    private TextView heading(int size){
        TextView title=text(item.optString("text"),size,ink,true);
        if(is("ink"))title.setLineSpacing(0,1.23f);
        if(is("folio")||is("interference"))title.setLetterSpacing(-.015f);
        if(is("gallery"))title.setLetterSpacing(-.052f);
        title.setMinHeight(dp(48));tap(title,()->open("read"));return title;
    }
    private void title(int size,boolean middle){
        TextView title=heading(size);if(middle)centered(title);add(title,10);
    }
    private void framed(StudyScene art,int height){
        body.addView(art,-1,dp(large?120:height));
        tap(art,()->open("read"));art.setContentDescription(pack.alt+" Open reading.");
    }
    private TextView control(String label,Runnable action){
        TextView button=centered(text(label,15,tint,true));button.setMinHeight(dp(48));tap(button,action);return button;
    }
    private void archive(){
        rule(0);space(9);
        TextView heading=centered(small("History     ·     17 December 1903"));heading.setLetterSpacing(.1f);add(heading,0);
        StudyScene art=scene(false);framed(art,250);
        add(centered(text("Kitty Hawk    ✦    J. T. Daniels",14,tint,true)),0);
        title(34,true);
        add(control("Inspect photograph   ⊕",art::explore),6);
    }
    private void optics(){
        space(12);
        View source=new View(this);
        source.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        body.addView(source,-1,dp(large?88:125));
        source.setOnTouchListener((v,e)->{
            if(e.getAction()==MotionEvent.ACTION_DOWN||e.getAction()==MotionEvent.ACTION_MOVE){
                v.getParent().requestDisallowInterceptTouchEvent(true);
                wave=Math.max(-1,Math.min(1,e.getX()/v.getWidth()*2-1));ground.position(wave);
            }else if(e.getAction()==MotionEvent.ACTION_UP)StudyWidget.select(this,item.optString("id"),dark,wave);
            return true;
        });
        LinearLayout calm=new LinearLayout(this);calm.setOrientation(LinearLayout.VERTICAL);
        if(large)calm.setBackgroundColor(alpha(paper,235));
        calm.addView(centered(code("PHYSICS   /   INTERFERENCE")),-1,-2);
        TextView h=centered(heading(35));h.setPadding(0,dp(14),0,dp(12));calm.addView(h,-1,-2);add(calm,0);
        space(22);
        TextView move=control("Shift source   ⇄",()->{wave=wave>0?-.7f:.75f;ground.position(wave);ground.settle();StudyWidget.select(this,item.optString("id"),dark,wave);});
        move.setBackground(panel(alpha(paper,235),alpha(tint,90),26));
        LinearLayout row=line();row.setGravity(Gravity.CENTER);row.addView(move,large?-1:dp(172),-2);add(row,4);
    }
    private void bench(){
        space(14);
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(panel(alpha(paper,232),tint,3));tile.setPadding(dp(16),dp(14),dp(16),dp(18));
        tile.addView(code("CHEMISTRY   /   "+pack.compound.optString("formula")));
        TextView quote=heading(38);quote.setPadding(0,dp(8),0,0);tile.addView(quote,-1,-2);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.rightMargin=dp(large?0:29);body.addView(tile,lp);
        StudyScene art=scene(false);tap(art,()->open("read"));
        LinearLayout rack=line(),tiles=new LinearLayout(this);tiles.setOrientation(large?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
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
            if(i==1)tiles.addView(new View(this),dp(6),dp(6));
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
        View leaf=new View(this);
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
        space(12);LinearLayout letter=new LinearLayout(this);letter.setOrientation(LinearLayout.VERTICAL);
        letter.setBackground(panel(dark?0xff292e37:0xfffffef9,alpha(ink,22),3));
        letter.setPadding(dp(22),dp(25),dp(22),dp(51));letter.setElevation(dp(3));
        letter.addView(small("Philosophy    /    A letter"));
        TextView quote=heading(31);quote.setPadding(0,dp(26),0,dp(27));letter.addView(quote,-1,-2);
        letter.addView(text("After Epictetus",16,tint,false));add(letter,0);
        LinearLayout reply=new LinearLayout(this);reply.setOrientation(LinearLayout.VERTICAL);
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
        body.addView(reply,lp);tap(reply,()->open("write"));reply.setContentDescription("Write a reply");
        if(ValueAnimator.areAnimatorsEnabled()){
            reply.setPivotY(0);reply.setRotationX(22);reply.animate().rotationX(0).setDuration(560).start();
        }
    }
    private void gallery(){
        space(8);StudyScene image=scene(false);
        framed(image,Math.round(width()*.81f));
        if(!large){
            LinearLayout.LayoutParams border=(LinearLayout.LayoutParams)image.getLayoutParams();
            border.setMargins(-dp(24),0,-dp(24),0);image.setLayoutParams(border);
        }
        add(control("View brushwork   ⊕",image::explore),0);
        add(small("Art    /    The Met"),10);
        title(37,false);add(text(pack.source,15,tint,false),12);
    }
    private void actions(boolean detail){
        LinearLayout tools=line();String key=item.optString("id");boolean marked=saved.contains(key);
        boolean letter=is("ink"),arc=is("interference");
        TextView go=pill(detail?"Back":"Read more   →",!letter,detail?this::back:()->open("read"));
        if(letter)go.setBackground(null);
        if(large){add(go,8);tools.setGravity(Gravity.CENTER);add(tools,6);}
        else {add(tools,6);flex(tools,go);}
        if(letter){
            TextView reply=pill("Reply",true,()->open("write"));reply.setContentDescription("Write");tools.addView(reply);
        }else icon(tools,Glyph.WRITE,"Write",()->open("write"));
        Glyph bookmark=icon(tools,Glyph.SAVE,marked?"Remove from Saved":"Save",()->{
            if(!saved.remove(key)){saved.add(key);confirmSave=true;}
            int pos=((View)body.getParent()).getScrollY();
            draw();View sc=(View)body.getParent();sc.post(()->sc.scrollTo(0,pos));
        });
        bookmark.setSelected(marked);
        if(marked)bookmark.p.setStyle(Paint.Style.FILL);
        if(confirmSave){
            confirmSave=false;
            bookmark.announceForAccessibility("Saved");
            if(ValueAnimator.areAnimatorsEnabled()){
                Mark wing=new Mark(this,ink);
                bookmark.post(()->{
                    if(!bookmark.isAttachedToWindow())return;
                    int[] at=new int[2];bookmark.getLocationInWindow(at);
                    wing.layout(at[0]+dp(9),at[1]-dp(24),at[0]+dp(39),at[1]+dp(6));
                    stage.getOverlay().add(wing);wing.setTranslationY(-dp(16));
                    wing.animate().translationY(dp(15)).alpha(0).setDuration(640)
                            .withEndAction(()->stage.getOverlay().remove(wing)).start();
                });
            }
        }
        icon(tools,Glyph.SHARE,"Preview share and widgets",()->{format=0;open("cards");});
        if(arc&&!large){
            for(int i=1;i<=3;i++){
                View node=tools.getChildAt(i);
                node.setTranslationY(dp(i==2?-8:0));node.setBackground(panel(paper,alpha(tint,136),24));
            }
        }
    }
    private void detail(){
        if(is("folio")){rule(6);add(centered(small("17 December 1903")),20);}
        if(is("lattice"))add(code("11  Na⁺    /    17  Cl⁻    /    NaCl"),18);
        if(!is("ink")&&!is("interference")&&!is("canopy")){
            StudyScene hero=scene(false);body.addView(hero,-1,dp(large?120:is("gallery")?255:183));
            if(pack.painting!=null){tap(hero,hero::explore);add(centered(text(pack.source,14,tint,false)),4);}
        }
        if(is("interference"))add(code("OPTICS   /   LIGHT WAVES"),16);
        if(is("ink"))add(small("A letter    /    "+when()),16);
        TextView head=text(item.optString("text"),30,ink,true);
        if(is("folio"))centered(head);
        add(head,18);
        for(int i=0;i<2;i++){
            TextView t=text(item.optJSONArray("reading").optString(i),18,ink,false);t.setLineSpacing(0,1.35f);
            if((is("folio")&&i==1)||is("lattice")){t.setPadding(dp(13),dp(10),dp(8),dp(10));t.setBackgroundColor(alpha(light,33));}
            add(t,18);
        }
        if(is("ink"))add(small("A reply"),24);
        add(text(item.optString("close"),23,tint,true),22);
        if(pack.painting==null)add(text(pack.source,14,tint,false),19);
        if(is("lattice"))add(text("Salt model · PubChem",14,tint,false),6);
        rule(19);actions(true);
    }
    private void shelf(){
        add(small(is("folio")?"Archive index":is("lattice")?"Collection":is("ink")?"Correspondence":
                is("canopy")?"Herbarium":is("gallery")?"Gallery":"Spectrum"),18);
        if(saved.isEmpty())add(text("Your saved readings will appear here during this preview.",19,ink,false),40);
        LinearLayout pair=null;int count=0;
        for(String id:saved)for(int n=0;n<packs.size();n++)for(int j=0;j<3;j++){
            Pack pk=packs.get(n);JSONObject row=pk.items[j];if(!id.equals(row.optString("id")))continue;
            int i=n,s=j;int[] c=pk.palette[dark?1:0];count++;
            LinearLayout book=line();
            book.setBackground(panel(c[0],alpha(c[2],120),is("canopy")?21:2));
            book.setPadding(dp(8),dp(12),dp(10),dp(12));
            if(large||is("gallery")||is("lattice"))book.setOrientation(LinearLayout.VERTICAL);
            StudyScene spot=new StudyScene(this,pk.scene,c[2],c[3],pk.painting,true);
            if(is("interference")){
                View color=new View(this);
                color.setBackgroundColor(Color.HSVToColor(new float[]{(count*37+165)%360,.74f,.83f}));
                book.addView(color,dp(6),dp(64));book.addView(new View(this),dp(10),1);
            }else book.addView(spot,large||is("gallery")?-1:dp(94),dp(is("gallery")?160:69));
            LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(pk.name+"   ·   "+(j==0?"Morning":j==1?"Evening":"One more"),13,c[2],false));
            if(pk.scene.equals("folio"))copy.addView(text("17 December 1903",13,c[2],true));
            if(pk.scene.equals("lattice"))copy.addView(text("NaCl",17,c[2],true));
            copy.addView(text(row.optString("text"),18,c[1],true));
            if(pk.scene.equals("ink"))copy.addView(text(row.optString("close"),15,c[2],false));
            copy.addView(text(pk.source,12,c[2],false));
            book.addView(copy,-1,-2);book.setContentDescription(row.optString("text"));tap(book,()->read(i,s));
            if(is("lattice")&&!large){
                if(count%2==1){pair=line();pair.setBaselineAligned(false);add(pair,14);}
                if(count%2==0)pair.addView(new View(this),dp(6),1);
                flex(pair,book);
            }else add(book,14);
        }
        if(pair!=null&&count%2==1)flex(pair,new View(this));
    }
    private void writing(){
        if(is("ink"))add(text(item.optString("text"),23,ink,true),20);
        if(is("gallery")){
            StudyScene painting=scene(true);
            body.addView(painting,-1,dp(112));add(centered(text(pack.source,14,tint,false)),6);
        }
        if(is("folio")){rule(5);add(centered(small("Notes in the margin")),22);}
        if(is("lattice"))add(code("NaCl    /    FIELD NOTES"),14);
        add(text(item.optString("close"),28,ink,true),22);
        add(text("Preview only. Your words disappear when you leave this screen.",15,tint,false),14);
        EditText note=new EditText(this);
        note.setHint("A few words for yourself…");note.setHintTextColor(tint);note.setTextColor(ink);
        note.setTextSize(19);note.setTypeface(pack.body);note.setBackground(panel(alpha(paper,205),alpha(tint,100),is("canopy")?16:2));
        note.setPadding(dp(12),dp(12),dp(12),dp(12));note.setSaveEnabled(false);note.setMinLines(5);
        note.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        note.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        note.setGravity(Gravity.TOP);add(note,28);
        StudyScene crystal=is("lattice")?scene(true):null;
        if(crystal!=null)body.addView(crystal,-1,dp(88));
        note.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable s){
                if(is("interference")&&s.length()==1)ground.settle();
                if(is("canopy"))ground.scroll(Math.min(1,s.length()*.015f));
                if(crystal!=null){
                    float f=Math.min(1,.54f+.11f*note.getLineCount());crystal.setScaleX(f);crystal.setScaleY(f);
                }
            }
        });
        add(pill("Clear and go back",true,this::back),16);
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        if(packs.isEmpty())return;
        if(page.equals("write")){
            Toast.makeText(this,"Close your private note first.",Toast.LENGTH_SHORT).show();
            return;
        }
        route(intent);
    }
    private boolean route(Intent intent){
        android.net.Uri u=intent.getData();
        if(!Intent.ACTION_VIEW.equals(intent.getAction())||u==null||!"statify-study".equals(u.getScheme())
                ||!"card".equals(u.getAuthority())||u.getPathSegments().size()!=2)return false;
        for(Kind action:StudyWidget.TYPES){
            if(action==Kind.ALL||!action.name().equals(u.getPathSegments().get(0)))continue;
            int[] home=StudyWidget.current(this,packs);
            stack.clear();index=home[0];slot=home[1];page="home";
            android.content.SharedPreferences settings=getSharedPreferences("layout",0);
            dark=settings.getBoolean("night",dark);wave=settings.getFloat("shift",wave);
            int[] target=StudyWidget.resolve(packs,u.getLastPathSegment());
            go(action,target==null?index:target[0],target==null?slot:target[1]);
            return true;
        }
        return false;
    }
    private void go(Kind action,int i,int j){
        if(action==Kind.THOUGHT){read(i,j);return;}
        if(action==Kind.DAYS){open("days");return;}
        stack.push(page+","+index+","+slot);index=i;slot=j;page="write";draw();
    }
    private void settings(){
        add(small("Reading"),24);
        add(pill("Choose subject",false,()->open("choose")),10);
        add(pill("Your days",false,()->open("days")),9);
        add(pill("How to use Statify",false,()->open("guide")),9);
        add(small("Outside the app"),26);
        add(pill("Widgets",false,()->{format=3;open("cards");}),10);
        add(pill("Share images",false,()->{format=0;open("cards");}),9);
        add(pill("Reminders",false,()->open("reminder")),9);
    }
    private void days(){
        space(10);Mark mark=new Mark(this,ink);add(mark,22);mark.getLayoutParams().height=dp(86);
        add(centered(text("12 days",44,ink,true)),24);
        add(centered(text("This is a sample. Looking at a widget never adds a day.",18,ink,false)),12);
        space(10);add(pill("View widgets",true,()->{format=3;open("cards");}),22);
    }
    private void guide(){
        add(text("One moment at a time",30,ink,true),28);
        add(text("Choose morning or evening. Tap the line to read more and see its source.",18,ink,false),14);
        add(pill("Read this one",true,()->open("read")),14);
        add(text("Tap the bookmark to keep a reading in Saved. The pencil opens a private space to write. This preview clears your writing when you leave.",18,ink,false),24);
        add(text("A widget takes you back to the line it shows, even after the edition changes. Share cards leave your writing out.",18,ink,false),20);
        add(pill("Try a widget",false,()->{format=3;open("cards");}),18);
    }
    static String reminderText(boolean evening){
        return evening?"Your evening reading is ready.":"Your morning reading is ready.";
    }
    private void reminder(){
        add(text("On your lock screen",27,ink,true),26);
        for(int i=0;i<2;i++){
            LinearLayout note=line();note.setPadding(dp(16),dp(14),dp(14),dp(14));
            note.setBackground(panel(paper,alpha(tint,74),20));
            note.addView(new Mark(this,ink),dp(27),dp(27));note.addView(new View(this),dp(15),1);
            LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(i==0?"Statify    ·    6 am":"Statify    ·    6 pm",14,tint,true));
            copy.addView(text(reminderText(i==1),17,ink,false));flex(note,copy);add(note,16);
        }
        add(text("Preview only. The subject and your writing stay out of reminders.",15,ink,false),20);
    }
    private void cards(){
        String[] sizes={"Story","Portrait","Square","Widgets"};
        TopicCloud formats=new TopicCloud(this);add(formats,16);
        for(int i=0;i<sizes.length;i++){
            int n=i;formats.addView(pill(sizes[i],format==i,()->{format=n;draw();}),new ViewGroup.LayoutParams(-2,-2));
        }
        if(format==3){
            add(text("Tap a preview to try it. The day count is an example. Pinned widgets follow your selection.",15,ink,false),14);
            String[] labels={"Thought","Days","Write","All together"};
            for(int i=0;i<4;i++)widget(i,labels[i]);
            return;
        }
        Kind kind=Kind.values()[format];
        ImageView image=new ImageView(this);
        Bitmap b=new StudyCards(this,pack,slot,dark,wave).render(kind);
        image.setImageBitmap(b);image.setAdjustViewBounds(true);
        image.setContentDescription(item.optString("text"));
        add(image,18);
        add(centered(text(b.getWidth()+" × "+b.getHeight()+" px",14,ink,true)),16);
        add(centered(text(pack.source,14,tint,false)),6);
        add(centered(text("Private preview only. Nothing will be shared.",14,tint,false)),10);
    }
    private void widget(int n,String label){
        Kind kind=StudyWidget.TYPES[n];
        add(small(label),22);
        FrameLayout mat=new FrameLayout(this);mat.setBackground(panel(alpha(tint,42),0,24));add(mat,8);
        View preview=getLayoutInflater().inflate(kind==Kind.ALL?R.layout.widget_all:R.layout.widget_single,mat,false);
        ImageView picture=kind==Kind.ALL?preview.findViewById(R.id.widget_art):(ImageView)preview;
        picture.setImageBitmap(new StudyCards(this,pack,slot,dark,wave).render(kind));
        int w=dp(Math.min(width()-(is("folio")?80:68),kind.w));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,w*kind.h/kind.w,Gravity.CENTER);
        lp.setMargins(0,dp(10),0,dp(10));mat.addView(preview,lp);
        if(kind==Kind.ALL){
            target(preview.findViewById(R.id.widget_thought),Kind.THOUGHT);
            target(preview.findViewById(R.id.widget_days),Kind.DAYS);
            target(preview.findViewById(R.id.widget_write),Kind.WRITE);
        }else target(preview,kind);
        android.appwidget.AppWidgetManager mgr=android.appwidget.AppWidgetManager.getInstance(this);
        if(mgr.isRequestPinAppWidgetSupported())add(pill("Pin "+label,false,()->{
            StudyWidget.select(this,item.optString("id"),dark,wave);
            Bundle extras=new Bundle();
            extras.putParcelable(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                    StudyWidget.views(this,pack,slot,dark,wave,kind,kind.w,kind.h));
            boolean sent=mgr.requestPinAppWidget(new ComponentName(this,StudyWidget.PROVIDERS[n]),extras,null);
            if(!sent)Toast.makeText(this,"Use your home screen’s widget picker.",Toast.LENGTH_SHORT).show();
        }),6);
        if(pack.painting!=null)add(text(pack.source,13,tint,false),8);
    }
    private void target(View v,Kind action){
        v.setContentDescription(StudyWidget.description(pack,slot,action));
        tap(v,()->go(action,index,slot));
    }
}
