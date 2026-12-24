package com.statify.app;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.net.Uri;
import androidx.lifecycle.ViewModelProvider;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static com.statify.app.Edition.*;

/** The sample experience remains offline until the user connects a live profile. */
public class MainActivity extends Surface {
    static final String WELCOME="Welcome", TOPICS="Interests", INTRO="Your day", HOME="Today",
            PROFILE="Profile", OPTIONS="Settings", READER="Around you", LOOK="Appearance",
            PRIVACY="Privacy & history", ALERTS="Notifications", DEMO="Preview editions", NAME="Your name";
    static final String LIVE="Live editions";
    static final int LIVE_PERMISSION=2;
    LiveState live;
    String page;
    final ArrayList<String> stack=new ArrayList<>();
    final Handler clock=new Handler(Looper.getMainLooper());
    final Runnable tick=()->{if(HOME.equals(page)&&this.preview<0)draw(0);schedule();};
    SharedPreferences session;
    EditionBook book;
    EditionBook.Entry article;
    Set<String> selection;
    boolean sensitive, firstResume=true;
    int preview=-1,historyIndex,homeOffset;
    long shownWindow;
    final ActivityResultLauncher<Intent> unlock=registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),result->{
                if(result.getResultCode()==RESULT_OK)enter("device");
                else toast("Sign-in cancelled");
            });

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        live=new ViewModelProvider(this).get(LiveState.class);
        session=getSharedPreferences("session",MODE_PRIVATE);
        useProfile(session.getString("profile","guest"));
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){back();}
        });
        if(saved!=null){
            stack.addAll(saved.getStringArrayList("pages"));
            preview=saved.getInt("preview",-1);sensitive=saved.getBoolean("sensitive");
            homeOffset=saved.getInt("offset");historyIndex=saved.getInt("history");
            selection=new LinkedHashSet<>(saved.getStringArrayList("selection"));
            if(saved.containsKey("liveArticle")&&live.client.active()){
                try{
                    LiveEdition item=new LiveEdition(new org.json.JSONObject(saved.getString("liveArticle")),saved.getLong("article"));
                    article=new EditionBook.Entry(item);
                }catch(org.json.JSONException | RuntimeException invalid){stack.remove(READER);}
            }else if(saved.containsKey("liveArticle"))stack.remove(READER);
            else if(saved.containsKey("article"))article=new EditionBook.Entry(saved.getLong("article"),saved.getInt("topic"),true);
        }
        if(stack.isEmpty())stack.add(!session.contains("profile")?WELCOME:prefs.getBoolean("ready",false)?HOME:TOPICS);
        if(saved==null && getIntent().hasExtra("editionId") && live.client.active()){
            stack.clear();stack.add(HOME);
        }
        draw(0);
        if(saved==null)addContentView(new Splash(this),new ViewGroup.LayoutParams(-1,-1));
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        if(!live.client.active()||!intent.hasExtra("editionId"))return;
        // A delayed push always opens the current Bengaluru window.
        setIntent(intent);
        preview=-1;sensitive=false;live.refresh();reset(HOME);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putStringArrayList("pages",new ArrayList<>(stack));
        out.putStringArrayList("selection",new ArrayList<>(selection));
        out.putInt("preview",preview);out.putBoolean("sensitive",sensitive);
        out.putInt("offset",HOME.equals(page)?scroll.getScrollY():homeOffset);
        out.putInt("history",historyIndex);
        if(article!=null&&READER.equals(page)){
            out.putLong("article",article.window);out.putInt("topic",article.story.topic);
            if(article.live!=null)out.putString("liveArticle",article.live.json);
        }
    }
    void useProfile(String name){
        prefs=getSharedPreferences(name.equals("device")?"device":"local",MODE_PRIVATE);
        book=new EditionBook(prefs);selection=book.interests();
        live.bind(LiveClient.get(this),prefs);
    }
    boolean liveMode(){return preview<0&&!sensitive&&live.client.active();}
    LocalDateTime localTime(){return liveMode()?LocalDateTime.now(LiveEdition.ZONE):LocalDateTime.now();}
    @Override protected void onStart(){super.onStart();live.listen(this::liveChanged);}
    @Override protected void onStop(){live.listen(null);super.onStop();}
    void liveChanged(){
        if(isFinishing()||isDestroyed())return;
        LiveState.Destination destination=live.destination;live.destination=null;
        if(live.message!=null){toast(live.message);live.message=null;}
        if(destination==LiveState.Destination.SIGN_OUT){finishSignOut();return;}
        if(destination==LiveState.Destination.HOME){
            preview=-1;sensitive=false;reset(HOME);schedule();return;
        }
        if(destination==LiveState.Destination.SETTINGS&&!LIVE.equals(page)){open(LIVE);return;}
        if(LIVE.equals(page)||ALERTS.equals(page)||HOME.equals(page)){
            if(HOME.equals(page))homeOffset=scroll.getScrollY();
            draw(0);
        }
    }
    void schedule(){
        clock.removeCallbacks(tick);
        LocalDateTime now=localTime();
        LocalDateTime next=now.toLocalDate().atStartOfDay().plusHours(6*(slot(now.getHour())+1));
        clock.postDelayed(tick,Duration.between(now,next).toMillis()+100);
    }
    @Override protected void onResume(){
        super.onResume();
        if(READER.equals(page)&&article!=null&&article.live!=null&&article.live.expiresMs<=System.currentTimeMillis())back();
        if(!firstResume && (ALERTS.equals(page)||LIVE.equals(page)||(HOME.equals(page)&&this.preview<0&&shownWindow!=currentWindow())))draw(0);
        firstResume=false;schedule();
    }
    @Override protected void onPause(){clock.removeCallbacks(tick);super.onPause();}
    void open(String target){
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        if(TOPICS.equals(target))selection=book.interests();
        if(LIVE.equals(target))live.resetForm();
        stack.add(target);draw(1);
    }
    void reset(String target){
        stack.clear();stack.add(target);homeOffset=historyIndex=0;article=null;draw(1);
    }
    void back(){
        if(live.busy&&LIVE.equals(page)){toast("Saving your choices…");return;}
        if(stack.size()<2){
            if(TOPICS.equals(page)&&!prefs.getBoolean("ready",false))signOut();
            else finish();
            return;
        }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(stage.getWindowToken(),0);
        stack.remove(stack.size()-1);draw(-1);
    }
    void draw(int direction){
        page=stack.get(stack.size()-1);
        begin();
        if(!HOME.equals(page)&&!WELCOME.equals(page)){
            LinearLayout bar=row(0);bar.setPadding(dp(8),dp(9),dp(18),0);
            icon(bar,"Back",Glyph.BACK,this::back);
            flex(bar,type(page,19,INK,true));
            if((TOPICS.equals(page)||INTRO.equals(page))&&!prefs.getBoolean("ready",false))
                bar.addView(type(TOPICS.equals(page)?"1 / 2":"2 / 2",14,MUTED,false));
        }
        switch(page){
            case WELCOME: welcome(); break;
            case LIVE: liveSettings(); break;
            case TOPICS: interests(); break;
            case INTRO: intro(); break;
            case HOME: home(); break;
            case READER: read(); break;
            case PROFILE: profile(); break;
            case NAME: name(); break;
            case OPTIONS: settings(); break;
            case LOOK: appearance(); break;
            case PRIVACY: privacy(); break;
            case ALERTS: alerts(); break;
            case DEMO: demo(); break;
            default: throw new IllegalStateException(page);
        }
        mount(direction,HOME.equals(page)?homeOffset:0);
    }

    void welcome(){
        LinearLayout brand=row(22);mark(brand,33);
        space();
        artwork(1,Math.max(205,Math.min(310,height()/3)),false);
        space();
        rise(label("A moment\njust for you.",44,INK,12),50);
        label("One local story and a thought to take with you, four times a day.",18,MUTED,14);
        space();
        button("Sign in with device lock",true,32,this::authenticate);
        button("Continue as guest",false,10,()->enter("guest"));
        center("Your profile stays on this device.",13,MUTED,18);
    }
    @SuppressWarnings("deprecation")
    void authenticate(){
        KeyguardManager manager=getSystemService(KeyguardManager.class);
        Intent intent=manager.createConfirmDeviceCredentialIntent("Sign in to Statify","Unlock your local profile");
        if(manager.isDeviceSecure()&&intent!=null)unlock.launch(intent);
        else new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle("Device lock is off")
                .setMessage("Set a screen lock in Android settings to use this sign-in option, or continue as a guest.")
                .setPositiveButton("Settings",(d,i)->startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)))
                .setNegativeButton("Back",null).show();
    }
    void enter(String id){
        useProfile(id);
        session.edit().putString("profile",id).apply();
        reset(prefs.getBoolean("ready",false)?HOME:TOPICS);
    }
    void signOut(){
        if(live.busy){toast("Please wait for the update to finish");return;}
        if(live.client.active())confirmDisconnect(true);else finishSignOut();
    }
    void finishSignOut(){
        preview=-1;sensitive=false;
        session.edit().remove("profile").apply();useProfile("guest");reset(WELCOME);
    }
    void interests(){
        boolean editing=prefs.getBoolean("ready",false);
        center("What moves you?",32,INK,34);
        center("Pick one or more topics. You can change them anytime.",16,MUTED,10);
        space();
        TopicCloud cloud=new TopicCloud(this);
        cloud.setPadding(dp(12),dp(22),dp(12),dp(16));
        body.addView(cloud,-1,-2);
        space();
        TextView count=center("",14,MUTED,10);
        TextView next=button(editing?"Save interests":"Continue",true,12,()->{
            if(selection.isEmpty())return;
            if(editing){
                prefs.edit().putStringSet("interests",new HashSet<>(selection)).apply();
                live.updateSummary();toast("Updated for your next edition");back();
            }else open(INTRO);
        });
        Runnable update=()->{
            count.setText(selection.isEmpty()?"Choose a topic":selection.size()+" selected");
            next.setEnabled(!selection.isEmpty());next.setAlpha(selection.isEmpty()?.35f:1f);
        };
        int[] order={2,0,3,5,4,6,1,8,9,7,10,11,12,13};
        int[] sizes={19,16,18,16,20,17,21,18,16,17,21,16,17,19};
        for(int j=0;j<order.length;j++){
            String item=topics[order[j]];
            TextView chip=type(item,sizes[j],INK,true);
            chip.setGravity(Gravity.CENTER);chip.setMinHeight(dp(49));chip.setPadding(dp(16),dp(9),dp(16),dp(9));
            Runnable style=()->{
                boolean selected=selection.contains(item);
                chip.setSelected(selected);chip.setTextColor(selected?PAPER:INK);
                chip.setBackground(capsule(selected?INK:GRAY,0));
            };
            style.run();
            chip.setOnClickListener(v->{
                if(!selection.add(item))selection.remove(item);
                style.run();update.run();
                if(motion()){
                    v.animate().cancel();v.setAlpha(1);v.setTranslationY(0);
                    v.setScaleX(.9f);v.setScaleY(.9f);
                    v.animate().scaleX(1).scaleY(1).setStartDelay(0).setDuration(300)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(1.65f));
                }
            });
            cloud.addView(chip,new ViewGroup.LayoutParams(-2,-2));
            rise(chip,40+j*24);
        }
        update.run();
    }
    void intro(){
        space();artwork(2,145,true);
        label("Four moments.\nOne story at a time.",34,INK,12);
        label("Each edition follows your local clock. Scroll down to revisit the ones you missed.",17,MUTED,14);
        divider(24);
        for(int i=0;i<4;i++){
            LinearLayout l=row(0);l.setMinimumHeight(dp(47));
            flex(l,type(period[(i+1)%4],16,INK,true));
            l.addView(type(new String[]{"6 am","12 pm","6 pm","12 am"}[i],16,MUTED,false));divider(0);
            rise(l,80+i*50);
        }
        space();
        center(live.client.configured()?"Try the Bengaluru pilot or explore a sample edition.":"Preview with sample stories from Bengaluru",13,MUTED,20);
        if(live.client.configured())button("Try live editions",true,14,()->{
            completeIntro();open(LIVE);
        });
        button("See my edition",!live.client.configured(),14,this::completeIntro);
    }
    void completeIntro(){
        prefs.edit().putStringSet("interests",new HashSet<>(selection)).putBoolean("ready",true).apply();
        reset(HOME);
    }

    long currentWindow(){
        LocalDateTime now=localTime();
        return EditionBook.window(now.toLocalDate(),preview<0?slot(now.getHour()):preview);
    }
    String date(LocalDate date){return date.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.ENGLISH));}
    void home(){
        body.setPadding(0,0,0,0);
        LinearLayout root=body;
        final LinearLayout today=column();
        root.addView(today,-1,-2);
        body=today;
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(today.getMinimumHeight()!=b-t)today.setMinimumHeight(b-t);
        });
        shownWindow=currentWindow();
        boolean connected=liveMode();
        LiveEdition remote=connected?live.get(shownWindow):null;
        EditionBook.Entry entry=connected?(remote==null?null:new EditionBook.Entry(remote)):
                book.current(shownWindow,sensitive,preview>=0);
        int s=Math.floorMod(shownWindow,4);
        LinearLayout top=row(0);
        top.setPadding(dp(21),dp(8),dp(12),0);
        mark(top,31);
        icon(top,"Profile",Glyph.USER,()->open(PROFILE));icon(top,"Settings",Glyph.SETTINGS,()->open(OPTIONS));
        LinearLayout local=row(10);
        LocalDate recorded=LocalDate.ofEpochDay(Math.floorDiv(shownWindow,4));
        flex(local,type("Bengaluru  ·  "+date(recorded),14,MUTED,false));
        String conditions=connected?(remote==null?"":remote.weather):weather[s];
        if(!conditions.isEmpty()){
            boolean clear=connected?conditions.endsWith("Clear"):s==0||s==2;
            local.addView(new Glyph(this,clear?(s==0||s==3?Glyph.MOON:Glyph.SUN):Glyph.CLOUD,INK,18),dp(24),dp(24));
            local.addView(type(" "+conditions,14,INK,false));
        }
        artwork(s,Math.min(255,Math.max(173,height()/3-45)),false);
        label(period[s]+" edition"+(connected?"  ·  Live":preview<0?"":"  ·  Preview"),14,MUTED,8);
        if(entry==null){
            label(live.loading?"Finding your edition…":live.failed?"Couldn’t refresh this edition":"No verified story yet",30,INK,12);
            label(live.loading?"Checking Bengaluru for a local story.":live.failed?
                    "Check your connection and try again.":"We’ll wait for a reliable local update.",16,MUTED,13);
            if(!live.loading)button("Try again",false,22,live::retry);
        }else{
            TextView quote=label(entry.story.thought,34,INK,10);rise(quote,65);
            if(!entry.sensitive()){
                LinearLayout l=row(0);l.setPadding(dp(12),dp(12),dp(12),0);
                if(prefs.getBoolean("learn",true)&&!book.voted(entry)){
                    icon(l,"Helpful",Glyph.HEART,()->vote(entry,true,l));
                    icon(l,"Less like this",Glyph.LESS,()->vote(entry,false,l));
                }else if(book.voted(entry))l.addView(type("   Feedback saved",14,MUTED,false));
                flex(l,new View(this));icon(l,"Share thought",Glyph.SHARE,()->share(entry));
            }
            divider(entry.sensitive()?28:13);
            headline(entry);
            if(connected&&live.failed){
                TextView cached=label("Saved copy  ·  Tap to retry",14,MUTED,12);click(cached,live::retry);
            }
        }
        LinearLayout end=row(21);flex(end,type("Next edition at "+new String[]{"6 am","noon","6 pm","midnight"}[s],14,MUTED,false));
        for(int n=0;n<4;n++){
            View dash=new View(this);dash.setBackground(capsule(n==s?INK:SOFT,0));
            LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(dp(n==s?22:9),dp(4));bar.leftMargin=dp(4);end.addView(dash,bar);
        }
        if(live.client.configured()){
            LinearLayout controls=row(3);controls.setMinimumHeight(dp(48));
            TextView status=type(connected?"Live settings":live.client.active()?"Back to live editions":"Try live editions",14,INK,true);
            flex(controls,status);
            click(controls,()->{
                if(!connected&&live.client.active()){preview=-1;sensitive=false;reset(HOME);}
                else open(LIVE);
            });
            if(remote!=null&&!remote.weather.isEmpty())weatherCredit(controls);
        }
        space();
        List<EditionBook.Entry> past=connected?LiveEdition.earlier(prefs,shownWindow):book.earlier(shownWindow);
        if(past.isEmpty()){body=root;return;}

        LinearLayout panel=column();panel.setBackgroundColor(GRAY);panel.setMinimumHeight(dp(height()-65));
        LinearLayout more=row(0);more.setGravity(Gravity.CENTER);more.setMinimumHeight(dp(72));
        more.addView(type("Earlier editions  ",14,MUTED,true));
        more.addView(new Glyph(this,DOWN,MUTED,16),dp(20),dp(22));
        ScrollView host=scroll;
        click(more,()->{if(motion())host.smoothScrollTo(0,panel.getTop());else host.scrollTo(0,panel.getTop());});
        body=root;
        root.addView(panel,-1,-2);
        historyIndex=Math.min(historyIndex,past.size()-1);
        history(panel,past,0);
    }
    void history(LinearLayout panel,List<EditionBook.Entry> entries,int direction){
        LinearLayout main=body;
        panel.removeAllViews();body=panel;
        LinearLayout header=row(20);
        flex(header,type("History",28,INK,true));
        header.addView(type((historyIndex+1)+" / "+entries.size(),14,MUTED,false));
        icon(header,"More recent",Glyph.BACK,()->{
            if(historyIndex>0){historyIndex--;history(panel,entries,-1);}
        }).setAlpha(historyIndex>0?1f:.25f);
        icon(header,"Older edition",RIGHT,()->{
            if(historyIndex+1<entries.size()){historyIndex++;history(panel,entries,1);}
        }).setAlpha(historyIndex+1<entries.size()?1f:.25f);
        EditionBook.Entry entry=entries.get(historyIndex);
        artwork(entry.slot,175,true);
        LinearLayout details=column();panel.addView(details,-1,-2);body=details;
        label(date(entry.date)+"  ·  "+period[entry.slot]+(entry.example?"  ·  Sample":""),14,MUTED,12);
        label(entry.story.thought,31,INK,12);
        LinearLayout actions=row(12);
        flex(actions,type(entry.live==null?weather[entry.slot]:entry.live.weather,14,MUTED,false));
        if(entry.live!=null&&!entry.live.weather.isEmpty())weatherCredit(actions);
        if(!entry.sensitive())icon(actions,"Share earlier thought",Glyph.SHARE,()->share(entry));
        divider(12);headline(entry);
        LinearLayout up=row(0);up.setMinimumHeight(dp(72));
        up.addView(type("Back to today",15,INK,true));
        click(up,()->{if(motion())scroll.smoothScrollTo(0,0);else scroll.scrollTo(0,0);});
        if(direction!=0&&motion()){
            details.setTranslationX(dp(32)*direction);details.setAlpha(.2f);
            details.animate().alpha(1).translationX(0).setDuration(315).setInterpolator(EASE);
        }
        body=main;
    }
    String topic(EditionBook.Entry e){return e.story.topic<0?"Local update":topics[e.story.topic];}
    void headline(EditionBook.Entry entry){
        LinearLayout primary=body;
        body=column();primary.addView(body,-1,-2);
        label("Around you  ·  "+topic(entry)+"  ·  "+(entry.live==null?"Sample":entry.live.publisher),14,MUTED,20);
        LinearLayout link=row(8);link.setMinimumHeight(dp(52));
        TextView title=type(entry.story.headline,19,INK,true);
        title.setPadding(0,0,dp(15),dp(5));flex(link,title);
        link.addView(new Glyph(this,RIGHT,INK,19),dp(20),dp(22));
        click(body,()->{
            if(entry.live!=null&&entry.live.expiresMs<=System.currentTimeMillis()){draw(0);return;}
            article=entry;open(READER);
        });
        body=primary;
    }
    void weatherCredit(LinearLayout row){
        TextView credit=type("Weather by Open-Meteo",13,MUTED,false);
        credit.setGravity(Gravity.CENTER);credit.setMinimumHeight(dp(48));row.addView(credit);
        click(credit,()->new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle("Weather data by Open-Meteo")
                .setMessage("Bengaluru conditions at edition time. Temperatures are rounded and weather codes grouped. Licensed under CC BY 4.0.")
                .setPositiveButton("Open-Meteo",(dialog,index)->openSource("https://open-meteo.com/"))
                .setNeutralButton("CC BY 4.0",(dialog,index)->openSource("https://creativecommons.org/licenses/by/4.0/"))
                .show());
    }
    void openSource(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(ActivityNotFoundException | SecurityException unavailable){toast("No browser available");}
    }
    void share(EditionBook.Entry e){
        if(e.live!=null&&e.live.expiresMs<=System.currentTimeMillis()){
            if(READER.equals(page))back();else draw(0);
            return;
        }
        if(!e.sensitive())ThoughtShare.open(this,e.story.thought,e.slot,dark);
    }
    void read(){
        label(topic(article)+"   /   "+date(article.date),14,MUTED,33);
        rise(label(article.story.headline,32,INK,12),50);
        if(article.live!=null){
            LiveEdition source=article.live;
            String published=Instant.ofEpochMilli(source.publishedMs).atZone(LiveEdition.ZONE)
                    .format(DateTimeFormatter.ofPattern("d MMM, h:mm a 'IST'",Locale.ENGLISH));
            label(source.publisher+"  ·  "+published,14,MUTED,18);
            button("Read full release  ↗",true,30,()->openSource(source.url));
            label("The full article opens on the publisher’s website.",14,MUTED,14);
        }else{
            label("Bengaluru   ·   Fictional sample   ·   1 min read",13,MUTED,16);
            divider(24);
            for(String paragraph:article.story.body.split("\n\n")){
                TextView t=label(paragraph,18,INK,22);
                t.setLineSpacing(0,1.32f);rise(t,100);
            }
        }
        divider(27);
        label("From this edition",14,MUTED,22);
        label(article.story.thought,24,INK,10);
        if(!article.sensitive())button("Share thought",false,24,()->share(article));
    }
    void vote(EditionBook.Entry entry,boolean yes,LinearLayout l){
        if(book.voted(entry))return;
        book.vote(entry,yes);
        if(entry.live!=null)live.updateSummary();
        l.removeViews(0,2);
        TextView receipt=type("   ✓  Feedback saved",14,INK,false);l.addView(receipt,0);
        rise(receipt,0);
    }
    void profile(){
        String name=prefs.getString("name","Guest");
        if("device".equals(session.getString("profile","")))name=prefs.getString("name","My profile");
        center(name,33,INK,42);
        center(live.client.active()?"Bengaluru  ·  Live":"Bengaluru  ·  Sample city",15,MUTED,10);
        artwork(1,130,true);
        option("Edit name","",()->open(NAME));
        option(TOPICS,book.interests().size()+" selected",()->open(TOPICS));
        option(PRIVACY,"",()->open(PRIVACY));
        button("Sign out",false,32,this::signOut);
        center(live.client.active()&&live.client.sync()?"Your topic summary syncs with Statify.":"Your preferences stay on this device.",13,MUTED,16);
    }
    void name(){
        label("What should we call you?",23,INK,28);
        EditText input=new EditText(this);
        input.setTextColor(INK);input.setHintTextColor(MUTED);input.setHint("First name");
        input.setSingleLine();input.setTypeface(regular);input.setTextSize(18);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        input.setText(prefs.getString("name",""));input.setSelection(input.length());
        row(16).addView(input,-1,dp(56));
        button("Save name",true,24,()->{
            String written=input.getText().toString().trim();
            if(written.isEmpty()){input.setError("Enter a name");return;}
            prefs.edit().putString("name",written).apply();back();
        });
    }
    void settings(){
        label("Your experience",23,INK,32);divider(16);
        if(live.client.configured())option(LIVE,live.client.active()?"On":"Off",()->open(LIVE));
        option(LOOK,prefs.contains("dark")?dark?"Dark":"Light":"System",()->open(LOOK));
        option(TOPICS,""+book.interests().size(),()->open(TOPICS));
        option(ALERTS,"",()->open(ALERTS));
        option(PRIVACY,"",()->open(PRIVACY));
        label("Design preview",23,INK,37);divider(16);
        option(DEMO,preview<0?"Local time":period[preview],()->open(DEMO));
        label("Preview editions use fictional Bengaluru stories and sample weather. Statify does not track your location.",15,MUTED,18);
        space();
        center("Statify   /   0.2",13,MUTED,40);
    }
    void appearance(){
        artwork(2,180,false);
        choice("Match device",!prefs.contains("dark"),()->{prefs.edit().remove("dark").apply();draw(0);});
        for(boolean night:new boolean[]{false,true})
            choice(night?"Dark":"Light",prefs.contains("dark")&&dark==night,()->{prefs.edit().putBoolean("dark",night).apply();draw(0);});
        label("Movement",21,INK,32);divider(14);
        option("Animate artwork",prefs.getBoolean("motion",true)?"On":"Off",()->toggle("motion"));
        label("Turning animations off in Android also stops the artwork.",15,MUTED,14);
    }
    void toggle(String key){prefs.edit().putBoolean(key,!prefs.getBoolean(key,true)).apply();draw(0);}
    void privacy(){
        label("Personalisation",22,INK,30);
        label("A heart means more like this. A minus means less. Skipping a story changes nothing.",16,MUTED,10);
        divider(18);
        option("Learn from feedback",prefs.getBoolean("learn",true)?"On":"Off",()->{toggle("learn");live.updateSummary();});
        option("Clear feedback","",()->confirm("Clear feedback?",()->{book.forgetVotes();live.updateSummary();}));
        label("History",22,INK,36);
        label(live.client.active()?"Keep live editions on this device until they expire. Turning history off clears both live and sample archives.":
                "Keep up to seven days of editions on this device. Turning history off removes the archive.",16,MUTED,10);
        divider(18);
        boolean keep=prefs.getBoolean("remember",true);
        option("Keep history",keep?"On":"Off",()->{
            if(keep)confirm("Turn off and clear history?",()->{book.clearHistory();toggle("remember");});
            else toggle("remember");
        });
        if(keep)option("Clear history","",()->confirm("Clear history?",book::clearHistory));
    }
    void confirm(String title,Runnable action){
        new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle(title).setMessage("This can’t be undone.").setNegativeButton("Cancel",null)
                .setPositiveButton("Clear",(d,i)->{action.run();toast("Cleared");}).show();
    }
    void liveSettings(){
        boolean connected=live.client.active();
        label("Bengaluru",31,INK,20);
        label("One local story and a thought at midnight, 6 am, noon and 6 pm IST.",16,MUTED,10);
        label(connected?"Your anonymous account uses Bengaluru. Statify doesn’t track your location.":
                "Connecting sends your city to Statify and creates an anonymous Firebase account. We don’t request GPS access.",15,MUTED,12);
        if(live.busy){
            center("Updating your live settings…",17,MUTED,32);return;
        }
        if(connected&&live.staleDeletion){
            label("Deletion needs a recent sign-in",20,INK,18);
            label("Your account is still connected. Stay signed in while you contact support. Disconnecting would lose access to this account.",15,MUTED,10);
        }
        divider(19);
        option("Sync interests",live.sync?"On":"Off",()->{
            live.sync=!live.sync;
            if(!live.sync)live.style="";
            draw(0);
        });
        if(live.sync){
            option(TOPICS,book.interests().size()+" selected",()->open(TOPICS));
            String selected=live.style.isEmpty()?"Auto":live.style.substring(0,1).toUpperCase(Locale.ROOT)+live.style.substring(1);
            option("Thought style",selected,this::chooseStyle);
        }
        label(live.sync?"Send selected topics, style and topic scores for future editions. Individual votes stay on this device.":
                "Use the city edition. Your interests and feedback stay on this device.",14,MUTED,10);
        option("Edition reminders",live.reminders?"On":"Off",()->{live.reminders=!live.reminders;draw(0);});
        label(live.reminders?"Send a notification token for up to four reminders a day, including midnight.":
                "Read in the app without push notifications.",14,MUTED,10);
        button(connected?"Save live settings":"Connect to Bengaluru",true,22,this::saveLive);
        if(connected){
            testPush();
            button("Disconnect live editions",false,14,()->confirmDisconnect(false));
            button("Delete live account",false,14,this::confirmDelete);
        }
    }

    void chooseStyle(){
        String[] names={"Auto","Reflective","Practical","Motivational"};
        String[] values={"","reflective","practical","motivational"};
        new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle("Thought style")
                .setSingleChoiceItems(names,Arrays.asList(values).indexOf(live.style),(dialog,index)->{
                    live.style=values[index];dialog.dismiss();draw(0);
                }).setNegativeButton("Cancel",null).show();
    }
    void saveLive(){
        if(live.reminders){
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},LIVE_PERMISSION);return;
            }
            if(!EditionMessagingService.permitted(this)){
                denied();startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));return;
            }
        }
        live.save();
    }
    void confirmDisconnect(boolean signOut){
        new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle(signOut?"Sign out and disconnect?":"Disconnect live editions?")
                .setMessage("This stops reminders, clears synced interests and removes live stories from this phone. Your anonymous account cannot be reopened after you disconnect. This does not delete that account.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton(signOut?"Sign out":"Disconnect",(dialog,index)->live.disconnect(signOut)).show();
    }
    void confirmDelete(){
        new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle("Delete your live account?")
                .setMessage("This requests permanent deletion of your anonymous account and its cloud records. Reminders will stop and this phone will clear live editions and votes. Your offline profile and sample editions stay here.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Delete account",(dialog,index)->live.deleteAccount()).show();
    }
    void testPush(){
        if(!live.client.notifications()||!EditionMessagingService.permitted(this)||
                live.current==null||live.current.window!=LiveEdition.now()||
                live.current.expiresMs<=System.currentTimeMillis()||live.busy)return;
        if(LIVE.equals(page)&&!live.reminders)return;
        button("Send test notification",false,14,live::testPush);
        label("One test per edition, only if a reminder hasn’t already been sent.",13,MUTED,10);
    }
    void alerts(){
        label("Four daily editions",26,INK,30);
        label(live.client.active()?"Midnight, 6 am, noon and 6 pm in Bengaluru. Reminders depend on story availability.":
                "Midnight, 6 am, noon and 6 pm in local time. Scheduled push is off in this preview.",16,MUTED,12);
        divider(24);
        option("Android notifications",getSystemService(NotificationManager.class).areNotificationsEnabled()?"Allowed":"Off",
                ()->startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())));
        label("Lock screen preview",21,INK,34);
        label("Your edition is ready",18,INK,18);
        if(!live.client.active())label("Open Statify for a moment to pause.",16,MUTED,5);
        if(live.client.active()){
            option(LIVE,live.client.notifications()?"On":"Off",()->open(LIVE));
            testPush();
        }else button("Send test notification",true,23,this::notifyDemo);
    }
    void demo(){
        label("Choose a time",24,INK,28);divider(15);
        choice(live.client.active()?"Back to live editions":"Use device time",preview<0,()->{preview=-1;sensitive=false;reset(HOME);});
        for(int j=0;j<4;j++){
            int s=j;choice(period[s],preview==s,()->{preview=s;sensitive=false;reset(HOME);});
        }
        label("Tone",21,INK,32);divider(14);
        option(sensitive?"Return to ordinary stories":"Preview a sensitive story","",()->{sensitive=!sensitive;reset(HOME);});
    }
    void notifyDemo(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},1);return;
        }
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("edition","Editions",NotificationManager.IMPORTANCE_DEFAULT));
        if(!nm.areNotificationsEnabled()){denied();return;}
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1,new Notification.Builder(this,"edition").setSmallIcon(R.drawable.butterfly)
            .setContentTitle("Your edition is ready").setContentText("Open Statify for a moment to pause.")
            .setContentIntent(open).setAutoCancel(true).build());
    }
    void denied(){Toast.makeText(this,"Notifications off. You can still read here.",Toast.LENGTH_LONG).show();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        boolean granted=results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED;
        if(code==LIVE_PERMISSION){
            if(granted&&LIVE.equals(page)&&live.reminders)saveLive();
            else {live.reminders=false;denied();draw(0);}
        }else if(code==1){if(granted)notifyDemo();else denied();}
    }
}
