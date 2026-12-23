package com.statify.app;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import static com.statify.app.Edition.*;

public class MainActivity extends androidx.activity.ComponentActivity {
    int PAPER,INK,MUTED,SOFT; boolean dark;
    SharedPreferences prefs;
    LinearLayout body;
    int preview=-1, page, current;
    boolean sensitive;
    final Handler clock=new Handler(Looper.getMainLooper());
    final Runnable tick=()->{ if(page==0 && preview<0) render(); schedule(); };
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){ if(page!=0) show(0); else finish(); }
        });
        prefs=getSharedPreferences("local",MODE_PRIVATE);
    }
    void schedule(){
        LocalDateTime now=LocalDateTime.now();
        clock.postDelayed(tick,Duration.between(now,now.toLocalDate().atStartOfDay().plusHours(6*(slot(now.getHour())+1))).toMillis()+100);
    }
    @Override protected void onResume(){ super.onResume(); render(); schedule(); }
    @Override protected void onPause(){clock.removeCallbacks(tick);super.onPause();}
    void show(int p){
        int old=page;page=p;render();
        if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
        body.setTranslationX(dp(p==0?-24:old==p?0:36));body.setAlpha(.15f);
        body.animate().alpha(1).translationX(0).setDuration(300).setInterpolator(new android.view.animation.PathInterpolator(.2f,.8f,.2f,1));
    }
    TextView type(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setLetterSpacing(size>=27?-.045f:size>15?-.018f:0);
        t.setIncludeFontPadding(false);
        return t;
    }
    TextView label(String s,int size,int color,int space){
        TextView t=type(s,size,color,size>=20);
        t.setPadding(dp(24),dp(space),dp(24),0);body.addView(t);return t;
    }
    LinearLayout row(int gap){
        LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(dp(24),dp(gap),dp(24),0);body.addView(l);return l;
    }
    void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    void icon(LinearLayout l,String id,String path,Runnable action){
        Glyph g=new Glyph(this,path,INK,25);g.setContentDescription(id);g.setFocusable(true);
        g.setOnClickListener(v->action.run());
        g.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33888888),null,null));
        l.addView(g,dp(48),dp(48));
    }
    void divider(int gap){
        View line=new View(this);line.setBackgroundColor(SOFT);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,Math.max(1,dp(1)/2));
        lp.setMargins(dp(24),dp(gap),dp(24),0);body.addView(line,lp);
    }
    void option(String text,boolean checked,Runnable action){
        LinearLayout l=row(0);l.setMinimumHeight(dp(55));l.setOnClickListener(v->action.run());
        flex(l,type(text,17,INK,false));l.addView(type(checked?"✓":"›",23,checked?INK:MUTED,false));divider(0);
    }
    void render(){
        dark=prefs.getBoolean("dark",(getResources().getConfiguration().uiMode&48)==32);
        PAPER=dark?Color.BLACK:Color.WHITE; INK=dark?Color.WHITE:Color.BLACK;
        MUTED=dark?0xffaaaaaa:0xff666666;SOFT=dark?0xff383838:0xffdedede;
        getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(PAPER);getWindow().setNavigationBarColor(PAPER);
        ScrollView root=new ScrollView(this);root.setBackgroundColor(PAPER);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(0,0,0,dp(22));
        root.addView(body);setContentView(root);
        LinearLayout top=row(8);top.setPadding(dp(page==0?23:8),dp(8),dp(12),0);
        if(page==0){
            TextView word=type("Statify",29,INK,true);word.setLetterSpacing(-.063f);
            flex(top,word);icon(top,"Profile",Glyph.USER,()->show(1));icon(top,"Settings",Glyph.SETTINGS,()->show(2));home();
        }else{
            icon(top,"Done",Glyph.BACK,()->show(0));top.addView(type(page==1?"Profile":"Settings",20,INK,true));
            if(page==1)profile();else settings();
        }
    }
    double weight(int i){return prefs.getBoolean("learn",true)?score(prefs.getInt("yes"+i,0),prefs.getInt("no"+i,0)):.5;}
    int topic(int s){return prefs.getInt("chosen",-1)>=0?prefs.getInt("chosen",-1):select(weight(0),weight(1),s);}
    String key(int s){return LocalDate.now()+"-"+s;}
    void home(){
        LocalDateTime now=LocalDateTime.now();
        int s=preview<0?slot(now.getHour()):preview;
        current=s;
        int i=prefs.getInt(key(s),topic(s));
        LinearLayout local=row(10);
        flex(local,type("Bengaluru  ·  "+now.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.ENGLISH)),14,MUTED,false));
        local.addView(new Glyph(this,s==0?Glyph.MOON:s==2?Glyph.SUN:Glyph.CLOUD,INK,18),dp(24),dp(24));
        local.addView(type(" "+weather[s],14,INK,false));
        int height=getResources().getConfiguration().screenHeightDp;
        LinearLayout.LayoutParams art=new LinearLayout.LayoutParams(-1,dp(Math.min(212,Math.max(124,height/4-20))));
        art.topMargin=dp(height>800?32:14);body.addView(new Orbit(this,s,INK),art);
        TextView edition=label(period[s]+" edition",14,MUTED,19);
        edition.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        String line=sensitive?"Take this hour slowly. There’s no right way to feel.":thoughts[s][i];
        TextView quote=label(line,35,INK,9);quote.setLineSpacing(0,1.02f);
        if(android.animation.ValueAnimator.areAnimatorsEnabled()){
            quote.setTranslationY(dp(12));quote.setAlpha(0);
            quote.animate().alpha(1).translationY(0).setDuration(360).setStartDelay(65);
        }
        if(!sensitive){
            LinearLayout l=row(10);l.setPadding(dp(12),dp(10),dp(12),0);
            if(prefs.getBoolean("learn",true)&&!prefs.contains(key(s))){
                icon(l,"Helpful",Glyph.HEART,()->vote(s,i,"yes",l));
                icon(l,"Less like this",Glyph.LESS,()->vote(s,i,"no",l));
            }else if(prefs.contains(key(s)))l.addView(type("   Feedback saved",14,MUTED,false));
            flex(l,new View(this));
            icon(l,"Share thought",Glyph.SHARE,()->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,line),"Share thought")));
        }
        divider(sensitive?36:17);
        label("Around you  ·  "+(sensitive?"Local update":topics[i])+"  ·  Sample",14,MUTED,22);
        TextView headline=label(sensitive?"Families move to shelters after flooding near the lake":stories[s][i],20,INK,9);
        headline.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        LinearLayout end=row(32);flex(end,type("Next edition at "+new String[]{"6 am","noon","6 pm","midnight"}[s],14,MUTED,false));
        for(int n=0;n<4;n++){
            View dash=new View(this);GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(2));bg.setColor(n==s?INK:SOFT);dash.setBackground(bg);
            LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(dp(n==s?22:9),dp(4));bar.leftMargin=dp(4);end.addView(dash,bar);
        }
    }
    void vote(int s,int i,String kind,LinearLayout l){
        if(prefs.contains(key(s)))return;
        prefs.edit().putInt(kind+i,prefs.getInt(kind+i,0)+1).putInt(key(s),i).apply();
        l.removeViews(0,2);
        TextView receipt=type("   ✓  Feedback saved",14,INK,false);l.addView(receipt,0);
        if(android.animation.ValueAnimator.areAnimatorsEnabled()){
            receipt.setAlpha(0);receipt.setTranslationY(dp(6));receipt.animate().alpha(1).translationY(0).setDuration(210);
        }
    }
    void profile(){
        label("Bengaluru",31,INK,30);
        label("Sample city",15,MUTED,5);
        label("Interests",21,INK,38);
        label("With both topics on, your feedback helps pick the next story.",16,MUTED,9);
        divider(18);
        for(int j=-1;j<2;j++){
            int i=j;option(i<0?"Both":topics[i],prefs.getInt("chosen",-1)==i,()->{prefs.edit().putInt("chosen",i).apply();render();});
        }
        label("Personalisation",21,INK,38);
        boolean learn=prefs.getBoolean("learn",true);
        label(learn?"Tap the heart for more like this or the minus for less. Votes stay on this device.":"Learning is paused. Your votes are ignored.",16,MUTED,9);divider(18);
        option(learn?"Pause learning":"Resume learning",false,()->{prefs.edit().putBoolean("learn",!learn).apply();render();});
        option("Clear feedback",false,()->{
            SharedPreferences.Editor edit=prefs.edit();
            for(String k:prefs.getAll().keySet()) if(k.startsWith("yes")||k.startsWith("no")||k.matches("[0-9].*"))edit.remove(k);
            edit.apply();render();Toast.makeText(this,"Feedback cleared",Toast.LENGTH_SHORT).show();
        });
    }
    void settings(){
        label("Appearance",21,INK,28);divider(16);
        option(dark?"Switch to light mode":"Switch to dark mode",false,()->{prefs.edit().putBoolean("dark",!dark).apply();show(2);});
        label("Preview an edition",21,INK,32);divider(14);
        for(int j=0;j<4;j++){
            int s=j;option(period[s],preview==s,()->{preview=s;show(0);});
        }
        option("Use device time",preview<0,()->{preview=-1;show(0);});
        option(sensitive?"Return to ordinary stories":"Preview a sensitive story",false,()->{sensitive=!sensitive;show(0);});
        label("Notifications",21,INK,32);
        label("Scheduled push is off in this preview.",15,MUTED,6);divider(14);
        option("Send test notification",false,this::notifyDemo);
    }
    void notifyDemo(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},1);return;
        }
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("edition","Editions",NotificationManager.IMPORTANCE_DEFAULT));
        if(!nm.areNotificationsEnabled()){denied();return;}
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1,new Notification.Builder(this,"edition").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Your edition is ready").setContentText("Open Statify for a moment to pause.")
            .setContentIntent(open).setAutoCancel(true).build());
    }
    void denied(){Toast.makeText(this,"Notifications off. You can still read here.",Toast.LENGTH_LONG).show();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED)notifyDemo();else denied();
    }
}
