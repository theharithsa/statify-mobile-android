package com.statify.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.net.Uri;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.ViewModelProvider;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static com.statify.app.Edition.*;

/** One native edition per local slot for the signed-in reader's confirmed city. */
public class MainActivity extends Surface {
    static final String WELCOME="Welcome", CITY="Your city", TOPICS="Interests", INTRO="Your day",
            HOME="Today", PROFILE="Profile", OPTIONS="Settings", READER="Around you", REPORT="Report an edition",
            SAVED="Saved thoughts", LINE="Private line", LOOK="Appearance", PRIVACY="Privacy & history", ALERTS="Notifications", CUSTOM="Personalisation";
    static final String POLICY="https://theharithsa.github.io/statify/docs/privacy.html";
    final Handler clock=new Handler(Looper.getMainLooper());
    final Runnable tick=()->{if(HOME.equals(this.page))draw(0);schedule();};
    final ArrayList<String> stack=new ArrayList<>();
    LiveState live;
    EditionBook book;
    PauseBook pauses;
    EditionBook.Entry article;
    Set<String> selection;
    String page;
    int historyIndex,homeOffset,readerOffset;
    long shownWindow;
    CityLocator locator;
    boolean locatedOnce;
    final ActivityResultLauncher<String> locationRequest=registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),granted->{
                if(granted)locate(false);
                else{live.automatic=false;live.message="Location is off. Search for your city below.";draw(0);}
            });
    final ActivityResultLauncher<String> alertRequest=registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),granted->{
                if(!granted){
                    live.reminders=false;live.message="Notifications are off. You can still read each edition.";
                    draw(0);
                }else save();
            });

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        live=new ViewModelProvider(this).get(LiveState.class);
        live.bind(LiveClient.get(this));
        prefs=live.prefs;
        book=new EditionBook(prefs);
        pauses=new PauseBook(prefs);
        selection=live.selected;
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){back();}
        });
        boolean active=live.client.active();
        if(saved!=null && active && live.client.uid().equals(saved.getString("owner"))){
            ArrayList<String> pages=saved.getStringArrayList("pages");
            if(pages!=null)stack.addAll(pages);
            if(live.reportTarget==null)stack.remove(REPORT);
            if(live.writing==null)stack.remove(LINE);
            if(live.chosen==null&&stack.contains(CITY)){stack.clear();stack.add(CITY);}
            homeOffset=saved.getInt("offset");historyIndex=saved.getInt("history");
            readerOffset=saved.getInt("readerOffset");
            if(saved.containsKey("article")){
                LiveEdition old=LiveEdition.cached(prefs,saved.getLong("article"));
                if(old==null)stack.remove(READER);
                else article=new EditionBook.Entry(old);
            }
        }
        if(stack.isEmpty())stack.add(active&&City.restore(prefs)!=null?HOME:WELCOME);
        draw(0);
        if(saved==null)addContentView(new Splash(this),new ViewGroup.LayoutParams(-1,-1));
        if(active && WELCOME.equals(page) && !live.busy)live.loadProfile();
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        if(!live.client.active()||!intent.hasExtra("editionId")||City.restore(prefs)==null||live.busy||LINE.equals(page))return;
        setIntent(intent);live.refresh();reset(HOME);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putString("owner",live.client.uid());
        out.putStringArrayList("pages",new ArrayList<>(stack));
        out.putInt("offset",HOME.equals(page)?scroll.getScrollY():homeOffset);
        out.putInt("readerOffset",READER.equals(page)?scroll.getScrollY():readerOffset);
        out.putInt("history",historyIndex);
        if(article!=null&&stack.contains(READER))out.putLong("article",article.window);
    }
    ZoneId zone(){
        City current=City.restore(prefs);
        return current==null?ZoneId.systemDefault():ZoneId.of(current.zone);
    }
    long currentWindow(){return LiveEdition.now(zone());}
    @Override protected void onStart(){
        super.onStart();live.listen(this::liveChanged);
        if(live.client.active())live.client.flush();
        if(HOME.equals(page))live.returning();
        if(HOME.equals(page)&&prefs.getBoolean("automatic",false)&&permitted()&&!locatedOnce)locate(true);
    }
    @Override protected void onStop(){
        live.listen(null);cancelLocation();locatedOnce=false;super.onStop();
    }
    void liveChanged(){
        if(isFinishing()||isDestroyed())return;
        LiveState.Destination target=live.destination;live.destination=null;
        if(target!=null){
            switch(target){
                case HOME:reset(HOME);schedule();return;
                case WELCOME:reset(WELCOME);return;
                case CITY:reset(CITY);return;
                case TOPICS:open(TOPICS);return;
                case REVIEW:stack.add(CITY);draw(1);return;
                case SETUP:open(INTRO);return;
            }
        }
        // Never replace private writing because a story arrived in the background.
        if(LINE.equals(page))return;
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        if(READER.equals(page))readerOffset=scroll.getScrollY();
        draw(0);
    }
    void schedule(){
        clock.removeCallbacks(tick);
        ZonedDateTime now=ZonedDateTime.now(zone());
        ZonedDateTime next=Edition.nextAt(now);
        long delay=Duration.between(now,next).toMillis();
        EditionThought shown=live.current!=null?live.current:live.reflection;
        if(HOME.equals(page)&&shown!=null)delay=Math.min(delay,shown.expiresMs-now.toInstant().toEpochMilli());
        clock.postDelayed(tick,Math.max(100,delay+100));
    }
    @Override protected void onResume(){
        super.onResume();
        if(READER.equals(page)&&article!=null&&article.live.expiresMs<=System.currentTimeMillis())back();
        if(ALERTS.equals(page)||(HOME.equals(page)&&
                (shownWindow!=currentWindow()||live.needsRefresh(currentWindow()))))draw(0);
        schedule();
    }
    @Override protected void onPause(){clock.removeCallbacks(tick);super.onPause();}
    void open(String target){
        if(live.busy)return;
        live.message="";
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        if(READER.equals(page))readerOffset=scroll.getScrollY();
        if(READER.equals(target))readerOffset=0;
        if(CITY.equals(target)||CUSTOM.equals(target)||ALERTS.equals(target))live.restore();
        stack.add(target);draw(1);
    }
    void reset(String target){
        cancelLocation();
        stack.clear();stack.add(target);homeOffset=readerOffset=historyIndex=0;article=null;draw(1);
    }
    void back(){
        if(live.busy)return;
        if(stack.size()<2){finish();return;}
        if(CITY.equals(page))cancelLocation();
        if(REPORT.equals(page))live.chooseReport(null);
        boolean closingLine=LINE.equals(page);
        if(closingLine){live.writing=null;live.draft=null;}
        live.message="";
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(stage.getWindowToken(),0);
        stack.remove(stack.size()-1);draw(closingLine?0:-1);
    }
    void draw(int direction){
        page=stack.get(stack.size()-1);
        if(LINE.equals(page))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        begin();
        if(!HOME.equals(page)&&!WELCOME.equals(page)){
            LinearLayout bar=pinHeader(page,stack.size()>1?this::back:null);
            if(City.restore(prefs)==null){
                if(stack.size()==1){
                    TextView out=type("Sign out",15,INK,true);out.setGravity(Gravity.CENTER);
                    bar.addView(out,dp(85),dp(48));click(out,()->live.end(this,false));
                }else bar.addView(type(TOPICS.equals(page)?"2 / 3":"3 / 3",14,MUTED,false));
            }
        }
        if(!live.message.isEmpty()&&!WELCOME.equals(page))label(live.message,15,MUTED,16);
        if(live.busy&&!WELCOME.equals(page)&&!HOME.equals(page)){
            space();artwork(1,120,true);center("One moment…",18,MUTED,12);space();
        }else switch(page){
            case WELCOME:welcome();break;
            case CITY:city();break;
            case TOPICS:interests();break;
            case INTRO:intro();break;
            case HOME:home();break;
            case READER:read();break;
            case REPORT:report();break;
            case PROFILE:profile();break;
            case SAVED:savedThoughts();break;
            case LINE:writeLine();break;
            case OPTIONS:settings();break;
            case LOOK:appearance();break;
            case PRIVACY:privacy();break;
            case ALERTS:alerts();break;
            case CUSTOM:personalisation();break;
            default:throw new IllegalStateException(page);
        }
        mount(direction,HOME.equals(page)?homeOffset:READER.equals(page)?readerOffset:0);
        if(!LINE.equals(page))getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(HOME.equals(page)&&getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
            schedule();
    }
    void welcome(){
        mark(row(22),33);
        space();artwork(1,Math.max(200,Math.min(310,height()/3)),false);space();
        rise(label("A moment\njust for you.",44,INK,12),50);
        label("A thought each morning and evening, with one local story when it’s ready.",18,MUTED,14);
        space();
        if(!live.message.isEmpty())label(live.message,15,MUTED,14);
        if(live.busy)center("Signing in…",17,MUTED,24);
        else if(live.client.active()){
            button("Retry",true,18,live::loadProfile);
            button("Sign out",false,10,()->live.end(this,false));
            option("Delete account","",()->confirmAccount(true));
        }else{
            // Google's pre-approved Android pill artwork, unchanged and aspect-preserving.
            ImageView google=new ImageView(this);
            google.setImageResource(dark?R.drawable.google_dark:R.drawable.google_light);
            google.setContentDescription("Sign in with Google");
            google.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));
            lp.setMargins(dp(24),dp(32),dp(24),0);body.addView(google,lp);
            click(google,()->live.signIn(this));
        }
        TextView policy=center("Privacy & account deletion",14,MUTED,18);
        policy.setMinimumHeight(dp(52));click(policy,()->openSource(POLICY));
    }
    boolean permitted(){return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    void cancelLocation(){
        if(locator!=null){locator.cancel();locator=null;}
        live.locating=false;
    }
    void locate(boolean automatic){
        if(!permitted()){if(!automatic)locationRequest.launch(Manifest.permission.ACCESS_COARSE_LOCATION);return;}
        cancelLocation();
        locatedOnce=true;
        if(!automatic){live.locating=true;live.message="";draw(0);}
        locator=CityLocator.start(this,(name,country)->{
            locator=null;live.locating=false;
            if(!live.client.active()||live.busy)return;
            if(automatic){
                City current=City.restore(prefs);
                if(!HOME.equals(page)||current==null||!prefs.getBoolean("automatic",false)||
                        name.isEmpty()||current.matches(name,country))return;
                live.search(name,country,true);
            }else if(CITY.equals(page)){
                if(name.isEmpty()){live.message="Couldn’t find your city. Search by name below.";draw(0);}
                else{live.automatic=true;live.search(name,country,false);}
            }
        });
    }
    void city(){
        rise(label("Where are you?",34,INK,24),25);
        label("Choose a city for local news and weather. Statify receives a city name and country. Your coordinates stay on this device.",16,MUTED,14);
        button(live.locating?"Finding your city…":"Use approximate location",true,24,()->locate(false)).setEnabled(!live.locating);
        label("Statify finds a nearby city on this device. It checks again when you open the app and switches automatically for a clear match. Choose manually to stop.",14,MUTED,10);
        if(live.locating)return;
        if(prefs.getBoolean("automatic",false))option("Keep this city manually",prefs.getString("city",""),()->{
            prefs.edit().putBoolean("automatic",false).apply();live.automatic=false;back();
        });
        divider(22);
        label("Or choose a city manually",19,INK,20);
        EditText input=new EditText(this);
        input.setSingleLine();input.setTextSize(17);input.setTextColor(INK);input.setHintTextColor(MUTED);
        input.setHint("City name");input.setText(live.query);input.setTypeface(regular);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        LinearLayout line=row(10);flex(line,input);
        Runnable search=()->{
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
            live.automatic=false;
            live.search(input.getText().toString().trim(),"",false);
        };
        input.setOnEditorActionListener((v,action,event)->{
            if(action!=EditorInfo.IME_ACTION_SEARCH)return false;
            search.run();return true;
        });
        TextView go=type("Search",16,INK,true);line.addView(go,dp(75),dp(52));go.setGravity(Gravity.CENTER);click(go,search);
        for(City city:live.results){
            option(city.display(),city.zone.replace('_',' '),()->{
                live.chosen=city;
                open(City.restore(prefs)==null?TOPICS:INTRO);
            });
        }
        space();
        TextView credit=center("City data by GeoNames · CC BY 4.0",13,MUTED,24);
        click(credit,()->openSource("https://www.geonames.org/"));
        if(City.restore(prefs)==null)option("Delete account","",()->confirmAccount(true));
    }
    void interests(){
        boolean editing=City.restore(prefs)!=null;
        center("What moves you?",32,INK,34);
        center("Choose interests to sync to your account, or keep a city edition without a topic profile.",16,MUTED,10);
        space();
        TopicCloud cloud=new TopicCloud(this);
        cloud.setPadding(dp(12),dp(22),dp(12),dp(16));
        body.addView(cloud,-1,-2);
        space();
        TextView count=center("",14,MUTED,10);
        TextView next=button(editing?"Use these interests":"Continue with my interests",true,12,()->{
            if(selection.isEmpty())return;
            live.sync=true;
            if(editing)back();else open(INTRO);
        });
        if(!editing)button("Use city edition only",false,10,()->{
            selection.clear();live.sync=false;live.style="";live.learning=false;open(INTRO);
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
    String date(LocalDate date){return date.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.ENGLISH));}
    void home(){
        body.setPadding(0,0,0,0);
        LinearLayout root=body;
        final LinearLayout today=column();
        root.addView(today,-1,-2);
        body=today;
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int viewport=b-t-v.getPaddingTop();
            if(today.getMinimumHeight()!=viewport)today.setMinimumHeight(viewport);
        });
        shownWindow=currentWindow();
        City confirmed=City.restore(prefs);
        if(confirmed==null)return;
        LiveEdition remote=live.get(shownWindow);
        EditionBook.Entry entry=remote==null?null:new EditionBook.Entry(remote);
        int s=Math.floorMod(shownWindow,4);
        LinearLayout top=pinHeader(null,null);
        icon(top,"Profile",Glyph.USER,()->open(PROFILE));icon(top,"Settings",Glyph.SETTINGS,()->open(OPTIONS));
        LinearLayout local=row(10);
        LocalDate recorded=LocalDate.ofEpochDay(Math.floorDiv(shownWindow,4));
        flex(local,type(confirmed.city+"  ·  "+date(recorded),14,MUTED,false));
        click(local,()->open(CITY));
        String conditions=remote==null?"":remote.weather;
        if(!conditions.isEmpty()){
            boolean clear=conditions.endsWith("Clear");
            local.addView(new Glyph(this,clear?(s==0||s==3?Glyph.MOON:Glyph.SUN):Glyph.CLOUD,INK,18),dp(24),dp(24));
            local.addView(type(" "+conditions,14,INK,false));
        }
        artwork(s,Math.min(255,Math.max(173,height()/3-45)),false);
        label(period[s]+" edition",14,MUTED,8);
        EditionThought shown=remote!=null?remote:live.reflection;
        String thought=shown==null?ThoughtLibrary.forWindow(this,shownWindow,live.client.thoughtStyle()):shown.thought;
        TextView quote=label(thought,34,INK,10);rise(quote,65);
        todayActions(shown,thought,quote);
        if(entry!=null){
            divider(entry.sensitive()?28:13);
            headline(entry);
            if(live.failed){
                TextView cached=label("Saved copy  ·  Tap to retry",14,MUTED,12);
                cached.setMinHeight(dp(48));click(cached,live::retry);
            }
        }
        LinearLayout end=row(21);flex(end,type("Next edition at "+(s==1?"6 pm":"6 am"),14,MUTED,false));
        for(int n=1;n<=3;n+=2){
            View dash=new View(this);dash.setBackground(capsule(n==s?INK:SOFT,0));
            LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(dp(n==s?22:9),dp(4));bar.leftMargin=dp(4);end.addView(dash,bar);
        }
        if(reportable(shown)){
            LinearLayout attribution=row(0);
            TextView report=type("Report",13,MUTED,false);
            report.setContentDescription("Report a story or thought");
            report.setGravity(Gravity.CENTER_VERTICAL);report.setMinHeight(dp(48));report.setMinWidth(dp(58));
            attribution.addView(report);click(report,()->openReport(shown));
            flex(attribution,new View(this));
            if(remote!=null&&!remote.weather.isEmpty())weatherCredit(attribution);
        }
        space();
        List<EditionBook.Entry> past=LiveEdition.earlier(prefs,shownWindow);
        if(past.isEmpty()){body=root;return;}

        LinearLayout panel=column();panel.setBackgroundColor(GRAY);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(panel.getMinimumHeight()!=b-t)panel.setMinimumHeight(b-t);
        });
        LinearLayout more=row(0);more.setGravity(Gravity.CENTER);more.setMinimumHeight(dp(72));
        more.addView(type("Earlier editions  ",14,MUTED,true));
        more.addView(new Glyph(this,DOWN,MUTED,16),dp(20),dp(22));
        ScrollView host=scroll;
        click(more,()->{
            int anchor=panel.getTop()+host.getPaddingTop();
            if(motion())host.smoothScrollTo(0,anchor);else host.scrollTo(0,anchor);
        });
        body=root;
        root.addView(panel,-1,-2);
        historyIndex=Math.min(historyIndex,past.size()-1);
        history(panel,past,0);
    }
    boolean reportable(EditionThought shown){
        return shown!=null&&(shown instanceof LiveEdition||!shown.thoughtId.isEmpty());
    }
    void todayActions(EditionThought shown,String text,TextView quote){
        if(shown!=null&&shown.eligible())quote.post(()->{
            if(quote.isShown()&&HOME.equals(page)&&quote.getGlobalVisibleRect(new android.graphics.Rect()))
                live.client.event(shown.id,"shown");
        });
        String edition=LocalDate.ofEpochDay(Math.floorDiv(shownWindow,4))+"-"+Math.floorMod(shownWindow,4);
        PauseBook.Item local=pauses.item(edition,shown==null?"":shown.thoughtId,text);
        PauseBook.Item item=live.client.history.enabled()&&local.thoughtId.equals(live.syncedSaves.get(edition))
                ? local.bookmark(true) : local;
        LinearLayout actions=row(4);actions.setPadding(dp(12),dp(6),dp(12),0);
        if(reportable(shown)&&!shown.sensitive){
            if(!book.voted(shown)){
                icon(actions,"Helpful",Glyph.HEART,()->vote(shown,true,actions));
                icon(actions,"Less like this",Glyph.LESS,()->vote(shown,false,actions));
            }else savedVote(actions);
        }
        flex(actions,new View(this));
        pauseControls(actions,item,shown!=null&&shown.eligible());
        if(shown!=null&&!shown.sensitive)icon(actions,"Share thought",Glyph.SHARE,()->{
            if(live.needsRefresh(currentWindow())){draw(0);return;}
            ThoughtShare.open(this,text,shown.slot,dark,shown.eligible()?shown.id:null);
        });
    }
    void savedVote(LinearLayout row){
        TextView receipt=type("  ✓  Rated",13,MUTED,false);
        receipt.setContentDescription("Feedback saved");
        row.addView(receipt,0);
    }
    void pauseControls(LinearLayout row,PauseBook.Item item,boolean training){
        icon(row,item.line.isEmpty()?"Write a line":"Edit private line",Glyph.WRITE,()->{
            live.writing=item;live.draft=null;open(LINE);
        });
        Glyph mark=icon(row,item.saved?"Remove saved thought":"Save thought",Glyph.SAVE,()->{
            boolean save=!item.saved;
            pauses.store(item.bookmark(save));
            if(item.issued()){
                if(!save)live.syncedSaves.remove(item.edition);
                live.client.remember(item.edition,save?"save":"unsave");
            }
            if(save&&training)live.client.event(item.edition,"thought_saved");
            toast(save?"Thought saved":"Removed from saved thoughts");
            liveChanged();
        });
        if(item.saved)mark.p.setStyle(android.graphics.Paint.Style.FILL_AND_STROKE);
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
        label(date(entry.date)+"  ·  "+period[entry.slot],14,MUTED,12);
        label(entry.story.thought,31,INK,12);
        LinearLayout actions=row(12);
        flex(actions,type(entry.live.weather,14,MUTED,false));
        if(!entry.live.weather.isEmpty())weatherCredit(actions);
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
    String topic(EditionBook.Entry e){return e.live.general?"Other local news":topics[e.story.topic];}
    void storyCredit(EditionBook.Entry entry,String detail,boolean reader){
        LiveEdition source=entry.live;
        int gap=reader?16:20;
        String credit=topic(entry)+"  ·  "+detail;
        if(source.storyCity!=null){
            label(source.storyCity+"  ·  about "+source.distanceKm+" km away",14,MUTED,gap);
            label(credit,14,MUTED,4);
        }else{
            String area=source.regional?"Regional  ·  ":reader?"":"Around you  ·  ";
            label(area+credit,14,MUTED,gap);
        }
    }
    void headline(EditionBook.Entry entry){
        LinearLayout primary=body;
        body=column();primary.addView(body,-1,-2);
        storyCredit(entry,entry.live.publisher,false);
        LinearLayout link=row(8);link.setMinimumHeight(dp(52));
        TextView title=type(entry.story.headline,19,INK,true);
        title.setPadding(0,0,dp(15),dp(5));flex(link,title);
        link.addView(new Glyph(this,RIGHT,INK,19),dp(20),dp(22));
        click(body,()->{
            if(entry.live.expiresMs<=System.currentTimeMillis()){draw(0);return;}
            if(entry.live.eligible())live.client.event(entry.live.id,"article_opened");
            article=entry;open(READER);
        });
        body=primary;
    }
    void weatherCredit(LinearLayout row){
        TextView credit=type("Weather by Open-Meteo",13,MUTED,false);
        credit.setGravity(Gravity.CENTER);credit.setMinimumHeight(dp(48));row.addView(credit);
        click(credit,()->new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle("Weather data by Open-Meteo")
                .setMessage("Local conditions at edition time. Temperatures are rounded and weather codes grouped. Licensed under CC BY 4.0.")
                .setPositiveButton("Open-Meteo",(dialog,index)->openSource("https://open-meteo.com/"))
                .setNeutralButton("CC BY 4.0",(dialog,index)->openSource("https://creativecommons.org/licenses/by/4.0/"))
                .show());
    }
    void openSource(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(ActivityNotFoundException | SecurityException unavailable){toast("No browser available");}
    }
    void share(EditionBook.Entry e){
        if(e.live.expiresMs<=System.currentTimeMillis()){
            if(READER.equals(page))back();else draw(0);
            return;
        }
        if(!e.sensitive())ThoughtShare.open(this,e.story.thought,e.slot,dark,e.live.eligible()?e.live.id:null);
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
    void chooseStyle(){
        String[] names={"Auto","Reflective","Practical","Motivational"};
        String[] values={"","reflective","practical","motivational"};
        new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle("Thought style")
                .setSingleChoiceItems(names,Arrays.asList(values).indexOf(live.style),(dialog,index)->{
                    live.style=values[index];dialog.dismiss();draw(0);
                }).setNegativeButton("Cancel",null).show();
    }
    void intro(){
        if(live.chosen==null){button("Choose a city",true,20,this::back);return;}
        artwork(2,120,true);
        label("Your day in "+live.chosen.city,31,INK,10);
        label("6 am and 6 pm. Each edition follows "+live.chosen.zone.replace('_',' ')+" time.",16,MUTED,14);
        divider(20);
        if(live.sync)option("Thought style",styleLabel(),this::chooseStyle);
        option("Learn from my activity",live.learning?"On":"Off",()->{live.learning=!live.learning;draw(0);});
        learningCopy();
        if(City.restore(prefs)==null)
            label("Cloud history starts off. Choose it later in Privacy & history. Private lines stay on this phone.",14,MUTED,12);
        reminders();
        space();
        button("See my edition",true,20,this::save);
    }
    String styleLabel(){
        return live.style.isEmpty()?"Auto":live.style.substring(0,1).toUpperCase(Locale.ROOT)+live.style.substring(1);
    }
    void reminders(){
        option("Edition reminders",live.reminders?"On":"Off",()->{live.reminders=!live.reminders;draw(0);});
        label(live.reminders?"Up to two reminders at 6 am and 6 pm. A thought may appear on your lock screen. Sensitive editions use a neutral alert. This sends a device token to Statify.":
                "Read in the app without push notifications.",14,MUTED,10);
    }
    void save(){
        if(live.reminders&&!EditionMessagingService.permitted(this)){
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
                alertRequest.launch(Manifest.permission.POST_NOTIFICATIONS);return;
            }
            systemNotifications();
            return;
        }
        live.save();
    }
    void learningCopy(){
        label("Use eligible edition views, reads, ratings and saved thoughts to personalise your account. " +
                "Off by default. Turn it off to stop updates and remove learned preferences.",14,MUTED,10);
    }
    void personalisation(){
        label("What matters to you",29,INK,26);
        option("Sync interests",live.sync?"On":"Off",()->{
            live.sync=!live.sync;
            if(!live.sync){live.style="";selection.clear();}
            if(live.sync&&selection.isEmpty())open(TOPICS);else draw(0);
        });
        if(live.sync){
            option(TOPICS,selection.size()+" selected",()->open(TOPICS));
            option("Thought style",styleLabel(),this::chooseStyle);
        }
        label(live.sync?"Your selected topics and writing style are saved in your account.":
                "No topic list or writing style is synced.",14,MUTED,8);
        button("Save preferences",true,20,()->{
            if(live.sync&&selection.isEmpty()){open(TOPICS);return;}
            live.save();
        });
        divider(25);
        option("Learn from my activity",live.client.learning()?"On":"Off",()->live.changeLearning(!live.client.learning()));
        learningCopy();
        if(prefs.getBoolean("withdrawing",false))button("Retry removing learned preferences",false,15,()->live.changeLearning(false));
    }
    void savedThoughts(){
        Map<String,PauseBook.Item> items=new TreeMap<>(Comparator.reverseOrder());
        if(live.client.history.enabled()){
            for(Map.Entry<String,String> remote:live.syncedSaves.entrySet()){
                String text=ThoughtLibrary.text(this,remote.getValue());
                if(text==null)continue;
                PauseBook.Item item=pauses.item(remote.getKey(),remote.getValue(),text).bookmark(true);
                items.put(item.key(),item);
            }
        }
        for(PauseBook.Item item:pauses.items())items.put(item.key(),item);
        if(items.isEmpty()){
            space();artwork(1,170,true);
            center("A place to return to",25,INK,14);
            center("Tap the bookmark or write a private line on Today. Your saved thoughts will appear here.",16,MUTED,12);
            space();
        }else{
            label(live.client.history.enabled()?"On this phone and the last 31 days of cloud saves. Private lines stay here."
                    :"Saved on this phone. Private lines appear only when you open them.",14,MUTED,18);
            int count=0;
            for(PauseBook.Item item:items.values()){
                if(++count>savedLimit){
                    button("Show earlier thoughts",false,16,()->{savedLimit+=20;draw(0);});
                    break;
                }
                divider(20);
                label(item.edition.substring(0,10)+"  ·  "+period[Integer.parseInt(item.edition.substring(11))],14,MUTED,19);
                label(item.text,22,INK,8);
                LinearLayout actions=row(4);
                flex(actions,type(item.line.isEmpty()?"":"Private line",14,MUTED,false));
                pauseControls(actions,item,false);
            }
        }
        if(live.listFailed)label("Your cloud saves couldn’t load. Reopen Saved thoughts when connected.",14,MUTED,14);
        if(live.client.history.next()!=null)
            label("Your changes are on this phone. Open the app when connected to retry syncing.",14,MUTED,14);
    }
    private int savedLimit=20;
    void writeLine(){
        PauseBook.Item item=live.writing;
        label(item.text,25,INK,24);
        label("Only on this phone. Signing out, deleting device saves or removing Statify erases your line.",14,MUTED,14);
        if(live.client.history.enabled()&&item.issued())
            label("Cloud history records that you wrote. The words stay here.",14,MUTED,10);
        EditText line=new EditText(this);
        line.setHint("One line for yourself");line.setTextColor(INK);line.setHintTextColor(MUTED);
        line.setBackgroundColor(GRAY);line.setPadding(dp(16),dp(14),dp(16),dp(14));
        line.setTextSize(17);line.setTypeface(regular);line.setMinLines(3);line.setMaxLines(7);
        line.setGravity(Gravity.TOP|Gravity.START);
        line.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        line.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(Build.VERSION.SDK_INT>=30)line.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        line.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        line.setSaveEnabled(false);
        line.setFilters(new InputFilter[]{new InputFilter.LengthFilter(240)});
        line.setText(live.draft==null?item.line:live.draft);
        line.setSelection(line.length());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(dp(24),dp(20),dp(24),0);body.addView(line,lp);
        TextView count=label(getString(R.string.line_count,line.length()),13,MUTED,8);
        TextView save=button("Save line",true,20,()->{
            PauseBook.Item updated=item.write(line.getText().toString());
            if(updated.line.isEmpty())return;
            pauses.store(updated);
            if(item.issued()&&item.line.isEmpty())live.client.remember(item.edition,"wrote");
            back();
        });
        Runnable update=()->{
            boolean ready=!PauseBook.clean(line.getText().toString()).isEmpty();
            save.setEnabled(ready);save.setAlpha(ready?1f:.4f);
            count.setText(getString(R.string.line_count,line.length()));
        };
        line.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            public void onTextChanged(CharSequence text,int start,int before,int count){}
            public void afterTextChanged(Editable text){live.draft=text.toString();update.run();}
        });
        update.run();
        line.setOnEditorActionListener((v,action,event)->action==EditorInfo.IME_ACTION_DONE&&save.isEnabled()&&save.performClick());
        if(!item.line.isEmpty())option("Delete line","",()->confirmRemoval("Delete your private line?",
                "This permanently removes the line on this phone. Your bookmark is unchanged.",()->{
                    pauses.store(item.write(""));
                    if(item.issued())live.client.remember(item.edition,"eraseLine");
                    back();
                }));
    }
    void confirmRemoval(String title,String explanation,Runnable confirmed){
        String owner=live.client.uid();
        new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(title).setMessage(explanation).setNegativeButton("Cancel",null)
                .setPositiveButton("Delete",(dialog,index)->{
                    if(live.client.active()&&owner.equals(live.client.uid()))confirmed.run();
                }).show();
    }
    void profile(){
        center(live.client.name(),32,INK,42);
        City current=City.restore(prefs);
        center(current==null?"":current.display(),16,MUTED,12);
        artwork(1,144,true);
        option(CITY,prefs.getBoolean("automatic",false)?"Automatic":"Manual",()->open(CITY));
        option(SAVED,"",()->{
            open(SAVED);
            if(live.client.history.enabled())live.refreshBookmarks();
        });
        option(CUSTOM,live.client.learning()?"Learning":"",()->open(CUSTOM));
        button("Sign out",false,24,()->confirmAccount(false));
        center("Signing out erases device saves, private lines and local history. Reminders stop on this device.",14,MUTED,16);
        option("Delete account","",()->confirmAccount(true));
    }
    void confirmAccount(boolean delete){
        new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle(delete?"Delete your Statify account?":"Sign out of Statify?")
                .setMessage(delete?"Choose the same Google account again to confirm. Your Statify data, preferences and history will be removed. This cannot be undone.":
                        "This erases your private lines, saved thoughts and recent editions on this device. Reminders stop. Your cloud history is unchanged.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton(delete?"Verify and delete":"Sign out",(dialog,index)->live.end(this,delete)).show();
    }
    void settings(){
        label("Your experience",23,INK,32);divider(16);
        option(CITY,prefs.getString("city",""),()->open(CITY));
        option(CUSTOM,"",()->open(CUSTOM));
        option(LOOK,prefs.contains("dark")?dark?"Dark":"Light":"System",()->open(LOOK));
        option(ALERTS,live.client.notifications()?"On":"Off",()->open(ALERTS));
        option(PRIVACY,"",()->open(PRIVACY));
        option("Privacy & account deletion","",()->openSource(POLICY));
        EditionThought shown=live.current!=null?live.current:live.reflection;
        if(reportable(shown))option("Report a story or thought","",()->openReport(shown));
        if(live.failed||live.current==null)option("Refresh edition","",()->{live.refresh();reset(HOME);});
        option("Contact Statify","",()->openSource(POLICY+"#contact"));
        option("News by The GDELT Project","",()->openSource("https://www.gdeltproject.org/"));
        option("City data by GeoNames · CC BY 4.0","",()->openSource("https://www.geonames.org/"));
        option("Creative Commons Attribution 4.0","",()->openSource("https://creativecommons.org/licenses/by/4.0/"));
        space();
        center("Statify   /   "+BuildConfig.VERSION_NAME,13,MUTED,40);
    }
    void privacy(){
        PauseHistory history=live.client.history;
        if(!history.removal().isEmpty()){
            label("Sync is paused. Reconnect to finish removing your cloud history.",15,MUTED,14);
            button("Retry removing cloud history",false,12,()->live.history(history.removal()));
        }else{
            option("Cloud history",history.enabled()?"On":"Off",()->{
                if(history.enabled())confirmRemoval("Turn off and delete cloud history?",
                        "This deletes your synced pauses and bookmarks. Your device saves and learning settings stay unchanged.",
                        ()->live.history("disable"));
                else live.history("enable");
            });
            if(history.enabled())option("Clear cloud history","",()->confirmRemoval("Clear cloud history?",
                    "This deletes your synced pauses and bookmarks. New pauses can still sync. Your device saves are unchanged.",
                    ()->live.history("clear")));
        }
        label("Optional. For up to a year, store edition and thought IDs, reactions, saves and whether you wrote. Your words stay on this phone. This is separate from learning.",14,MUTED,12);
        divider(20);
        option("Delete device saves","",()->confirmRemoval("Delete device saves?",
                "This permanently removes bookmarks and private lines on this phone. Synced bookmarks may still appear from your cloud history.",()->{
                    pauses.clear();liveChanged();toast("Device saves deleted");
                }));
        label("Bookmarks and private lines stay on this phone until removed or signed out.",14,MUTED,10);
        divider(20);
        boolean keep=prefs.getBoolean("remember",true);
        option("Remember editions",keep?"On":"Off",()->{
            if(keep)book.clearHistory();
            toggle("remember");
        });
        label("Keep earlier editions on this device until they expire. Turning this off clears the local archive.",15,MUTED,10);
        if(keep)option("Clear history","",()->{
            book.clearHistory();toast("History cleared");
        });
        option("Learn from my activity",live.client.learning()?"On":"Off",()->live.changeLearning(!live.client.learning()));
        learningCopy();
        option("Privacy & account deletion","",()->openSource(POLICY));
        option("Delete account","",()->confirmAccount(true));
    }
    void alerts(){
        label("Two daily editions",26,INK,28);
        label("6 am and 6 pm in "+prefs.getString("city","your city")+
                ". You’ll receive a reminder only when an edition is ready.",16,MUTED,12);
        divider(20);
        reminders();
        option("Android notifications",EditionMessagingService.permitted(this)?"Allowed":"Off",this::systemNotifications);
        button("Save reminders",true,24,this::save);
        if((live.current!=null||reportable(live.reflection))&&live.client.notifications()&&live.reminders&&EditionMessagingService.permitted(this)){
            button("Send test notification",false,14,live::testPush);
            label("One test per edition, only if a reminder hasn’t been sent.",14,MUTED,12);
        }
    }
    void systemNotifications(){
        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
    }
    void openReport(EditionThought source){
        live.chooseReport(source);
        open(REPORT);
    }
    void report(){
        EditionThought target=live.reportTarget;
        if(live.reported){
            space();artwork(1,140,true);center("Report received",27,INK,26);
            center("Thank you for helping us review this edition.",16,MUTED,12);
            space();button("Done",true,24,this::back);return;
        }
        if(target==null||target.expiresMs<=System.currentTimeMillis()){
            label("No edition available",26,INK,28);
            label("Reports are available for 24 hours after an edition is created. You can also open a recent edition in History and report it there.",16,MUTED,16);
            button("Go back",false,24,this::back);return;
        }
        label("What went wrong?",30,INK,26);
        label("Report this edition or thought. We’ll send the edition ID and your reason for review. You can report an edition for 24 hours after it’s created.",16,MUTED,16);
        label(target instanceof LiveEdition?((LiveEdition)target).story.headline:target.thought,18,INK,24);
        divider(26);
        String[] labels={"Harmful or inappropriate","Incorrect or misleading","Something else"};
        String[] reasons={"harmful","incorrect","other"};
        for(int i=0;i<labels.length;i++){
            String reason=reasons[i];
            choice(labels[i],reason.equals(live.reportReason),()->{live.reportReason=reason;live.message="";draw(0);});
        }
        space();
        TextView send=button("Send report",true,24,live::report);
        send.setEnabled(!live.reportReason.isEmpty());send.setAlpha(send.isEnabled()?1f:.35f);
    }
    void read(){
        LiveEdition source=article.live;
        storyCredit(article,date(article.date),true);
        TextView headline=label(article.story.headline,30,INK,12);
        androidx.core.view.ViewCompat.setAccessibilityHeading(headline,true);
        headline.setLineSpacing(0,1.07f);
        rise(headline,40);
        String published=Instant.ofEpochMilli(source.publishedMs).atZone(source.zone)
                .format(DateTimeFormatter.ofPattern("d MMM, h:mm a z",Locale.ENGLISH));
        TextView byline=label(source.publisher+"  ·  "+published,14,MUTED,16);
        byline.setLineSpacing(0,1.2f);
        divider(21);
        LinearLayout copy=column();
        body.addView(copy,-1,-2);
        ArticleBody ready=source.article!=null?source.article:ArticleBody.cached(prefs,source);
        if(ready!=null)showArticle(copy,ready);
        else loadArticle(copy,source,0);
        // Always use the edition URL, never a link supplied inside generated prose.
        String owner=live.client.uid();
        TextView read=button("Read on "+source.publisher+"  ↗",true,21,()->{
            if(stillReading(copy,source,owner))openSource(source.url);
            else toast("This edition is no longer available");
        });
        read.setContentDescription("Read on "+source.publisher+" in another app");
        divider(26);
        label("From this edition",14,MUTED,23);
        label(article.story.thought,24,INK,10);
        if(!article.sensitive())button("Share thought",false,22,()->share(article));
        divider(26);
        option("Report a story or thought","",()->openReport(source));
    }
    void showArticle(LinearLayout copy,ArticleBody result){
        copy.removeAllViews();
        TextView heading=type("In brief",15,MUTED,true);
        heading.setPadding(dp(24),dp(21),dp(24),0);
        androidx.core.view.ViewCompat.setAccessibilityHeading(heading,true);
        copy.addView(heading,-1,-2);
        TextView lead=type(result.summary,18,INK,false);
        lead.setLineSpacing(0,1.30f);
        lead.setLetterSpacing(0);
        lead.setPadding(dp(24),dp(9),dp(24),0);
        lead.setTextIsSelectable(true);
        copy.addView(lead,-1,-2);
        TextView credit=type("AI-assisted summary by Statify",13,MUTED,false);
        credit.setPadding(dp(24),dp(17),dp(24),0);
        copy.addView(credit,-1,-2);
        if(!article.live.publisher.equals("Press Information Bureau, Bengaluru")){
            TextView data=type("News data by The GDELT Project",13,MUTED,false);
            data.setPadding(dp(24),dp(5),dp(24),0);
            copy.addView(data,-1,-2);
        }
    }
    boolean stillReading(LinearLayout copy,LiveEdition source,String owner){
        return !isFinishing()&&!isDestroyed()&&READER.equals(page)&&article!=null&&article.live==source
                &&copy.getParent()==body&&live.client.active()&&owner.equals(live.client.uid())
                &&source.matches(City.restore(prefs))&&source.expiresMs>System.currentTimeMillis();
    }
    // Only the authenticated service can supply a missing summary.
    void loadArticle(LinearLayout copy,LiveEdition source,int attempt){
        String owner=live.client.uid();
        if(!stillReading(copy,source,owner))return;
        copy.removeAllViews();
        TextView state=type("Loading summary…",16,MUTED,false);
        state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        state.setPadding(dp(24),dp(24),dp(24),0);
        copy.addView(state,-1,-2);
        live.client.readArticle(source.id).addOnCompleteListener(task->{
            if(!stillReading(copy,source,owner)||state.getParent()!=copy)return;
            Map<String,Object> response=task.isSuccessful()?task.getResult():null;
            ArticleBody result=null;
            try{result=ArticleBody.parse(response,source);}
            catch(org.json.JSONException|RuntimeException ignored){/* Never render unverified content. */}
            if(result!=null){
                result.save(prefs,source);
                showArticle(copy,result);
                if(readerOffset>0){
                    ScrollView host=scroll;
                    int offset=readerOffset;
                    androidx.core.view.OneShotPreDrawListener.add(host,()->host.scrollTo(0,offset));
                }
                return;
            }
            Object status=response==null?null:response.get("status");
            if("pending".equals(status)&&attempt<2){
                copy.postDelayed(()->{
                    if(stillReading(copy,source,owner)&&state.getParent()==copy)loadArticle(copy,source,attempt+1);
                },2000L*(attempt+1));
                return;
            }
            state.setText("unavailable".equals(status)?"A verified summary isn’t available yet."
                    :"The summary couldn’t load. Please try again.");
            TextView retry=type("Try again",16,INK,true);
            retry.setGravity(Gravity.CENTER_VERTICAL);
            retry.setMinimumHeight(dp(48));
            retry.setPadding(dp(24),0,dp(24),0);
            click(retry,()->loadArticle(copy,source,0));
            copy.addView(retry,-2,-2);
        });
    }
    void vote(EditionThought item,boolean yes,LinearLayout row){
        if(book.voted(item)||item.sensitive||live.needsRefresh(currentWindow()))return;
        book.vote(item,yes);
        String action=yes?"heart":"minus";
        if(item.eligible())live.client.event(item.id,action);
        if(!item.thoughtId.isEmpty())live.client.remember(item.id,action);
        row.removeViews(0,2);
        savedVote(row);
    }
}
