package com.statify.app;

import android.animation.ValueAnimator;
import android.app.Activity;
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
    private static final class Pack {
        final String name,scene,alt,source;
        final int[][] palette=new int[2][4];
        final JSONObject[] items=new JSONObject[3];
        Bitmap painting;
        Pack(ReaderStudy a,JSONObject row)throws Exception{
            name=row.getString("name");scene=row.getString("scene");
            source=row.getString("source");alt=row.getString("alt");
            for(int j=0;j<2;j++)for(int i=0;i<4;i++)
                palette[j][i]=Color.parseColor("#"+row.getJSONArray(j==0?"light":"dark").getString(i));
            for(int i=0;i<3;i++)items[i]=row.getJSONArray("items").getJSONObject(i);
            if(row.has("art"))try(InputStream in=a.getAssets().open("field.jpg")){
                painting=BitmapFactory.decodeStream(in);
                if(painting==null)throw new IOException();
            }
        }
    }
    private FrameLayout stage;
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
        try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("study.json"),StandardCharsets.UTF_8))){
            StringBuilder raw=new StringBuilder();
            for(String line;(line=r.readLine())!=null;)raw.append(line);
            JSONObject root=new JSONObject(raw.toString());
            if(root.getInt("version")!=1||!"draft".equals(root.getString("status")))throw new IOException();
            JSONArray rows=root.getJSONArray("packs");
            for(int i=0;i<rows.length();i++)packs.add(new Pack(this,rows.getJSONObject(i)));
            if(packs.isEmpty())throw new IOException();
        }catch(Exception unavailable){
            TextView empty=new TextView(this);empty.setText("This study is unavailable.");empty.setGravity(Gravity.CENTER);
            stage.addView(empty);return;
        }
        dark=(getResources().getConfiguration().uiMode&48)==32;
        if(state!=null){
            index=state.getInt("index");slot=state.getInt("slot");dark=state.getBoolean("dark");
            page=state.getString("page");saved.addAll(state.getStringArrayList("saved"));
            stack.addAll(state.getStringArrayList("stack"));format=state.getInt("format");
        }
        draw();
    }
    @Override public void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putInt("index",index);b.putInt("slot",slot);b.putBoolean("dark",dark);
        b.putString("page",page);b.putStringArrayList("saved",new ArrayList<>(saved));
        b.putStringArrayList("stack",new ArrayList<>(stack));b.putInt("format",format);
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
    private TextView text(String words,int size,int color,boolean strong){
        TextView t=new TextView(this);t.setTypeface(getResources().getFont(strong?R.font.display:R.font.body));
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
        GradientDrawable d=new GradientDrawable();d.setCornerRadius(dp(28));
        d.setColor(selected?ink:(0x14000000|(ink&0xffffff)));v.setBackground(d);tap(v,action);return v;
    }
    private TextView small(String title){
        TextView v=text(title.toUpperCase(Locale.ROOT),12,tint,true);v.setLetterSpacing(.14f);return v;
    }
    private void draw(){
        pack=packs.get(index);item=pack.items[slot];
        int[] c=pack.palette[dark?1:0];paper=c[0];ink=c[1];tint=c[2];light=c[3];
        if(page.equals("write"))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        stage.removeAllViews();stage.setBackgroundColor(paper);
        WindowCompat.getInsetsController(getWindow(),stage).setAppearanceLightStatusBars(!dark);
        WindowCompat.getInsetsController(getWindow(),stage).setAppearanceLightNavigationBars(!dark);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        stage.addView(scroll,-1,-1);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(24),dp(12),dp(24),dp(24));scroll.addView(body,-1,-2);
        LinearLayout bar=line();add(bar,0);
        boolean compact=getResources().getConfiguration().fontScale>1.25||width()<350;
        if(page.equals("home")){
            Mark mark=new Mark(this,ink);bar.addView(mark,dp(29),dp(31));
            if(compact){
                mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
                mark.setContentDescription("Statify");
                flex(bar,new View(this));
            }else{
            TextView brand=text("Statify",21,ink,true);brand.setPadding(dp(8),0,0,0);flex(bar,brand);
            }
            icon(bar,GRID,"Choose subject",()->open("choose"));
            icon(bar,Glyph.SAVE,"Saved",()->open("saved"));
        }else{
            icon(bar,Glyph.BACK,"Back",this::back);
            String title=page.equals("read")?pack.name:page.equals("choose")?"Subjects":
                    page.equals("saved")?"Saved":page.equals("write")?"Write":"Layouts";
            if(compact){
                flex(bar,new View(this));add(text(title,20,ink,true),8);
            }else flex(bar,text(title,18,ink,true));
        }
        if(!page.equals("write"))icon(bar,dark?SUN:MOON,dark?"Light appearance":"Dark appearance",()->{dark=!dark;draw();});
        switch(page){
            case "choose":picker();break;
            case "saved":shelf();break;
            case "cards":cards();break;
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
    private void shelf(){
        if(saved.isEmpty())add(text("Your saved readings will appear here during this preview.",19,ink,false),40);
        for(String id:saved)for(int n=0;n<packs.size();n++)for(int j=0;j<3;j++){
            Pack pk=packs.get(n);JSONObject row=pk.items[j];if(!id.equals(row.optString("id")))continue;
            int i=n,s=j;
            TextView link=text(pk.name+"    ↗\n"+row.optString("text"),19,pk.palette[dark?1:0][1],true);
            link.setPadding(dp(18),dp(22),dp(18),dp(22));link.setBackgroundColor(pk.palette[dark?1:0][0]);
            tap(link,()->read(i,s));add(link,15);
        }
    }
    private String when(){return new String[]{"Morning","Evening","One more"}[slot];}
    private void reading(boolean detail){
        boolean large=getResources().getConfiguration().fontScale>1.25;
        if(!detail){
            LinearLayout time=line();time.setGravity(Gravity.CENTER);add(time,22);
            if(large)time.setOrientation(LinearLayout.VERTICAL);
            for(int j=0;j<2;j++){
                int n=j;
                TextView tab=pill(n==0?"Morning":"Evening",slot==j,()->{slot=n;draw();});
                tab.setSelected(slot==j);if(j==1)time.addView(new View(this),dp(8),dp(8));
                if(large)time.addView(tab,-1,-2);else time.addView(tab);
            }
            space(12);
        }
        StudyScene hero=scene(false);body.addView(hero,-1,dp(Math.min(detail?186:262,(width()-48)*.69f)));
        if(!detail){tap(hero,()->open("read"));hero.setContentDescription(pack.alt+" Open reading.");}
        if(pack.painting!=null)add(text(pack.source,13,tint,false),8);
        if(!detail)space(12);
        add(small(detail?when():pack.name),detail?26:6);
        TextView heading=text(item.optString("text"),detail?31:36,ink,true);add(heading,12);
        if(!detail)tap(heading,()->open("read"));
        if(detail){
            for(int i=0;i<2;i++){
                TextView t=text(item.optJSONArray("reading").optString(i),19,ink,false);
                t.setLineSpacing(0,1.36f);add(t,20);
            }
            add(text(item.optString("close"),24,tint,true),32);
            if(pack.painting==null)add(text(pack.source,14,tint,false),26);
        }
        LinearLayout actions=line();add(actions,22);
        String key=item.optString("id");boolean marked=saved.contains(key);
        TextView go=pill(detail?"Back":"Read more   →",true,detail?this::back:()->open("read"));
        if(large||width()<350){
            body.removeView(actions);add(go,16);actions.setGravity(Gravity.CENTER);add(actions,8);
        }else{
            flex(actions,go);actions.addView(new View(this),dp(12),1);
        }
        icon(actions,Glyph.WRITE,"Write",()->open("write"));
        Glyph g=icon(actions,Glyph.SAVE,marked?"Remove from Saved":"Save",()->{
            if(!saved.remove(key))saved.add(key);
            int pos=((View)body.getParent()).getScrollY();
            draw();View sc=(View)body.getParent();sc.post(()->sc.scrollTo(0,pos));
        });
        if(marked)g.p.setStyle(Paint.Style.FILL);
        icon(actions,Glyph.SHARE,"Preview share and widgets",()->open("cards"));
        if(!detail){
            space(18);
            View rule=new View(this);rule.setBackgroundColor((ink&0xffffff)|0x26000000);body.addView(rule,-1,dp(1));
            TextView more=text("One more thing    ↗",17,ink,true);more.setMinHeight(dp(54));add(more,4);
            tap(more,()->read(index,2));
        }
    }
    private void writing(){
        add(text(item.optString("close"),29,ink,true),32);
        add(text("Preview only. Your words disappear when you leave this screen.",15,tint,false),14);
        EditText note=new EditText(this);
        note.setHint("A few words for yourself…");note.setHintTextColor(tint);note.setTextColor(ink);
        note.setTextSize(19);note.setBackground(null);note.setSaveEnabled(false);note.setMinLines(5);
        note.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        note.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        note.setGravity(Gravity.TOP);add(note,28);
        add(pill("Clear and go back",true,this::back),16);
    }
    private void cards(){
        String[] sizes={"Story","Portrait","Square","Widget"};
        TopicCloud formats=new TopicCloud(this);add(formats,16);
        for(int i=0;i<sizes.length;i++){
            int n=i;formats.addView(pill(sizes[i],format==i,()->{format=n;draw();}),new ViewGroup.LayoutParams(-2,-2));
        }
        FrameLayout mat=new FrameLayout(this);mat.setBackgroundColor((ink&0xffffff)|0x20000000);add(mat,18);
        int w=dp(Math.min(322,width()-72)),h=Math.round(w*new float[]{16/9f,1.25f,1f,.55f}[format]);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(paper);card.setPadding(dp(14),dp(12),dp(14),dp(12));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(w,h,Gravity.CENTER);
        lp.setMargins(0,dp(12),0,dp(12));mat.addView(card,lp);
        card.addView(text("Statify    /    "+pack.name,12,ink,true));
        card.addView(scene(true),new LinearLayout.LayoutParams(-1,dp(54),1));
        card.addView(text(item.optString("text"),format==3?15:21,ink,true));
        if(format!=3||pack.painting!=null)card.addView(text(pack.source,11,tint,false));
        card.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        lp.height=Math.max(h,card.getMeasuredHeight());card.setLayoutParams(lp);
        add(text("Private preview only. Nothing will be shared.",14,tint,false),16);
    }
}
