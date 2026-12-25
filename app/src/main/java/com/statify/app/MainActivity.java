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
    static final String WELCOME="Welcome", CITY="Your city", TOPICS="Thought categories", INTRO="Your day",
            HOME="Today", PROFILE="Profile", OPTIONS="Settings", REPORT="Report an edition",
            SAVED="Saved thoughts", LINE="Private writing", LOOK="Appearance", PRIVACY="Privacy & history", ALERTS="Notifications", CUSTOM="Personalisation";
    final Handler clock=new Handler(Looper.getMainLooper());
    final Runnable tick=()->{if(HOME.equals(this.page))draw(0);schedule();};
    final ArrayList<String> stack=new ArrayList<>();
    LiveState live;
    Usage usage;
    EditionBook book;
    PauseBook pauses;
    Set<String> selection;
    String page;
    TextView joinButton, sharedCount, joinHint;
    int historyIndex,homeOffset;
    LinearLayout goodPanel;
    Orbit todayArt;
    ReadingLayer reading;
    private boolean goodTab;
    private String expandedGood;
    private int goodLimit = 20;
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
        OnlineLibrary.restore(getApplicationContext());
        live.bind(LiveClient.get(this));
        prefs=live.prefs;
        usage=live.usage;
        book=new EditionBook(prefs);
        pauses=new PauseBook(prefs);
        selection=live.selected;
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){requestBack();}
        });
        boolean agreed=Agreement.current(prefs);
        boolean active=agreed&&live.client.active();
        if(!agreed){
            usage.stop();
            stack.add(Agreement.INTRO);
            if(saved!=null&&saved.getBoolean("declined"))stack.add(Agreement.REFUSED);
        }else if(active&&!usage.answered())stack.add(Agreement.ANALYTICS);
        else if(saved!=null && active && live.client.uid().equals(saved.getString("owner"))){
            ArrayList<String> pages=saved.getStringArrayList("pages");
            if(pages!=null)stack.addAll(pages);
            if(live.reportTarget==null)stack.remove(REPORT);
            if(stack.contains(LINE))live.client.takeWriting(saved.getString("writingKey"),live);
            if(live.writing==null)stack.remove(LINE);

            if(live.chosen==null&&stack.contains(CITY)){stack.clear();stack.add(CITY);}
            homeOffset=saved.getInt("offset");historyIndex=saved.getInt("history");
        }
        if(stack.isEmpty())stack.add(active&&City.restore(prefs)!=null?HOME:WELCOME);
        draw(0);
        if(saved==null)addContentView(new Splash(this),new ViewGroup.LayoutParams(-1,-1));
        if(active && WELCOME.equals(page) && !live.busy)live.loadProfile();
    }
    void agree(){
        if(!Agreement.INTRO.equals(page)||live.busy)return;
        if(!Agreement.accept(prefs)){toast("Couldn’t save your choice. Please try again.");return;}
        live.client.resume();
        live.restore();
        enterAccount();
    }
    private void enterAccount(){
        if(!Agreement.current(prefs)){reset(Agreement.INTRO);return;}
        if(!live.client.active()){reset(WELCOME);return;}
        if(!usage.answered()){reset(Agreement.ANALYTICS);return;}
        reset(City.restore(prefs)==null?WELCOME:HOME);
        startReader();
        if(WELCOME.equals(page)&&!live.busy)live.loadProfile();
    }
    void chooseUsage(boolean yes){
        if(!Agreement.ANALYTICS.equals(page)||!Agreement.current(prefs)||!live.client.active())return;
        boolean editing=usage.answered();
        usage.choose(yes);
        if(editing){
            if(yes)usage.opened(Visits.date(currentWindow()));
            back();
        }else enterAccount();
    }
    private boolean currentReminder(Intent intent){
        return Agreement.current(prefs) && usage.answered() && live.client.notifications() && City.restore(prefs)!=null &&
                Edition.id(currentWindow()).equals(intent.getStringExtra("editionId"));
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        if(live.busy||LINE.equals(page)||!currentReminder(intent))return;
        // An exported launch intent may request navigation, never supply Today’s thought.
        if(VisibleThought.id(prefs,currentWindow())==null)live.refresh();
        reset(HOME);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putBoolean("declined",Agreement.REFUSED.equals(page));
        if(!Agreement.current(prefs))return;
        out.putString("owner",live.client.uid());
        if(LINE.equals(page))out.putString("writingKey",live.client.holdWriting(live.writing,live.draft));
        out.putStringArrayList("pages",new ArrayList<>(stack));
        out.putInt("offset",HOME.equals(page)?scroll.getScrollY():homeOffset);
        out.putInt("history",historyIndex);
    }
    ZoneId zone(){
        City current=City.restore(prefs);
        return current==null?ZoneId.systemDefault():ZoneId.of(current.zone);
    }
    long currentWindow(){return EditionThought.now(zone());}
    @Override protected void onStart(){
        super.onStart();
        live.listen(this::liveChanged,this::updatePresence);
        startReader();
    }
    private void startReader(){
        if(live.ending||!Agreement.current(prefs)||!live.client.active()||!usage.answered())return;
        usage.opened(Visits.date(currentWindow()));
        if(City.restore(prefs)!=null)Visits.record(prefs,currentWindow());
        long now=SystemClock.elapsedRealtime();
        boolean refresh=live.backgroundAt<0||live.backgroundAt>0&&now-live.backgroundAt>=900000;
        live.backgroundAt=0;
        if(refresh&&live.client.networkLibrary()){
            boolean applyNow=HOME.equals(page)&&reading==null&&!live.busy;
            if(applyNow&&OnlineLibrary.apply(this)){live.libraryChanged();draw(0);}
            if(applyNow){
                checkingWords=true;draw(0);
                clock.postDelayed(()->finishWords(false),1800);
            }
            OnlineLibrary.refresh(live.client,()->finishWords(true));
        }
        live.goods.foreground(this::updateGoodThing);
        updateGoodThing();
        if(live.client.active())live.client.flush();
        if(HOME.equals(page))live.returning();
        if(HOME.equals(page)&&prefs.getBoolean("automatic",false)&&permitted()&&!locatedOnce)locate(true);
    }
    private boolean checkingWords;
    private void finishWords(boolean loaded) {
        if(!checkingWords||isDestroyed()||isFinishing())return;
        checkingWords=false;
        if(reading==null&&HOME.equals(page)&&!live.busy){
            if(loaded&&OnlineLibrary.apply(this))live.libraryChanged();
            draw(0);
        }
    }
    @Override protected void onStop(){
        checkingWords=false;
        if(!isChangingConfigurations())live.backgroundAt=SystemClock.elapsedRealtime();
        live.goods.background(isChangingConfigurations());
        if (goodPanel != null && reading==null) goodPanel.removeAllViews();
        if (!isChangingConfigurations()) expandedGood = null;
        live.listen(null,null);cancelLocation();locatedOnce=false;super.onStop();
    }
    void liveChanged(){
        if(isFinishing()||isDestroyed())return;
        LiveState.Destination target=live.destination;live.destination=null;
        if(target!=null){
            switch(target){
                case AUTHENTICATED:enterAccount();return;
                case HOME:Visits.record(prefs,currentWindow());reset(HOME);schedule();return;
                case WELCOME:
                    goodTab=false;expandedGood=null;goodLimit=20;
                    savedLimit=20;locatedOnce=false;getIntent().removeExtra("editionId");
                    reset(Agreement.INTRO);return;
                case CITY:reset(CITY);return;
                case TOPICS:open(TOPICS);return;
                case REVIEW:stack.add(CITY);draw(1);return;
                case SETUP:open(INTRO);return;
            }
        }
        // Never replace private writing during background account requests.
        if(LINE.equals(page)||reading!=null)return;
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        draw(0);
    }
    void schedule(){
        clock.removeCallbacks(tick);
        ZonedDateTime now=ZonedDateTime.now(zone());
        ZonedDateTime next=Edition.nextAt(now);
        long delay=Duration.between(now,next).toMillis();
        EditionThought shown=live.current;
        if(HOME.equals(page)&&shown!=null)delay=Math.min(delay,shown.expiresMs-now.toInstant().toEpochMilli());
        clock.postDelayed(tick,Math.max(100,delay+100));
    }
    @Override protected void onResume(){
        super.onResume();
        if(live.ending||!Agreement.current(prefs)||!live.client.active()||!usage.answered())return;
        if(ALERTS.equals(page)||(HOME.equals(page)&&
                (shownWindow!=currentWindow()||live.needsRefresh(currentWindow()))))draw(0);
        schedule();
    }
    @Override protected void onPause(){clock.removeCallbacks(tick);super.onPause();}
    void open(String target){
        if(live.busy)return;
        live.message="";
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        if(CITY.equals(target)||CUSTOM.equals(target)||ALERTS.equals(target))live.restore();
        stack.add(target);draw(1);
    }
    void reset(String target){
        cancelLocation();
        stack.clear();stack.add(target);homeOffset=historyIndex=0;draw(WELCOME.equals(target)?0:1);
    }
    AlertDialog leaveWriting;
    private void requestBack(){
        if(reading!=null){reading.close();return;}
        if(!LINE.equals(page)||live.writing==null||live.draft==null||
                live.writing.line.equals(live.draft)){back();return;}
        if(leaveWriting!=null&&leaveWriting.isShowing())return;
        leaveWriting=new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("Leave without saving?")
                .setMessage("Only words you keep are saved. Any changes here will be lost.")
                .setNegativeButton("Keep writing",null)
                .setPositiveButton("Discard changes",(dialog,which)->back()).show();
    }
    @Override protected void onDestroy(){
        if(reading!=null)reading.dispose();
        if(leaveWriting!=null)leaveWriting.dismiss();
        if(isFinishing()&&LINE.equals(page))live.client.forgetWriting();
        super.onDestroy();
    }
    void back(){
        if(live.busy)return;
        if(stack.size()<2){finish();return;}
        if(CITY.equals(page))cancelLocation();
        if(REPORT.equals(page))live.chooseReport(null);
        boolean closingLine=LINE.equals(page);
        if(closingLine){live.client.forgetWriting();live.writing=null;live.draft=null;}
        live.message="";
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(stage.getWindowToken(),0);
        stack.remove(stack.size()-1);draw(closingLine?0:-1);
    }
    void draw(int direction){
        if(reading!=null)reading.dispose();
        page=stack.get(stack.size()-1);
        if(LINE.equals(page))getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(!LINE.equals(page));
        goodPanel=null;
        joinButton=sharedCount=joinHint=null;
        begin();
        if(!HOME.equals(page)&&!WELCOME.equals(page)&&!Agreement.screen(page)){
            LinearLayout bar=pinHeader(page,stack.size()>1?this::requestBack:null);
            if(City.restore(prefs)==null){
                if(stack.size()==1){
                    TextView out=type("Sign out",15,INK,true);out.setGravity(Gravity.CENTER);
                    out.setMinWidth(dp(85));out.setMinHeight(dp(48));bar.addView(out,-2,-2);click(out,()->confirmAccount(false));
                }else bar.addView(type(TOPICS.equals(page)?"2 / 3":"3 / 3",14,MUTED,false));
            }
        }
        if(!live.message.isEmpty()&&!WELCOME.equals(page))label(live.message,15,MUTED,16);
        if(live.busy&&!WELCOME.equals(page)&&!HOME.equals(page)){
            space();artwork(1,120,true);center("One moment…",18,MUTED,12);space();
        }else switch(page){
            case Agreement.INTRO:Agreement.before(this);break;
            case Agreement.REFUSED:Agreement.declined(this);break;
            case Agreement.ANALYTICS:Agreement.analytics(this);break;
            case WELCOME:welcome();break;
            case CITY:city();break;
            case TOPICS:pickCategories();break;
            case INTRO:intro();break;
            case HOME:home();break;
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
        if(HOME.equals(page)||LINE.equals(page)||PROFILE.equals(page))pinSupport();
        mount(direction,HOME.equals(page)?homeOffset:0);
        if(!LINE.equals(page))getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(HOME.equals(page)&&getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
            schedule();
    }
    void welcome(){
        mark(row(22),33);
        space();artwork(1,Math.max(200,Math.min(310,height()/3)),false);space();
        rise(label("A moment\njust for you.",44,INK,12),50);
        label("A thought each morning and evening. A little space to write, just for you.",18,MUTED,14);
        space();
        if(!live.message.isEmpty())label(live.message,15,MUTED,14);
        if(live.busy)center("Signing in…",17,MUTED,24);
        else if(live.client.active()){
            button("Retry",true,18,live::loadProfile);
            button("Sign out",false,10,()->confirmAccount(false));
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
            if(Agreement.existing(prefs)){
                label("Sign in with the same Google account to unlock your writing and saves.",16,MUTED,18);
                button("Sign out",false,12,()->confirmAccount(false));
                option("Verify deletion by email","",()->openSource(StatifyEndpoint.PRIVACY+"#delete-account"));
            }
        }
        TextView policy=center("Privacy & account deletion",14,MUTED,18);
        policy.setMinimumHeight(dp(52));click(policy,()->openSource(StatifyEndpoint.PRIVACY));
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
        label("Choose the clock for your morning and evening pauses. Statify receives your city and country. Coordinates stay on this device.",16,MUTED,14);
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
        input.setMinHeight(dp(48));input.setHint("City name");input.setText(live.query);input.setTypeface(regular);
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
        TextView go=type("Search",16,INK,true);go.setMinWidth(dp(75));go.setMinHeight(dp(52));line.addView(go,-2,-2);go.setGravity(Gravity.CENTER);click(go,search);
        for(City city:live.results){
            option(city.display(),city.zone.replace('_',' '),()->{
                live.chosen=city;
                open(City.restore(prefs)==null?TOPICS:INTRO);
            });
        }
        space();
        TextView credit=center("City data by GeoNames · CC BY 4.0",13,MUTED,24);
        credit.setMinHeight(dp(48));click(credit,()->openSource("https://www.geonames.org/"));
        if(City.restore(prefs)==null)option("Delete account","",()->confirmAccount(true));
    }
    void pickCategories(){
        boolean editing=City.restore(prefs)!=null;
        center("What moves you?",32,INK,34);
        center("Choose the kinds of thoughts you’d like to see more often. You can change them anytime.",16,MUTED,10);
        space();
        TopicCloud cloud=new TopicCloud(this);
        cloud.setPadding(dp(12),dp(22),dp(12),dp(16));
        body.addView(cloud,-1,-2);
        space();
        Set<String> available=ThoughtLibrary.categories(this);
        selection.retainAll(available);
        List<String> optIn=new ArrayList<>();
        for(int i=0;i<categories.length;i++)
            if(available.contains(categories[i])&&ThoughtLibrary.restricted(categories[i]))
                optIn.add(labels[i]);
        if(!optIn.isEmpty())center("Only if you choose them · "+String.join(", ",optIn),14,MUTED,10);
        TextView count=center("",14,MUTED,10);
        TextView next=button(editing?"Use these categories":"Continue with my choices",true,12,()->{
            if(selection.isEmpty())return;
            live.sync=true;
            if(editing)back();else open(INTRO);
        });
        if(!editing)button("Skip for now",false,10,()->{
            selection.clear();live.sync=false;live.style="";open(INTRO);
        });
        Runnable update=()->{
            count.setText(selection.isEmpty()?"Choose a category":selection.size()+" selected");
            next.setEnabled(!selection.isEmpty());next.setAlpha(selection.isEmpty()?.35f:1f);
        };
        int[] sizes={20,18,19,17,20,18,16,17,18,16};
        for(int j=0;j<categories.length;j++){
            String item=categories[j];
            if(!available.contains(item))continue;
            TextView chip=type(labels[j],sizes[j],INK,true);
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
        if(checkingWords){space();artwork(1,170,true);space();body=root;return;}
        EditionThought shown=live.get(shownWindow);
        int s=Math.floorMod(shownWindow,4);
        LinearLayout top=pinHeader(null,null);
        icon(top,"Profile",Glyph.USER,()->open(PROFILE));icon(top,"Settings",Glyph.SETTINGS,()->open(OPTIONS));
        LinearLayout local=row(10);
        LocalDate recorded=LocalDate.ofEpochDay(Math.floorDiv(shownWindow,4));
        flex(local,type(confirmed.city+"  ·  "+date(recorded),14,MUTED,false));
        click(local,()->open(CITY));
        local.setMinimumHeight(dp(48));
        Orbit orbit=todayArt=artwork(s,Math.min(216,Math.max(136,height()/4-37)),false);
        orbit.useButterfly(dark);
        label(period[s]+" edition",14,MUTED,8);
        if(shown==null&&(live.waiting||live.busy)){
            label("One moment…",18,MUTED,12);space();body=root;return;
        }
        String thought=shown==null?ThoughtLibrary.forWindow(this,shownWindow,live.client):shown.thought;
        TextView quote=label(thought,thought.length()>92?28:32,INK,10);
        androidx.core.view.ViewCompat.setAccessibilityHeading(quote,true);
        if(android.os.Build.VERSION.SDK_INT>=29)quote.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
        rise(quote,65);
        String[] reflection=shown!=null&&shown.sensitive ? null : Reflection.find(this,thought);
        if(reflection!=null){
            TextView hint=label("Tap the thought",14,dark?0xffefc683:0xff765018,6);
            hint.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            bindReflection(quote,orbit,reflection);
        }
        todayActions(shown,thought);
        if(recorded.toString().equals(live.pausedDate))label("You paused today.",14,MUTED,16);
        if (shown==null || !shown.sensitive) {
            goodPanel=column();
            body.addView(goodPanel,-1,-2);
            updateGoodThing();
        }
        LinearLayout end=row(21);
        flex(end,type("Next edition at "+(s==1?"6 pm":"6 am"),14,MUTED,false));
        for(int n=1;n<=3;n+=2){
            View dash=new View(this);dash.setBackground(capsule(n==s?INK:SOFT,0));
            LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(dp(n==s?22:9),dp(4));bar.leftMargin=dp(4);end.addView(dash,bar);
        }
        String reportId=shown!=null?shown.thoughtId:VisibleThought.id(prefs,shownWindow);
        if(reportId!=null){
            TextView report=label("Report this thought",13,MUTED,0);
            report.setGravity(Gravity.CENTER_VERTICAL);report.setMinHeight(dp(48));
            click(report,()->reportReading("thought",reportId,thought));
        }
        space();
        List<EditionThought> past=EditionThought.earlier(prefs,shownWindow);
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
    private void chooseGoodThing(boolean yes) {
        expandedGood=null;
        live.goods.choose(yes);
        updateGoodThing();
        schedule();
    }

    // Draw only this panel when the request completes. Preserve writing, scroll and Orbit.
    private void updateGoodThing() {
        if (goodPanel==null || !HOME.equals(page) || reading!=null) return;
        goodPanel.removeAllViews();
        if (City.restore(prefs)==null || shownWindow!=currentWindow()) return;
        LinearLayout previous=body;
        body=goodPanel;
        try {
            if(!live.goods.visible())return;
            LocalDate day=live.client.cardDate(LocalDate.ofEpochDay(Math.floorDiv(shownWindow,4)));
            boolean evening=Math.floorMod(shownWindow,4)==3;
            DailyCard.Wisdom book=evening?DailyCard.library(this).evening(day):null;
            GoodThing item=evening?null:live.goods.forDay(day,zone().getId());
            if(book==null&&item==null)return;
            boolean expanded=item!=null&&item.id.equals(expandedGood);
            LinearLayout header=new LinearLayout(this);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setMinimumHeight(dp(112));
            header.setPadding(dp(15),dp(15),dp(16),dp(15));
            android.graphics.drawable.GradientDrawable background=capsule(dark?0xff15120f:0xfffaf8f3,
                    dark?0xff4b4236:0xffe4ddce);
            background.setCornerRadius(dp(28));
            header.setBackground(background);header.setClipToOutline(true);
            LinearLayout.LayoutParams box=new LinearLayout.LayoutParams(-1,-2);
            box.setMargins(dp(18),dp(16),dp(18),dp(12));
            body.addView(header,box);
            header.addView(new WisdomArt(this,evening?book.art:"river",true),dp(84),dp(80));
            LinearLayout words=column();
            words.setPadding(dp(10),0,dp(10),0);
            words.addView(type(evening?"Tonight, from the "+book.origin():"One good thing today",
                    evening?14:19,evening?(dark?0xffe3bc7a:0xff765018):INK,true));
            TextView hint=type(evening?"Open one line of wisdom":expanded?"Close the story":"Open today’s story",
                    evening?19:14,evening?INK:(dark?0xffe3bc7a:0xff765018),evening);
            hint.setPadding(0,dp(6),0,0);words.addView(hint);
            flex(header,words);
            header.addView(new Glyph(this,expanded?DOWN:RIGHT,INK,17),dp(22),dp(24));
            androidx.core.view.ViewCompat.setStateDescription(header,expanded?"Expanded":"Collapsed");
            click(header,()->{
                if(reading!=null||shownWindow!=currentWindow()||!live.goods.visible())return;
                if(evening){
                    reading=new ReadingLayer(this,header,"Wisdom");
                    reading.wisdom(book);
                    usage.record(Usage.Action.WISDOM);
                }else{
                    expandedGood=expanded?null:item.id;
                    if(!expanded)usage.record(Usage.Action.GOOD_NEWS);
                    updateGoodThing();
                }
            });
            if (expanded) goodDetails(item,false);
        } finally { body=previous; }
    }

    private void goodDetails(GoodThing item,boolean fromSaved) {
        label(item.title,22,INK,6);
        label(item.text,16,INK,10);
        label(GoodThing.BYLINE,14,MUTED,14);
        LinearLayout actions=row(0);
        TextView source=type("Original source · "+item.source+" ↗",15,INK,true);
        source.setMinHeight(dp(48));
        source.setGravity(Gravity.CENTER_VERTICAL);
        click(source,()->openSource(item.url));
        flex(actions,source);
        boolean saved=live.goods.saved(item);
        Glyph mark=icon(actions,saved?"Remove saved good thing":"Save good thing",Glyph.SAVE,()->{
            live.goods.toggle(item);
            if (fromSaved) draw(0); else updateGoodThing();
            toast(saved?"Removed from good things":"Saved on this phone");
        });
        if (saved) mark.p.setStyle(android.graphics.Paint.Style.FILL_AND_STROKE);
        icon(actions,"Share good thing",Glyph.SHARE,()->ThoughtShare.openGoodThing(this,item,dark));
        if("NASA".equals(item.source))label(GoodThing.DISCLAIMER,13,MUTED,2);
        option("Report a mistake","",()->reportReading("news",item.id,item.title+" · "+item.source));
        body.addView(new View(this),-1,dp(12));
    }

    boolean reportable(EditionThought shown){
        return shown!=null&&!OnlineLibrary.hidden("thought",shown.thoughtId);
    }
    void bindReflection(TextView quote, Orbit orbit, String[] reflection){
            click(quote,()->{
                if(reading!=null||live.busy||shownWindow!=currentWindow())return;
                String edition=Edition.id(shownWindow),text=quote.getText().toString();
                PauseBook.Item item=VisibleThought.local(prefs,shownWindow)?
                        pauses.offline(edition,reflection[0],text,this):pauses.item(edition,reflection[0],text);
                reading=new ReadingLayer(this,quote,"Reflection");
                reading.reflect(orbit,reflection,()->startWriting(item));
                usage.record(Usage.Action.REFLECTION);
            });
            androidx.core.view.ViewCompat.replaceAccessibilityAction(quote,
                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                "Open reflection",(view,args)->view.performClick());
    }
    void todayActions(EditionThought shown,String text){
        String edition=Edition.id(shownWindow);
        PauseBook.Item local=shown==null?pauses.offline(edition,VisibleThought.id(prefs,shownWindow),text,this)
                :pauses.item(edition,shown.thoughtId,text);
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
        saveControl(actions,item);
        if(shown==null||!shown.sensitive)icon(actions,"Share thought",Glyph.SHARE,()->{
            if(shownWindow!=currentWindow()||live.needsRefresh(currentWindow())){draw(0);return;}
            ThoughtShare.open(this,text,Math.floorMod(shownWindow,4),dark);
        });
        LinearLayout pair=row(8);
        flex(pair,pill(item.line.isEmpty()?"Write privately":"Edit writing",true,()->startWriting(item)));
        pair.addView(new View(this),dp(10),1);
        joinButton=pill("I’m here",false,()->{
            if(shownWindow!=currentWindow()){draw(0);return;}
            live.presence(shownWindow,true);
        });
        flex(pair,joinButton);
        sharedCount=center("",14,MUTED,13);
        sharedCount.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        joinHint=center("The count shows no names. You’re counted once.",13,MUTED,5);
        updatePresence();
    }
    // A count refresh must not restart the animation or move the reader.
    void updatePresence(){
        if(!HOME.equals(page)||joinButton==null)return;
        joinButton.setText(live.joined?"I’m here  ✓":live.joining?"Joining…":"I’m here");
        joinButton.setEnabled(!live.joined&&!live.joining);
        sharedCount.setText(live.count==null?"You’re here. That’s enough.":live.count+" people paused here this edition.");
        joinHint.setVisibility(!live.joined&&!live.joining&&!live.joinFailed?View.VISIBLE:View.INVISIBLE);
    }
    TextView pill(String title,boolean primary,Runnable action){
        TextView item=type(title,15,primary?PAPER:INK,true);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(8),dp(12),dp(8),dp(12));item.setMinHeight(dp(52));
        item.setBackground(capsule(primary?INK:GRAY,0));item.setClipToOutline(true);
        click(item,action);
        return item;
    }
    void startWriting(PauseBook.Item item){
        if(live.busy)return;
        live.client.forgetWriting();live.writing=item;live.draft=null;open(LINE);
    }
    void savedVote(LinearLayout row){
        TextView receipt=type("  ✓  Rated",13,MUTED,false);
        receipt.setContentDescription("Feedback saved");
        row.addView(receipt,0);
    }
    void saveControl(LinearLayout row,PauseBook.Item item){
        Glyph mark=icon(row,item.saved?"Remove saved thought":"Save thought",Glyph.SAVE,()->{
            boolean save=!item.saved;
            pauses.store(item.bookmark(save));
            if (save) live.goods.paused(item.edition,false);
            if(item.issued()){
                if(!save)live.syncedSaves.remove(item.edition);
                live.client.remember(item.edition,save?"save":"unsave");
            }
            toast(save?"Thought saved":"Removed from saved thoughts");
            liveChanged();
        });
        if(item.saved)mark.p.setStyle(android.graphics.Paint.Style.FILL_AND_STROKE);
    }
    void history(LinearLayout panel,List<EditionThought> entries,int direction){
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
        EditionThought entry=entries.get(historyIndex);
        artwork(entry.slot,175,true);
        LinearLayout details=column();panel.addView(details,-1,-2);body=details;
        label(date(LocalDate.parse(entry.date))+"  ·  "+period[entry.slot],14,MUTED,12);
        label(entry.thought,31,INK,12);
        LinearLayout actions=row(12);
        PauseBook.Item item=pauses.item(entry.id,entry.thoughtId,entry.thought);
        flex(actions,new View(this));
        icon(actions,item.line.isEmpty()?"Write about this":"Edit writing",Glyph.WRITE,()->startWriting(item));
        saveControl(actions,item);
        if(!entry.sensitive)icon(actions,"Share earlier thought",Glyph.SHARE,()->{
            if(entry.expiresMs<=System.currentTimeMillis()){draw(0);return;}
            ThoughtShare.open(this,entry.thought,entry.slot,dark);
        });
        if(reportable(entry))option("Report earlier thought","",()->openReport(entry));
        LinearLayout up=row(0);up.setMinimumHeight(dp(72));
        up.addView(type("Back to today",15,INK,true));
        click(up,()->{if(motion())scroll.smoothScrollTo(0,0);else scroll.scrollTo(0,0);});
        if(direction!=0&&motion()){
            details.setTranslationX(dp(32)*direction);details.setAlpha(.2f);
            details.animate().alpha(1).translationX(0).setDuration(315).setInterpolator(EASE);
        }
        body=main;
    }
    // Keep help in reach while scrolling or typing, regardless of the text or network.
    void pinSupport(){
        TextView link=type("Talk to someone",15,INK,true);
        link.setGravity(Gravity.CENTER);
        link.setMinimumHeight(dp(52));
        link.setPadding(dp(8),dp(10),dp(8),dp(10));
        link.setBackgroundColor(PAPER);
        click(link,this::talk);
        content.addView(link,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        ScrollView host=scroll;
        link.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)host.getLayoutParams();
            if(params.bottomMargin!=b-t){params.bottomMargin=b-t;host.setLayoutParams(params);}
        });
    }
    AlertDialog talk(){
        boolean india="IN".equals(prefs.getString("country",""));
        String intro="Statify can sit with you for a minute. If you need a person, here is someone to talk to.";
        String local="In India, call Tele-MANAS on 14416. It’s free and open 24 hours.";
        String directory="Find support by country at findahelpline.com. The directory needs an internet connection.";
        AlertDialog.Builder help=new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("Talk to someone")
                .setMessage(intro+"\n\n"+(india?local+"\n\n":"")+directory)
                .setNegativeButton("Close",null);
        if(india)help.setPositiveButton("Dial 14416",(dialog,which)->dialSupport())
                .setNeutralButton("Find A Helpline",(dialog,which)->openDirectory());
        else help.setPositiveButton("Find A Helpline",(dialog,which)->openDirectory());
        return help.show();
    }
    void dialSupport(){
        try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:14416")));}
        catch(ActivityNotFoundException|SecurityException unavailable){toast("In India, call Tele-MANAS on 14416.");}
    }
    void openDirectory(){openSource("https://findahelpline.com/");}
    void openSource(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(ActivityNotFoundException | SecurityException unavailable){toast("No browser available");}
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
        if(City.restore(prefs)==null)
            label("Cloud history starts off. Choose it later in Privacy & history. Your writing stays on this phone.",14,MUTED,12);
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
    void personalisation(){
        label("What matters to you",29,INK,26);
        option("Sync categories",live.sync?"On":"Off",()->{
            live.sync=!live.sync;
            if(!live.sync){live.style="";selection.clear();}
            if(live.sync&&selection.isEmpty())open(TOPICS);else draw(0);
        });
        if(live.sync){
            option(TOPICS,selection.size()+" selected",()->open(TOPICS));
            option("Thought style",styleLabel(),this::chooseStyle);
        }
        label(live.sync?"Your selected categories and thought style are saved in your account.":
                "No categories or thought style are synced.",14,MUTED,8);
        button("Save preferences",true,20,()->{
            if(live.sync&&selection.isEmpty()){open(TOPICS);return;}
            live.save();
        });
    }
    void savedThoughts(){
        if (goodTab || live.goods.enabled() || live.goods.hasSaves()) {
            LinearLayout tabs=row(18);
            flex(tabs,pill("Thoughts",!goodTab,()->{goodTab=false;draw(0);}));
            tabs.addView(new View(this),dp(10),1);
            flex(tabs,pill("Good things",goodTab,()->{goodTab=true;draw(0);}));
            if (goodTab) {
                List<GoodThing> items=live.goods.savedItems();
                if (items.isEmpty()) center("Good things you save will stay on this phone.",16,MUTED,32);
                int count=0;
                for (GoodThing item:items) {
                    if (++count>goodLimit) {
                        button("Show earlier saves",false,12,()->{goodLimit+=20;draw(0);});
                        break;
                    }
                    divider(18);
                    label(item.day,14,MUTED,18);
                    goodDetails(item,true);
                }
                return;
            }
        }
        Map<String,PauseBook.Item> items=new TreeMap<>(Comparator.reverseOrder());
        List<PauseBook.Item> device=pauses.items();
        if(live.client.history.enabled()){
            long window=currentWindow();
            String visible=VisibleThought.id(prefs,window);
            Set<String> offline=new HashSet<>();
            for(PauseBook.Item item:device)if(!item.issued())offline.add(item.edition);
            for(Map.Entry<String,String> remote:live.syncedSaves.entrySet()){
                if(offline.contains(remote.getKey()))continue;
                if(remote.getKey().equals(Edition.id(window))&&visible!=null&&!visible.equals(remote.getValue()))continue;
                String text=ThoughtLibrary.savedText(this,remote.getValue());
                if(text==null)continue;
                PauseBook.Item item=pauses.item(remote.getKey(),remote.getValue(),text).bookmark(true);
                items.put(item.key(),item);
            }
        }
        for(PauseBook.Item item:device){
            if(item.title(this)==null&&item.line.isEmpty())continue;
            items.put(item.key(),item);
        }
        if(items.isEmpty()){
            space();artwork(1,170,true);
            center("A place to return to",25,INK,14);
            center("Tap the bookmark or keep your writing on Today. Your saved thoughts will appear here.",16,MUTED,12);
            space();
        }else{
            label(live.client.history.enabled()?"On this phone and the last 31 days of cloud saves. Your writing stays here."
                    :"Saved on this phone. Your writing appears only when you open it.",14,MUTED,18);
            int count=0;
            for(PauseBook.Item item:items.values()){
                if(++count>savedLimit){
                    button("Show earlier thoughts",false,16,()->{savedLimit+=20;draw(0);});
                    break;
                }
                divider(20);
                label(item.edition.substring(0,10)+"  ·  "+period[Integer.parseInt(item.edition.substring(11))],14,MUTED,19);
                String title=item.title(this),id=item.publicId(this);
                label(title==null?"Private writing":title,22,INK,8);
                if(title!=null&&!id.isEmpty())
                    option("Report a mistake","",()->reportReading("thought",id,title));
                LinearLayout actions=row(4);
                flex(actions,type(item.line.isEmpty()?"":"Private writing",14,MUTED,false));
                icon(actions,item.line.isEmpty()?"Write privately":"Edit writing",Glyph.WRITE,()->startWriting(item));
                if(title!=null)saveControl(actions,item);
            }
        }
        if(live.listFailed)label("Your cloud saves couldn’t load. Reopen Saved thoughts when connected.",14,MUTED,14);
        if(live.client.history.next()!=null)
            label("Your changes are on this phone. Open the app when connected to retry syncing.",14,MUTED,14);
    }
    private int savedLimit=20;
    void writeLine(){
        PauseBook.Item item=live.writing;
        String title=item.title(this);
        label(title==null?"Private writing":title,23,INK,20);
        label("Only words you keep are saved. They stay on this phone until you sign out, delete device saves or remove Statify.",14,MUTED,14);
        if(live.client.history.enabled()&&item.issued())
            label("Only Keep it marks writing in cloud history. Let it go keeps the pause and clears that mark.",14,MUTED,8);
        EditText line=(EditText)getLayoutInflater().inflate(R.layout.private_writing,body,false);
        line.setTextColor(INK);line.setHintTextColor(MUTED);
        android.graphics.drawable.GradientDrawable paper=capsule(GRAY,0);paper.setCornerRadius(dp(20));
        line.setBackground(paper);line.setPadding(dp(18),dp(18),dp(18),dp(18));
        line.setTextSize(18);line.setTypeface(regular);line.setMinLines(7);
        line.setGravity(Gravity.TOP|Gravity.START);
        line.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        line.setLineSpacing(0,1.22f);
        line.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(Build.VERSION.SDK_INT>=30)line.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        line.setImeOptions(EditorInfo.IME_ACTION_NONE|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        line.setSaveEnabled(false);
        line.setSaveFromParentEnabled(false);
        line.setTextClassifier(android.view.textclassifier.TextClassifier.NO_OP);
        line.setFilters(new InputFilter[]{new InputFilter.LengthFilter(PauseBook.MAX_LENGTH)});
        line.setText(live.draft==null?item.line:live.draft);
        line.setSelection(line.length());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(dp(24),dp(20),dp(24),0);body.addView(line,lp);
        TextView count=label("",13,MUTED,8);
        TextView warning=label("Couldn’t save this change. Your words are still here. Please try again.",15,INK,10);
        warning.setVisibility(View.GONE);
        warning.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        LinearLayout choices=row(18);
        TextView save=pill("Keep it",true,()->{
            PauseBook.Item updated=item.write(line.getText().toString());
            if(updated.line.isEmpty())return;
            if(!storeWriting(updated,warning))return;
            recordPause(item,true);
            back();
        });
        TextView release=pill("Let it go",false,()->{
            if(PauseBook.clean(line.getText().toString()).isEmpty())return;
            Runnable discard=()->{
                if(!item.line.isEmpty()&&!storeWriting(item.write(""),warning))return;
                // Clear the draft and navigation state immediately. Animate the
                // outgoing view only, with FLAG_SECURE held until it is gone.
                live.client.forgetWriting();live.draft=null;live.writing=null;
                line.setEnabled(false);
                for(int i=0;i<choices.getChildCount();i++)choices.getChildAt(i).setEnabled(false);
                ReleaseLetters letters=motion()?ReleaseLetters.capture(this,line):null;
                line.getText().clear();
                recordPause(item,false);
                Runnable dismiss=()->{
                    if(!isFinishing()&&!isDestroyed()&&LINE.equals(page)&&live.writing==null&&line.isAttachedToWindow())back();
                };
                if(letters!=null)letters.release(dismiss);
                else dismiss.run();
            };
            if(item.line.isEmpty())discard.run();
            else confirmRemoval("Let this writing go?","This also deletes the version you kept on this phone. Your bookmark stays.",discard);
        });
        flex(choices,save);choices.addView(new View(this),dp(10),1);flex(choices,release);
        Runnable update=()->{
            boolean ready=!line.getText().toString().trim().isEmpty();
            save.setEnabled(ready);save.setAlpha(ready?1f:.4f);
            release.setEnabled(ready);release.setAlpha(ready?1f:.4f);
            count.setVisibility(line.length()<PauseBook.MAX_LENGTH-500?View.GONE:View.VISIBLE);
            count.setText(getString(R.string.line_count,line.length(),PauseBook.MAX_LENGTH));
        };
        line.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            public void onTextChanged(CharSequence text,int start,int before,int count){}
            public void afterTextChanged(Editable text){
                if(live.writing==item){live.draft=text.toString();update.run();}
            }
        });
        update.run();
        if(!item.line.isEmpty())option("Delete writing","",()->confirmRemoval("Delete your writing?",
                "Your bookmark stays on this phone.",()->{
                    if(!storeWriting(item.write(""),warning))return;
                    if(item.issued())live.client.remember(item.edition,"eraseLine");
                    back();
                }));
    }
    private boolean storeWriting(PauseBook.Item item,TextView warning){
        if(live.client.active()&&pauses.storeWriting(item))return true;
        warning.setVisibility(View.VISIBLE);
        warning.post(()->warning.requestRectangleOnScreen(new android.graphics.Rect(0,0,warning.getWidth(),warning.getHeight())));
        return false;
    }
    void recordPause(PauseBook.Item item,boolean kept){
        live.goods.paused(item.edition,!kept);
        live.pausedDate=item.edition.substring(0,10);
        if(item.issued())live.client.remember(item.edition,kept?"wrote":item.line.isEmpty()?"pause":"eraseLine");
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
        long created=live.client.createdAt();
        if(created>0)center("With Statify since "+DateTimeFormatter.ofPattern("MMMM uuuu",Locale.ENGLISH)
                .format(Instant.ofEpochMilli(created).atZone(zone())),15,MUTED,14);
        int count=Visits.count(prefs);
        center(count+(count==1?" day here":" days here"),18,INK,8);
        City current=City.restore(prefs);
        center(current==null?"":current.display(),16,MUTED,12);
        artwork(1,144,true);
        option(CITY,prefs.getBoolean("automatic",false)?"Automatic":"Manual",()->open(CITY));
        option(SAVED,"",()->{
            goodTab=false;
            open(SAVED);
            if(live.client.history.enabled())live.refreshBookmarks();
        });
        option(CUSTOM,"",()->open(CUSTOM));
        button("Sign out",false,24,()->confirmAccount(false));
        center("Signing out erases device saves, private writing, local history and days visited. Reminders stop on this device.",14,MUTED,16);
        option("Delete account","",()->confirmAccount(true));
    }
    AlertDialog confirmAccount(boolean delete){
        return new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle(delete?"Delete your Statify account?":"Sign out of Statify?")
                .setMessage(delete?"Choose the same Google account again to confirm. Your Statify data, preferences and history will be removed. This cannot be undone.":
                        "This erases your private writing, saved thoughts, days visited and recent editions on this phone. Cloud history is unchanged. If your session expired, reminders may still arrive.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton(delete?"Verify and delete":"Sign out",(dialog,index)->live.end(this,delete)).show();
    }
    void settings(){
        label("Your experience",23,INK,32);divider(16);
        option(CITY,prefs.getString("city",""),()->open(CITY));
        option(CUSTOM,"",()->open(CUSTOM));
        option("Daily card",live.goods.enabled()?"On":"Off",()->{
            chooseGoodThing(!live.goods.enabled());
            draw(0);
        });
        label("A good story in the morning and a line of wisdom in the evening. Turning this off hides both cards and stops extra news downloads. Corrections still update. Saved stories stay on this phone.",14,MUTED,8);
        divider(16);
        option(LOOK,prefs.contains("dark")?dark?"Dark":"Light":"System",()->open(LOOK));
        option(ALERTS,live.client.notifications()?"On":"Off",()->open(ALERTS));
        option(PRIVACY,"",()->open(PRIVACY));
        option(Agreement.ANALYTICS,usage.enabled()?"On":"Off",()->open(Agreement.ANALYTICS));
        label(Agreement.STOP,14,MUTED,8);
        divider(16);
        EditionThought shown=live.current;
        if(reportable(shown))option("Report this thought","",()->openReport(shown));
        option("Contact Statify","",()->openSource(StatifyEndpoint.CONTACT));
        option("City data by GeoNames · CC BY 4.0","",()->openSource("https://www.geonames.org/"));
        option("Creative Commons Attribution 4.0","",()->openSource("https://creativecommons.org/licenses/by/4.0/"));
        space();
        center("Statify   /   "+BuildConfig.VERSION_NAME,13,MUTED,40);
        option("Policy notes","",()->openSource(StatifyEndpoint.PRIVACY));
    }
    void privacy(){
        PauseHistory history=live.client.history;
        if(!history.removal().isEmpty()){
            label("Sync is paused. Reconnect to finish removing your cloud history.",15,MUTED,14);
            button("Retry removing cloud history",false,12,()->live.history(history.removal()));
        }else{
            option("Cloud history",history.enabled()?"On":"Off",()->{
                if(history.enabled())confirmRemoval("Turn off and delete cloud history?",
                        "This deletes your synced pauses and bookmarks. Your device saves stay unchanged.",
                        ()->live.history("disable"));
                else live.history("enable");
            });
            if(history.enabled())option("Clear cloud history","",()->confirmRemoval("Clear cloud history?",
                    "This deletes your synced pauses and bookmarks. New pauses can still sync. Your device saves are unchanged.",
                    ()->live.history("clear")));
        }
        label("Optional. For up to a year, store edition and thought IDs, reactions, saves and whether you kept writing. Your words stay on this phone.",14,MUTED,12);
        divider(20);
        option("Delete device saves","",()->confirmRemoval("Delete device saves?",
                "This permanently removes bookmarks, saved good things and private writing on this phone. Synced bookmarks may still appear from your cloud history.",()->{
                    pauses.clear();live.goods.clearSaved();liveChanged();toast("Device saves deleted");
                }));
        label("Bookmarks and private writing stay on this phone until removed or signed out.",14,MUTED,10);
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
        label("“I’m here” is optional. The count has no names. A separate marker on your account prevents double counting. Both expire after two days.",14,MUTED,14);
        if(live.client.learning()||prefs.getBoolean("withdrawing",false)){
            option("Remove past learned preferences","",live::withdrawLearning);
            label("This version no longer learns from your activity. You can remove the earlier preferences.",14,MUTED,10);
        }
        option("Privacy & account deletion","",()->openSource(StatifyEndpoint.PRIVACY));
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
        if(reportable(live.current)&&live.client.notifications()&&live.reminders&&EditionMessagingService.permitted(this)){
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
    void reportReading(String kind,String id,String title) {
        if(live.busy||id==null||id.isEmpty())return;
        live.chooseReport(kind,id,title);
        open(REPORT);
    }
    void report(){
        String target=live.reportTarget;
        if(live.reported){
            space();artwork(1,140,true);center("Report received",27,INK,26);
            center("Thank you for helping us review this edition.",16,MUTED,12);
            space();button("Done",true,24,this::back);return;
        }
        if(target==null){
            label("No edition available",26,INK,28);
            label("Open the item again and try reporting it from there.",16,MUTED,16);
            button("Go back",false,24,this::back);return;
        }
        label("What went wrong?",30,INK,26);
        label("We’ll send the item ID, content and app versions, and your reason for review. We keep an account marker for 30 days to prevent duplicate reports. Your writing stays private.",16,MUTED,16);
        label(live.reportTitle,18,INK,24);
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
    void vote(EditionThought item,boolean yes,LinearLayout row){
        if(book.voted(item)||item.sensitive||live.needsRefresh(currentWindow()))return;
        book.vote(item,yes);
        live.goods.paused(item.id,false);
        String action=yes?"heart":"minus";
        if(!item.thoughtId.isEmpty())live.client.remember(item.id,action);
        row.removeViews(0,2);
        savedVote(row);
    }
}
