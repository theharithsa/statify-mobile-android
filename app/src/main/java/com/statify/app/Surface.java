package com.statify.app;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;
import androidx.core.view.*;
import java.util.function.BooleanSupplier;

/** Shared monochrome layout, typography, navigation transitions and insets. */
abstract class Surface extends androidx.activity.ComponentActivity {
    int PAPER,INK,MUTED,SOFT,GRAY;
    boolean dark;
    SharedPreferences prefs;
    FrameLayout stage, content;
    PinnedNavigation navigation;
    ReaderSky sky;
    ScrollView scroll;
    LinearLayout body;
    Typeface display, regular;
    static final String RIGHT="M9 5L16 12L9 19";
    static final String DOWN="M4 8L12 16L20 8";
    static final String CHECK="M4 12L10 18L21 6";
    static final PathInterpolator EASE=new PathInterpolator(.2f,.78f,.18f,1f);
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    int height(){return getResources().getConfiguration().screenHeightDp;}
    boolean motion(){return ValueAnimator.areAnimatorsEnabled() && prefs.getBoolean("motion",true);}

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        display=getResources().getFont(R.font.display);
        regular=getResources().getFont(R.font.body);
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        // The content respects cutouts and touch insets. The sky extends underneath them.
        if(android.os.Build.VERSION.SDK_INT<35){
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);
        }
        if(android.os.Build.VERSION.SDK_INT>=29){
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }
        stage=new FrameLayout(this);
        setContentView(stage);
        ViewCompat.setOnApplyWindowInsetsListener(stage,(v,ins)->{
            androidx.core.graphics.Insets b=ins.getInsets(WindowInsetsCompat.Type.systemBars()
                    |WindowInsetsCompat.Type.displayCutout()|WindowInsetsCompat.Type.ime());
            v.setPadding(b.left,b.top,b.right,b.bottom);
            return ins;
        });
    }

    void palette(){
        display=getResources().getFont(R.font.display);regular=getResources().getFont(R.font.body);
        boolean system=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        dark=prefs.getBoolean("dark",system);
        PAPER=dark?Color.BLACK:Color.WHITE;
        INK=dark?Color.WHITE:Color.BLACK;
        MUTED=dark?0xffaeaeae:0xff636363;
        SOFT=dark?0xff3b3b3b:0xffdddddd;
        GRAY=dark?0xff171717:0xfff3f3f4;
        sky=null;
        stage.setBackgroundColor(PAPER);
        WindowInsetsControllerCompat controller=WindowCompat.getInsetsController(getWindow(),stage);
        controller.setAppearanceLightStatusBars(!dark);
        controller.setAppearanceLightNavigationBars(!dark);
    }

    void begin(){
        palette();
        content=new FrameLayout(this);
        navigation=null;
        scroll=new ScrollView(this);
        scroll.setBackgroundColor(PAPER);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        body=column();
        body.setPadding(0,0,0,dp(22));
        scroll.addView(body);
        content.addView(scroll);
    }

    LinearLayout pinHeader(String title,Runnable back){
        boolean brand=back==null;
        LinearLayout controls=new LinearLayout(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setPadding(dp(brand?26:8),0,dp(brand?12:18),0);
        View heading;
        TextView text;
        if(brand){
            text=type("Statify",19,INK,true);text.setLetterSpacing(-.03f);
            heading=text;
        }else{
            icon(controls,"Back",Glyph.BACK,back);
            text=type(title,21,INK,true);
            heading=text;
        }
        text.setMaxLines(1);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setAutoSizeTextTypeUniformWithConfiguration(14,brand?19:21,1,TypedValue.COMPLEX_UNIT_SP);
        controls.addView(heading,new LinearLayout.LayoutParams(0,-1,1));
        navigation=new PinnedNavigation(this,controls,heading,brand,brand||MainActivity.SAVED.equals(title));
        return controls;
    }

    void mount(int direction,int offset){
        View previous=stage.getChildCount()==0?null:stage.getChildAt(stage.getChildCount()-1);
        while(stage.getChildCount()>1)stage.removeViewAt(0);
        if(previous!=null){
            previous.animate().cancel();
            previous.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        stage.addView(content);
        FrameLayout incoming=content;
        if(offset>0){
            ScrollView host=scroll;
            OneShotPreDrawListener.add(host,()->host.scrollTo(0,offset));
        }
        if(previous==null)return;
        if(direction==0||!motion()){stage.removeView(previous);return;}
        previous.animate().translationX(-direction*dp(36)).alpha(.15f).setInterpolator(EASE)
                .setDuration(290).withEndAction(()->stage.removeView(previous));
        incoming.setTranslationX(direction*dp(68));incoming.setAlpha(0);
        incoming.animate().translationX(0).alpha(1).setInterpolator(EASE).setDuration(320);
    }

    LinearLayout column(){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    TextView type(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(bold?display:regular);
        t.setLetterSpacing(size>=27?-.033f:size>15?-.016f:0f);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0,size>=25?1.03f:1.12f);
        return t;
    }
    TextView label(String s,int size,int color,int space){
        TextView t=type(s,size,color,size>=20);
        t.setPadding(dp(24),dp(space),dp(24),0);body.addView(t);return t;
    }
    TextView center(String s,int size,int color,int space){
        TextView t=label(s,size,color,space);t.setGravity(Gravity.CENTER);return t;
    }
    LinearLayout row(int gap){
        LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(dp(24),dp(gap),dp(24),0);body.addView(l);return l;
    }
    void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    void space(){body.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));}
    void click(View v,Runnable action){
        v.setFocusable(true);
        v.setOnClickListener(view->action.run());
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x28888888),null,new ColorDrawable(Color.WHITE)));
    }
    Glyph icon(LinearLayout l,String id,String path,Runnable action){
        Glyph g=new Glyph(this,path,INK,24);g.setContentDescription(id);
        click(g,action);l.addView(g,dp(48),dp(48));return g;
    }
    void divider(int gap){
        View line=new View(this);line.setBackgroundColor(SOFT);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,1);
        lp.setMargins(dp(24),dp(gap),dp(24),0);body.addView(line,lp);
    }
    private LinearLayout preference(String text,String value,boolean selected,Runnable action){
        LinearLayout l=row(0);
        l.setBaselineAligned(false);
        l.setMinimumHeight(dp(48));
        click(l,action);
        TextView title=type(text,15,INK,selected);
        TextView tag=value.isEmpty()?null:type(value,14,MUTED,false);
        // Keep both labels readable when a long city or a large font needs another line.
        int available=dp(getResources().getConfiguration().screenWidthDp)-l.getPaddingLeft()-l.getPaddingRight();
        if(tag!=null && title.getPaint().measureText(text)+tag.getPaint().measureText(value)+dp(32)>available){
            LinearLayout pair=column();
            pair.setPaddingRelative(0,dp(8),dp(12),dp(8));
            pair.addView(title);
            pair.addView(tag);
            flex(l,pair);
        }else{
            title.setPaddingRelative(0,dp(8),dp(12),dp(8));
            flex(l,title);
            if(tag!=null){
                tag.setGravity(Gravity.END);
                tag.setPaddingRelative(0,dp(8),dp(8),dp(8));
                l.addView(tag);
            }
        }
        return l;
    }
    void option(String text,String value,Runnable action){
        LinearLayout l=preference(text,value,false,action);
        Glyph arrow=new Glyph(this,RIGHT,MUTED,16);
        arrow.setScaleX(getResources().getConfiguration().getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?-1:1);
        l.addView(arrow,dp(12),dp(24));
        divider(0);
    }
    // One native, full-width switch exposes its label and checked state together.
    // Re-read the setting after the request. A pending confirmation must not flip it.
    void switchOption(String text,BooleanSupplier checked,Runnable action){
        Switch control=new Switch(this,null,0);
        control.setShowText(false);
        control.setText(text);
        control.setTextSize(15);
        control.setTypeface(regular);
        control.setTextColor(INK);
        control.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        control.setIncludeFontPadding(false);
        control.setLineSpacing(0,1.12f);
        control.setPaddingRelative(dp(24),dp(8),dp(24),dp(8));
        control.setMinHeight(dp(48));
        control.setSwitchPadding(dp(12));
        control.setSwitchMinWidth(dp(44));
        ColorStateList tint=new ColorStateList(
                new int[][]{{android.R.attr.state_checked},{}},new int[]{INK,dark?0xff898989:0xff777777});
        GradientDrawable track=capsule(INK,0);
        track.setSize(dp(44),dp(24));
        track.setColor(tint);
        control.setTrackDrawable(track);
        control.setSplitTrack(false);
        GradientDrawable knob=capsule(PAPER,0);
        knob.setSize(dp(24),dp(24));
        knob.setStroke(dp(3),tint);
        control.setThumbDrawable(knob);
        control.setChecked(checked.getAsBoolean());
        control.setOnCheckedChangeListener((button,requested)->{
            action.run();
            button.setChecked(checked.getAsBoolean());
        });
        click(control,()->{if(!motion())control.jumpDrawablesToCurrentState();});
        body.addView(control,-1,-2);
        divider(0);
    }
    void choice(String text,boolean checked,Runnable action){
        LinearLayout l=preference(text,"",checked,action);
        l.setSelected(checked);
        if(checked)l.addView(new Glyph(this,CHECK,INK,20),dp(20),dp(24));
        divider(0);
    }
    GradientDrawable capsule(int fill,int border){
        GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(dp(50));shape.setColor(fill);
        if(border!=0)shape.setStroke(dp(1),border);
        return shape;
    }
    TextView button(String text,boolean primary,int gap,Runnable action){
        TextView t=type(text,16,primary?PAPER:INK,true);t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14),dp(14),dp(14),dp(14));t.setMinHeight(dp(56));
        t.setBackground(capsule(primary?INK:GRAY,0));t.setClipToOutline(true);click(t,action);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(dp(24),dp(gap),dp(24),0);body.addView(t,lp);return t;
    }
    void rise(View v,int delay){
        if(!motion())return;
        v.setTranslationY(dp(16));v.setAlpha(0);
        v.animate().alpha(1).translationY(0).setDuration(405).setInterpolator(EASE).setStartDelay(delay);
    }
    TextView mark(LinearLayout l,int size){
        l.addView(new Mark(this,INK),dp(size),dp(size));
        TextView word=type("Statify",size-4,INK,true);
        word.setLetterSpacing(-.058f);word.setPadding(dp(6),0,0,dp(2));flex(l,word);
        return word;
    }
    Orbit artwork(int s,int size,boolean ribbon){
        Orbit o=new Orbit(this,s,INK,ribbon);
        if(!prefs.getBoolean("motion",true))o.setFrozen(true);
        body.addView(o,-1,dp(size));
        return o;
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
}
