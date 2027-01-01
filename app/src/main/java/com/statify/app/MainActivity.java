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
            SAVED="Saved", LINE="Private writing", LOOK="Appearance", PRIVACY="Privacy & history", ALERTS="Notifications", CUSTOM="Personalisation";
    final Handler clock=new Handler(Looper.getMainLooper());
    final Runnable tick=this::editionBoundary;
    final ArrayList<String> stack=new ArrayList<>();
    LiveState live;
    Usage usage;
    SpaceMode universe;
    final ReaderMode subjects=new ReaderMode(this);
    boolean syncChoice=true;
    EditionBook book;
    PauseBook pauses;
    Set<String> selection;
    String page;
    TextView sharedCount;
    HomeEdition homeEdition;
    int historyIndex,homeOffset;
    LinearLayout goodPanel;
    Orbit todayArt;
    ReadingLayer reading;
    private final ReaderGuide guide=new ReaderGuide(this);
    private final WidgetRoute widgetRoute=new WidgetRoute(this);
    private final SavedReadings savedPage=new SavedReadings(this);
    long shownWindow;
    CityLocator locator;
    String cityCheckFor;
    final ActivityResultLauncher<String> locationRequest=registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),this::resumeLocation);
    final ActivityResultLauncher<Intent> locationSettings=registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),ignored->resumeLocation(permitted()));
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
        live.client.refreshOnFirstOpen();
        prefs=live.prefs;
        usage=live.usage;
        book=new EditionBook(prefs);
        pauses=new PauseBook(prefs);
        selection=live.selected;
        universe=new SpaceMode(this);
        getOnBackPressedDispatcher().addCallback(this,new androidx.activity.OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){requestBack();}
        });
        syncChoice=saved==null?prefs.getBoolean(DeviceSync.SAVES,true)||prefs.getBoolean(DeviceSync.WRITING,true):saved.getBoolean("syncChoice",true);
        boolean agreed=Agreement.current(prefs);
        boolean active=agreed&&live.client.active();
        if(!agreed){
            usage.stop();
            stack.add(Agreement.INTRO);
            if(saved!=null&&saved.getBoolean("declined"))stack.add(Agreement.REFUSED);
        }else if(active&&live.waitingForAdmission())stack.add(WELCOME);
        else if(active&&!usage.answered())stack.add(Agreement.ANALYTICS);
        else if(saved!=null && active && live.client.uid().equals(saved.getString("owner"))){
            ArrayList<String> pages=saved.getStringArrayList("pages");
            if(pages!=null)stack.addAll(pages);
            if(stack.contains(ReaderMode.PAGE))subjects.restore(saved);
            if(stack.contains(ReaderGuide.TITLE))guide.restore(saved);
            if(live.reportTarget==null)stack.remove(REPORT);
            if(stack.contains(LINE))live.client.takeWriting(saved.getString("writingKey"),live);
            if(live.writing==null)stack.remove(LINE);
            else readingWriting=saved.getBoolean("readingWriting");

            if(live.chosen==null&&stack.contains(CITY)){stack.clear();stack.add(CITY);}
            if(stack.contains(SAVED))savedPage.restore(saved);
            homeOffset=saved.getInt("offset");historyIndex=saved.getInt("history");
        }
        if(stack.isEmpty())stack.add(active&&City.restore(prefs)!=null?HOME:WELCOME);
        draw(0);
        if(saved==null){
            widgetRoute.accept(getIntent(),false);
            addContentView(new Splash(this),new ViewGroup.LayoutParams(-1,-1));
        }
        if(active && WELCOME.equals(page) && !live.busy)live.loadProfile();
    }
    void agree(){
        if(!Agreement.INTRO.equals(page)||live.busy)return;
        if(!Agreement.accept(prefs,syncChoice)){toast("Couldn’t save your choice. Please try again.");return;}
        live.client.resume();
        live.restore();
        enterAccount();
    }
    private void enterAccount(){
        if(!Agreement.current(prefs)){reset(Agreement.INTRO);return;}
        if(!live.client.active()){reset(WELCOME);return;}
        if(live.waitingForAdmission()){reset(WELCOME);if(!live.busy)live.loadProfile();return;}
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
        if(widgetRoute.accept(intent,true))return;
        if(live.busy||LINE.equals(page)||!currentReminder(intent))return;
        // An exported launch intent may request navigation, never supply Today’s thought.
        if(VisibleThought.id(prefs,currentWindow())==null)live.refresh();
        reset(HOME);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putBoolean("syncChoice",syncChoice);
        out.putBoolean("declined",Agreement.REFUSED.equals(page));
        if(!Agreement.current(prefs))return;
        out.putString("owner",live.client.uid());
        if(LINE.equals(page)){
            out.putString("writingKey",live.client.holdWriting(live.writing,live.draft));
            out.putBoolean("readingWriting",readingWriting);
        }
        out.putStringArrayList("pages",new ArrayList<>(stack));
        if(stack.contains(ReaderGuide.TITLE))guide.save(out);
        if(stack.contains(ReaderMode.PAGE))subjects.save(out);
        out.putInt("offset",HOME.equals(page)?scroll.getScrollY():homeOffset);
        out.putInt("history",historyIndex);
        if(stack.contains(SAVED))savedPage.save(out);
    }
    ZoneId zone(){
        City current=City.restore(prefs);
        return current==null?ZoneId.systemDefault():ZoneId.of(current.zone);
    }
    long currentWindow(){return EditionThought.now(zone());}
    private boolean started, interruptedCheck, deferredDoors;
    private int checkNumber;
    @Override protected void onStart(){
        super.onStart();
        started=true;
        live.listen(this::liveChanged,this::updatePresence);
        live.client.saved.listener=()->{
            if(started && !live.ending && (DeviceSync.PAGE.equals(page)||SAVED.equals(page)))liveChanged();
        };
        live.client.writingBackup.listener=()->{
            if(started&&!live.ending&&reading==null&&(DeviceSync.PAGE.equals(page)||WritingBackup.PAGE.equals(page)||SAVED.equals(page)))liveChanged();
        };
        if(interruptedCheck&&HOME.equals(page))draw(0);
        interruptedCheck=false;
        startReader();
        if(CITY.equals(page)&&live.locating&&locator==null){
            if(permitted())locate(false);
            else{live.locating=false;live.cityIssue=CityLocator.Issue.PERMISSION;draw(0);}
        }
    }
    private void startReader(){
        if(live.ending||!Agreement.current(prefs)||!live.client.active()||!usage.answered()||live.waitingForAdmission())return;
        usage.opened(Visits.date(currentWindow()));
        if(City.restore(prefs)!=null){
            live.visit(currentWindow());
            live.countOpening(currentWindow(),live.backgroundAt>0);
        }
        boolean cold=live.backgroundAt<0;
        live.backgroundAt=0;
        // A completed request may have raced onStop. Apply it even on a short return.
        applyWhenReady();
        checkLibrary(cold,false);
        live.goods.foreground(this::updateGoodThing);
        updateGoodThing();
        if(live.client.active())live.client.flush();
        if(City.restore(prefs)!=null)syncSaves();
        if(HOME.equals(page))live.returning();
        if(!stack.contains(CITY)&&prefs.getBoolean("automatic",false)){
            cityCheckFor=live.client.uid();
            checkCityWhenReady();
        }
    }
    private boolean recheckingDevice;
    void syncSaves(){
        if(live.ending||!live.client.active()||!Agreement.current(prefs)||City.restore(prefs)==null)return;
        if(DeviceSync.blocked(prefs)){
            if(recheckingDevice||prefs.getBoolean(DeviceSync.REMOVED,false))return;
            recheckingDevice=true;
            String reader=live.client.uid();
            live.client.devices(this,"syncDevices",null).addOnCompleteListener(task->{
                recheckingDevice=false;
                if(!task.isSuccessful()||live.ending||!live.client.active()||!reader.equals(live.client.uid())
                        ||isDestroyed()||isFinishing())return;
                try{DeviceSync.status(prefs,task.getResult());}catch(IllegalArgumentException invalid){return;}
                if(!DeviceSync.blocked(prefs)){syncSaves();live.client.flush();}
            });
            return;
        }
        live.client.saved.connect();
        live.client.writingBackup.refresh();
    }
    private boolean checkingWords,fetchingWords;
    private long checkedAt=-1,checkedWindow=-1;
    private String checkedReader;
    private TextView refreshControl;
    private void editionBoundary(){
        universe.fetch();
        if(idleToday()||ReaderGuide.TITLE.equals(page))draw(0);
        checkLibrary(false,false);
        schedule();
    }
    private void checkLibrary(boolean cold,boolean manual){
        if(!started||live.ending||!live.client.active()||!Agreement.current(prefs)||!usage.answered())return;
        if(manual)subjects.fetch(true);
        String user=live.client.uid();
        long window=currentWindow();
        if(!manual&&checkedAt>=0&&user.equals(checkedReader)&&window==checkedWindow
                &&SystemClock.elapsedRealtime()-checkedAt<60_000)return;
        if(!live.client.networkLibrary()){
            if(manual)toast("Offline. Your saved readings are still available.");
            return;
        }
        if(fetchingWords&&user.equals(checkedReader)&&window==checkedWindow)return;
        fetchingWords=true;
        checkedReader=user;
        checkedWindow=window;
        int check=cold&&idleToday()?beginWordCheck():++checkNumber;
        updateRefreshControl();
        OnlineLibrary.refresh(live.client,complete->{
            if(check!=checkNumber||isDestroyed()||isFinishing())return;
            fetchingWords=false;
            checkedAt=complete?SystemClock.elapsedRealtime():-1;
            if(complete&&started&&City.restore(prefs)!=null&&!WritingBackup.enabled(prefs))
                live.client.writingBackup.refresh();
            updateRefreshControl();
            if(manual&&started&&OPTIONS.equals(page))toast(complete?"Readings are up to date.":"Couldn’t check for updates. Try again when connected.");
            finishWords(check,true);
        });
    }
    private boolean readingPage(){
        return HOME.equals(page)||SAVED.equals(page)||ReaderGuide.TITLE.equals(page);
    }
    private boolean applyWhenReady(){
        if(!started||live.busy||live.ending||reading!=null||!readingPage()||!OnlineLibrary.apply(this))return false;
        live.libraryChanged();
        redrawReader();
        return true;
    }
    private void redrawReader(){
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        if(SAVED.equals(page))savedPage.offset=scroll.getScrollY();
        draw(0);
    }
    int beginWordCheck(){
        final int check=++checkNumber;
        checkingWords=true;draw(0);
        clock.postDelayed(()->finishWords(check,false),1800);
        return check;
    }
    void finishWords(int check,boolean loaded) {
        // The timer releases the placeholder. Only a new generation invalidates a result.
        if(check!=checkNumber||(!loaded&&!checkingWords)||isDestroyed()||isFinishing())return;
        boolean waiting=checkingWords;
        checkingWords=false;
        if(loaded&&applyWhenReady())return;
        if(started&&reading==null&&!live.busy&&waiting&&HOME.equals(page))redrawReader();
    }
    @Override protected void onStop(){
        widgetRoute.cancel();
        started=false;
        interruptedCheck=checkingWords;
        fetchingWords=false;
        updateRefreshControl();
        checkNumber++;
        checkingWords=false;
        if(!isChangingConfigurations())live.backgroundAt=SystemClock.elapsedRealtime();
        live.goods.background(isChangingConfigurations());
        if (goodPanel != null && reading==null) goodPanel.removeAllViews();
        boolean resumeCity=CITY.equals(page)&&live.locating;
        live.client.saved.listener=null;
        live.client.writingBackup.listener=null;
        live.listen(null,null);cancelLocation();
        live.locating=resumeCity;
        super.onStop();
    }
    void liveChanged(){
        if(isFinishing()||isDestroyed())return;
        LiveState.Destination target=live.destination;live.destination=null;
        if(target!=null){
            switch(target){
                case AUTHENTICATED:enterAccount();return;
                case FIRST_READING:
                    live.visit(currentWindow());
                    stack.clear();stack.add(HOME);stack.add(ReaderGuide.TITLE);
                    draw(1);schedule();syncSaves();return;
                case HOME:live.visit(currentWindow());if(universe.returned())return;reset(HOME);schedule();syncSaves();return;
                case WELCOME:
                    checkNumber++;checkingWords=fetchingWords=false;checkedReader=null;checkedAt=-1;
                    savedPage.reset();live.drawVisit=null;homeEdition=null;
                    getIntent().removeExtra("editionId");
                    reset(Agreement.INTRO);return;
                case CITY:reset(CITY);universe.fetch();return;
                case TOPICS:open(TOPICS);return;
                case REVIEW:stack.add(CITY);draw(1);return;
                case SETUP:open(INTRO);return;
            }
        }
        // Keep the opening illustration steady while the current edition is fetched.
        if(ReaderGuide.TITLE.equals(page)&&guide.canStay())return;
        // Never replace private writing during background account requests.
        if(LINE.equals(page))return;
        if(SAVED.equals(page)){
            if(reading!=null&&live.client.active()){bookmarkChanged();return;}
            savedPage.offset=scroll.getScrollY();
        }
        if(reading!=null&&homeEdition!=null&&homeEdition.current())return;
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        draw(0);
    }
    void schedule(){
        clock.removeCallbacks(tick);
        ZonedDateTime now=ZonedDateTime.now(zone());
        ZonedDateTime next=Edition.nextAt(now);
        long delay=Duration.between(now,next).toMillis();
        EditionThought shown=live.current;
        if(idleToday()&&shown!=null&&shown.window==currentWindow())delay=Math.min(delay,shown.expiresMs-now.toInstant().toEpochMilli());
        clock.postDelayed(tick,Math.max(100,delay+100));
    }
    @Override protected void onResume(){
        super.onResume();
        universe.resume();
        if(live.ending||!Agreement.current(prefs)||!live.client.active()||!usage.answered()||live.waitingForAdmission())return;
        if(ALERTS.equals(page)||((idleToday()||ReaderGuide.TITLE.equals(page))&&
                (shownWindow!=currentWindow()||live.needsRefresh(currentWindow()))))draw(0);
        pauses.migrate();
        ReleasedWriting.clean(this,prefs);
        live.client.writingBackup.retry();
        schedule();
        widgetRoute.ready();
    }
    @Override public void onUserInteraction(){
        super.onUserInteraction();
        widgetRoute.cancel();
    }
    @Override protected void onPause(){universe.pause();clock.removeCallbacks(tick);super.onPause();}
    void open(String target){
        if(live.busy)return;
        if(OPTIONS.equals(target))usage.record(Usage.Action.SETTINGS);
        else if(LOOK.equals(target))usage.record(Usage.Action.APPEARANCE);
        else if(ALERTS.equals(target))usage.record(Usage.Action.ALERTS);
        live.message="";
        if(HOME.equals(page))homeOffset=scroll.getScrollY();
        if(SAVED.equals(page))savedPage.offset=scroll.getScrollY();
        if(CITY.equals(target))cancelLocation();
        if(CITY.equals(target)||CUSTOM.equals(target)||ALERTS.equals(target))live.restore();
        stack.add(target);draw(1);
    }
    void reset(String target){
        if(!HOME.equals(target)||live.locating)cancelLocation();
        stack.clear();stack.add(target);homeOffset=historyIndex=0;draw(WELCOME.equals(target)?0:1);
    }
    AlertDialog leaveWriting;
    private void requestBack(){
        if(universe.skip())return;
        if(reading!=null){reading.close();return;}
        if(ReaderGuide.TITLE.equals(page)&&guide.previous())return;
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
        guide.detach();
        universe.destroy();
        if(reading!=null)reading.dispose();
        if(leaveWriting!=null)leaveWriting.dismiss();
        if(isFinishing()&&LINE.equals(page))live.client.forgetWriting();
        super.onDestroy();
    }
    void back(){
        if(OPTIONS.equals(page)||LOOK.equals(page)||ALERTS.equals(page))usage.record(Usage.Action.BACK);
        if(live.busy)return;
        if(stack.size()<2){finish();return;}
        if(CITY.equals(page))cancelLocation();
        if(REPORT.equals(page))live.chooseReport(null);
        boolean closingLine=LINE.equals(page)||WritingBackup.PAGE.equals(page);
        if(closingLine){live.client.forgetWriting();live.writing=null;live.draft=null;}
        live.message="";
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(stage.getWindowToken(),0);
        stack.remove(stack.size()-1);draw(closingLine?0:-1);
    }
    void draw(int direction){
        refreshControl=null;
        if(reading!=null)reading.dispose();
        if(ReaderGuide.TITLE.equals(page))guide.detach();
        page=stack.get(stack.size()-1);
        if(!stack.contains(ReaderGuide.TITLE))guide.reset();
        if(started&&readingPage()&&!live.busy&&!live.ending&&OnlineLibrary.apply(this))live.libraryChanged();
        boolean secure=LINE.equals(page)||WritingBackup.PAGE.equals(page)||DeviceSync.DEVICES.equals(page);
        if(secure)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(!secure);
        goodPanel=null;
        sharedCount=null;
        begin();
        try { universe.prepare(); } catch(RuntimeException | OutOfMemoryError unavailable) { universe.fallback(); }
        subjects.prepare();
        if(SAVED.equals(page)&&!subjects.immersive())HomeEdition.sky(this);
        if(!HOME.equals(page)&&!WELCOME.equals(page)&&!Agreement.screen(page)&&!ReaderGuide.TITLE.equals(page)){
            LinearLayout bar=pinHeader(PROFILE.equals(page)&&universe.inside()?"Your sky":page,stack.size()>1?this::requestBack:null);
            if(SAVED.equals(page))savedPage.header(bar);
            if(City.restore(prefs)==null){
                if(stack.size()==1){
                    TextView out=type("Sign out",15,INK,true);out.setGravity(Gravity.CENTER);
                    out.setMinWidth(dp(85));out.setMinHeight(dp(48));bar.addView(out,-2,-2);click(out,()->confirmAccount(false));
                }else bar.addView(type(TOPICS.equals(page)?"2 / 3":"3 / 3",14,MUTED,false));
            }
        }
        if(!live.message.isEmpty()&&!WELCOME.equals(page)&&!ReaderGuide.TITLE.equals(page))label(live.message,15,MUTED,16);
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
            case ReaderMode.PAGE:subjects.reading();break;
            case SpaceMode.FACT:case SpaceMode.FAR:universe.reading();break;
            case REPORT:report();break;
            case PROFILE:profile();break;
            case SAVED:savedPage.show(savedThoughts());break;
            case LINE:writeLine();break;
            case WritingBackup.PAGE:new WritingSettings(this).draw();break;
            case OPTIONS:settings();break;
            case ReaderGuide.TITLE:guide.show();break;
            case LOOK:appearance();break;
            case PRIVACY:privacy();break;
            case DeviceSync.PAGE:syncPage();break;
            case DeviceSync.DEVICES:new DeviceSettings(this).show();break;
            case ALERTS:alerts();break;
            case CUSTOM:personalisation();break;
            default:throw new IllegalStateException(page);
        }
        if(HOME.equals(page)||LINE.equals(page)||PROFILE.equals(page))pinSupport();
        mount(direction,HOME.equals(page)?homeOffset:SAVED.equals(page)?savedPage.offset:0);
        universe.drawn();
        widgetRoute.ready();
        checkCityWhenReady();
        if(!secure)getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(HOME.equals(page)&&getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
            schedule();
    }
    boolean linking;
    void welcome(){
        HomeEdition.sky(this);
        mark(row(22),33);
        space();
        ReaderGuide.welcome(this);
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
            lp.setMargins(dp(24),dp(13),dp(24),0);body.addView(google,lp);
            click(google,()->live.signIn(this));
            button("Link device",false,10,()->PhoneLink.show(this));
            if(!Agreement.existing(prefs))button("Restore from backup",false,8,()->confirmMove(true));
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
        cityCheckFor=null;
        if(locator!=null){locator.cancel();locator=null;}
        live.locating=false;
    }
    private boolean idleToday(){
        return HOME.equals(page)&&reading==null&&!live.busy;
    }
    private boolean canFollowCity(String reader){
        return started&&!live.ending&&live.client.active()&&reader.equals(live.client.uid())&&
                Agreement.current(prefs)&&usage.answered()&&prefs.getBoolean("automatic",false);
    }
    private void checkCityWhenReady(){
        if(cityCheckFor==null||!idleToday())return;
        String reader=cityCheckFor;
        cityCheckFor=null;
        if(!canFollowCity(reader))return;
        if(permitted())locate(true);
        else live.cityIssue=CityLocator.Issue.PERMISSION;
    }
    void automaticCity(String reader,NearbyCity.Match match){
        if(match==null||!canFollowCity(reader))return;
        // Never move the clock under a reader. Retry on Today using a fresh
        // foreground check instead of retaining a location while they read.
        if(!idleToday()){cityCheckFor=reader;return;}
        if(permitted())live.nearby(match,true);
    }
    void resumeLocation(boolean granted){
        if(!CITY.equals(page)||live.busy||live.ending||!live.client.active()||!Agreement.current(prefs))return;
        if(granted&&permitted()){
            if(started)locate(false);
            else live.locating=true; // A settings result may arrive during super.onStart().
        }else{
            cancelLocation();
            live.cityIssue=CityLocator.Issue.PERMISSION;
            live.results.clear();live.message="";draw(0);
        }
    }
    private void openLocationSettings(boolean permission){
        Intent intent=permission ? new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package",getPackageName(),null)) : new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        try{locationSettings.launch(intent);}
        catch(ActivityNotFoundException unavailable){toast("Open Location in Android settings, then try again.");}
    }
    void locate(boolean automatic){
        if(!permitted()){if(!automatic)locationRequest.launch(Manifest.permission.ACCESS_COARSE_LOCATION);return;}
        cancelLocation();
        if(!automatic){
            live.cityIssue=null;
            live.locating=true;live.message="";live.results.clear();draw(0);
        }
        String reader=live.client.uid();
        locator=CityLocator.start(this,(match,issue)->{
            locator=null;live.locating=false;
            if(!started||live.ending||!live.client.active()||!reader.equals(live.client.uid()))return;
            if(automatic&&!canFollowCity(reader))return;
            if(!automatic&&(!CITY.equals(page)||live.busy))return;
            live.cityIssue=permitted()?issue:CityLocator.Issue.PERMISSION;
            if(automatic){
                // An older fix may help at confirmation, but must never move a clock.
                if(live.cityIssue==null)automaticCity(reader,match);
                else if(PROFILE.equals(page))draw(0);
            }else if(match==null||live.cityIssue==CityLocator.Issue.PERMISSION)draw(0);
            else live.nearby(match,false);
        });
    }
    void cityChoices(){
        for(City city:live.results){
            option(city.display(),city.zone.replace('_',' '),()->{
                live.chosen=city;
                open(City.restore(prefs)==null?TOPICS:INTRO);
            });
        }
    }
    void city(){
        rise(label("Where are you?",34,INK,24),25);
        label("Your city sets the clock for morning and evening. Statify receives the city you confirm and its country, never your coordinates.",16,MUTED,14);
        if(live.cityIssue!=null){
            boolean permission=live.cityIssue==CityLocator.Issue.PERMISSION;
            if(live.cityIssue==CityLocator.Issue.OLDER&&live.results.isEmpty())
                label("No current position. Try again or search by name.",15,INK,14);
            else label(live.cityIssue.message,15,INK,14);
            if(permission||live.cityIssue.openLocationSettings())
                option(permission?"Open app permissions":"Open location settings","",()->openLocationSettings(permission));
        }
        if(live.automatic&&!live.results.isEmpty()){
            label(live.results.size()==1?"Nearest city":"Nearest city first. Choose the right one.",18,INK,18);
            cityChoices();
        }
        String locateLabel="Use approximate location";
        TextView locateButton=button(live.locating?"Finding your city…":locateLabel,true,24,()->locate(false));
        locateButton.setEnabled(!live.locating);
        label("Android can use Google Location Accuracy, Wi-Fi and mobile networks. Statify matches nearby cities on your phone. Confirm one to follow clear matches when you open the app, or search to keep a fixed city.",14,MUTED,10);
        if(prefs.getBoolean("automatic",false))option("Keep this city manually",prefs.getString("city",""),()->{
            cancelLocation();
            prefs.edit().putBoolean("automatic",false).apply();live.automatic=false;live.cityIssue=null;back();
        });
        divider(22);
        label("Or choose a city manually",19,INK,20);
        EditText input=new EditText(this);
        input.setSingleLine();input.setTextSize(17);input.setTextColor(INK);input.setHintTextColor(MUTED);
        input.setMinHeight(dp(48));input.setHint("City name");input.setText(live.query);input.setTypeface(regular);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence text,int start,int before,int count){}
            @Override public void afterTextChanged(Editable text){
                if(!CITY.equals(page)||!input.isAttachedToWindow())return;
                live.query=text.toString();
                if(!live.locating)return;
                cancelLocation();
                locateButton.setText(locateLabel);
                locateButton.setEnabled(true);
            }
        });
        LinearLayout line=row(10);flex(line,input);
        Runnable search=()->{
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
            cancelLocation();
            live.automatic=false;
            live.search(input.getText().toString().trim(),"",false);
        };
        input.setOnEditorActionListener((v,action,event)->{
            if(action!=EditorInfo.IME_ACTION_SEARCH)return false;
            search.run();return true;
        });
        TextView go=type("Search",16,INK,true);go.setMinWidth(dp(75));go.setMinHeight(dp(52));line.addView(go,-2,-2);go.setGravity(Gravity.CENTER);click(go,search);
        if(!live.automatic)cityChoices();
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
        Set<String> available=new HashSet<>(ThoughtLibrary.categories(this));
        List<String> options=new ArrayList<>(Arrays.asList(categories));
        List<String> names=new ArrayList<>(Arrays.asList(labels));
        TextView[] spaceChip=new TextView[1];
        if(universe.chip()){
            options.add(5,SpaceFacts.TOPIC);names.add(5,"Space");available.add(SpaceFacts.TOPIC);
        }
        subjects.addChoices(options,names,available);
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
            universe.continueWith(spaceChip[0],()->{
                if(editing)back();else open(INTRO);
            });
        });
        if(!editing)button("Skip for now",false,10,()->{
            selection.clear();live.sync=false;live.style="";open(INTRO);
        });
        Runnable update=()->{
            count.setText(selection.isEmpty()?"Choose a category":selection.size()+" selected");
            next.setEnabled(!selection.isEmpty());next.setAlpha(selection.isEmpty()?.35f:1f);
        };
        int[] sizes={20,18,19,17,20,18,16,17,18,16};
        for(int j=0;j<options.size();j++){
            String item=options.get(j);
            if(!available.contains(item))continue;
            int normal=j-(spaceChip[0]==null?0:1);
            TextView chip=type(names.get(j),sizes[normal % sizes.length],INK,true);
            if(SpaceFacts.TOPIC.equals(item))spaceChip[0]=chip;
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
        homeEdition=null;
        deferredDoors=false;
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
        try {
            if(subjects.home()||universe.home()){
                if(Agreement.current(prefs)&&live.client.active()&&usage.answered())live.visit(shownWindow);
                body=root;
                if(started)live.countOpening(shownWindow,false);
                return;
            }
        }catch(RuntimeException | OutOfMemoryError failure){
            universe.fallback();home();return;
        }
        HomeEdition.sky(this);
        if(checkingWords){space();center("One moment…",16,MUTED,0);space();body=root;return;}
        if(started)live.countOpening(shownWindow,false);
        EditionThought shown=live.get(shownWindow);
        LinearLayout top=pinHeader(null,null);
        ProfileAvatar profile=new ProfileAvatar(this,true);
        click(profile,()->open(PROFILE));
        top.addView(profile,dp(48),dp(48));
        icon(top,"Settings",Glyph.SETTINGS,()->open(OPTIONS));
        if(shown==null&&(live.waiting||live.busy)){
            space();center("One moment…",18,MUTED,12);space();body=root;return;
        }

        if(Agreement.current(prefs)&&live.client.active()&&usage.answered()) live.visit(shownWindow);
        homeEdition=new HomeEdition(this,shown);
        homeEdition.draw();
        body=root;
        List<EditionThought> past=EditionThought.earlier(prefs,shownWindow);
        if(past.isEmpty())return;

        LinearLayout panel=column();panel.setBackgroundColor(GRAY);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(panel.getMinimumHeight()!=b-t)panel.setMinimumHeight(b-t);
        });
        LinearLayout more=row(0);more.setGravity(Gravity.CENTER);more.setMinimumHeight(dp(72));
        more.addView(type("Earlier editions  ",14,MUTED,true));
        more.addView(new Glyph(this,DOWN,MUTED,16),dp(20),dp(22));
        ScrollView host=scroll;
        click(more,()->{
            usage.record(Usage.Action.EARLIER);
            int anchor=panel.getTop()+host.getPaddingTop();
            if(motion())host.smoothScrollTo(0,anchor);else host.scrollTo(0,anchor);
        });
        body=root;
        root.addView(panel,-1,-2);
        historyIndex=Math.min(historyIndex,past.size()-1);
        history(panel,past,0);
    }
    private void chooseGoodThing(boolean yes) {
        live.goods.choose(yes);
        schedule();
    }

    private void updateGoodThing(){
        deferredDoors=reading!=null;
        if(ReaderGuide.TITLE.equals(page))guide.refreshCard();
        if(!deferredDoors&&homeEdition!=null){
            homeEdition.doors();
            widgetRoute.ready();
        }
    }
    void bookmarkChanged(){
        if(SAVED.equals(page))savedPage.changed=true;
    }
    void readingClosed(){
        checkCityWhenReady();
        if(applyWhenReady())return;
        if(started&&idleToday()&&shownWindow!=currentWindow()){draw(0);return;}
        if(SAVED.equals(page)&&savedPage.changed){
            savedPage.offset=scroll.getScrollY();
            draw(0);
            return;
        }
        if(deferredDoors&&started&&(HOME.equals(page)||ReaderGuide.TITLE.equals(page)))updateGoodThing();
    }

    boolean reportable(EditionThought shown){
        return shown!=null&&!OnlineLibrary.hidden("thought",shown.thoughtId);
    }
    void bindReflection(TextView quote, Orbit orbit, String[] reflection){
            click(quote,()->{
                if(reading!=null||live.busy||homeEdition==null||!homeEdition.current())return;
                HomeEdition bound=homeEdition;
                Runnable write=()->{if(bound.current())startWriting(bound.item());else reset(HOME);};
                reading=new ReadingLayer(this,quote,reflection==null?"Thought":"Reflection");
                if(reflection==null){
                    reading.thought(orbit,quote,write);
                    if(bound.canShare())usage.record(Usage.Action.THOUGHT);
                }
                else{
                    reading.reflect(orbit,reflection,write);
                    usage.record(Usage.Action.REFLECTION);
                }
            });
            androidx.core.view.ViewCompat.replaceAccessibilityAction(quote,
                androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                reflection==null?"Open thought":"Open reflection",(view,args)->view.performClick());
    }
    void reflectionActions(LinearLayout row){
        if(homeEdition!=null)homeEdition.actions(row);
    }

    void updatePresence(){
        if(!HOME.equals(page)||sharedCount==null)return;
        Integer count=LiveState.visibleCount(live.count);
        sharedCount.setText(count==null?"":count+" accounts opened this edition");
        sharedCount.setVisibility(count==null?View.GONE:View.VISIBLE);
    }
    TextView pill(String title,boolean primary,Runnable action){
        TextView item=type(title,15,primary?PAPER:INK,true);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(8),dp(12),dp(8),dp(12));item.setMinHeight(dp(52));
        item.setBackground(capsule(primary?INK:GRAY,0));item.setClipToOutline(true);
        click(item,action);
        return item;
    }
    private boolean readingWriting;
    void readWriting(PauseBook.Item item){
        if(!SAVED.equals(page)||!live.client.active()||live.busy||reading!=null)return;
        PauseBook.Item current=pauses.item(item.edition,item.thoughtId,item.text);
        if(current.line.isEmpty()){draw(0);return;}
        showWriting(current.bookmark(item.saved),true);
    }
    void startWriting(PauseBook.Item item){showWriting(item,false);}
    private void showWriting(PauseBook.Item item,boolean readOnly){
        if(live.busy||!live.client.active())return;
        readingWriting=readOnly;
        live.client.forgetWriting();live.writing=item;live.draft=null;open(LINE);
    }
    void savedVote(LinearLayout row){
        TextView receipt=type("  ✓  Rated",13,MUTED,false);
        receipt.setContentDescription("Feedback saved");
        row.addView(receipt,0);
    }
    PauseBook.Item changeBookmark(PauseBook.Item item,boolean save){
        PauseBook.Item updated;
        try{updated=new SavedShelf(live.client).bookmark(item,save);}
        catch(IllegalStateException locked){toast("Couldn’t change this bookmark. Try again.");return null;}
        if(save&&!ReaderCatalog.id(item.thoughtId))live.goods.paused(item.edition,false);
        if(item.tracksEdition()||(!save&&item.publicId(this).equals(live.syncedSaves.get(item.edition)))){
            if(!save)live.syncedSaves.remove(item.edition);
            live.client.remember(item.edition,save?"save":"unsave");
        }
        return updated;
    }
    void saveControl(LinearLayout row,PauseBook.Item item){saveControl(row,item,null);}
    void saveControl(LinearLayout row,PauseBook.Item item,HomeEdition bound){
        boolean marked=live.client.saved.marked(item);
        Glyph mark=icon(row,marked?"Remove saved thought":"Save thought",Glyph.SAVE,()->{
            if(ReaderCatalog.id(item.thoughtId)&&ReaderCatalog.find(this,item.thoughtId)==null){reset(HOME);return;}
            if(bound!=null&&!bound.current()){reset(HOME);return;}
            if(!live.client.active()||live.ending)return;
            boolean save=!marked;
            PauseBook.Item updated=changeBookmark(item,save);
            if(updated==null)return;
            toast(save?"Thought saved":"Removed from saved thoughts");
            if(reading!=null){
                row.removeAllViews();
                if(SAVED.equals(page)){
                    bookmarkChanged();
                    reading.savedActions(row,updated);
                }else reflectionActions(row);
            }else liveChanged();
        });
        if(marked)mark.p.setStyle(android.graphics.Paint.Style.FILL_AND_STROKE);
    }
    void history(LinearLayout panel,List<EditionThought> entries,int direction){
        LinearLayout main=body;
        panel.removeAllViews();body=panel;
        LinearLayout header=row(20);
        flex(header,type("History",28,INK,true));
        header.addView(type((historyIndex+1)+" / "+entries.size(),14,MUTED,false));
        icon(header,"More recent",Glyph.BACK,()->{
            if(historyIndex>0){usage.record(Usage.Action.EDITION_STEP);historyIndex--;history(panel,entries,-1);}
        }).setAlpha(historyIndex>0?1f:.25f);
        icon(header,"Older edition",RIGHT,()->{
            if(historyIndex+1<entries.size()){usage.record(Usage.Action.EDITION_STEP);historyIndex++;history(panel,entries,1);}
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
        click(up,()->{usage.record(Usage.Action.TODAY);if(motion())scroll.smoothScrollTo(0,0);else scroll.scrollTo(0,0);});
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
        choice("Match device",!prefs.contains("dark"),()->{usage.record(Usage.Action.THEME);prefs.edit().remove("dark").apply();draw(0);});
        for(boolean night:new boolean[]{false,true})
            choice(night?"Dark":"Light",prefs.contains("dark")&&dark==night,()->{usage.record(Usage.Action.THEME);prefs.edit().putBoolean("dark",night).apply();draw(0);});
        group("Movement");
        switchOption("Animate artwork",()->prefs.getBoolean("motion",true),()->{usage.record(Usage.Action.MOTION);toggle("motion");});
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
        if(subjects.immersive())subjects.profile();else if(universe.inside())universe.profile();else artwork(2,120,true);
        label("Your day in "+live.chosen.city,31,INK,10);
        label("6 am and 6 pm. Each edition follows "+live.chosen.zone.replace('_',' ')+" time.",16,MUTED,14);
        divider(20);
        if(live.sync)option("Thought style",styleLabel(),this::chooseStyle);
        if(City.restore(prefs)==null)
            label("Manage bookmarks and encrypted writing in Settings → Saved & sync. Cloud history is separate.",14,MUTED,12);
        reminders();
        space();
        button("See my edition",true,20,this::save);
    }
    String styleLabel(){
        return live.style.isEmpty()?"Auto":live.style.substring(0,1).toUpperCase(Locale.ROOT)+live.style.substring(1);
    }
    void reminders(){
        switchOption("Edition reminders",()->live.reminders,()->{usage.record(Usage.Action.REMINDER);live.reminders=!live.reminders;draw(0);});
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
        group("What matters to you");
        switchOption("Sync categories",()->live.sync,()->{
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
    private Collection<PauseBook.Item> savedThoughts(){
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
            // Carry a known display restriction forward before an expired edition
            // is evicted. Never copy a cloud-only row into the device note store.
            String id=item.publicId(this);
            if(!item.quoteOnly&&!id.isEmpty()&&SavedThought.knownSensitive(prefs,item,id)){
                item=item.restrict();
                pauses.store(item);
            }
            // A matching cloud bookmark and a device-only note are independent.
            // Keep the local words and their time even when only the cloud has the bookmark.
            items.put(item.key(),items.containsKey(item.key())?item.bookmark(true):item);
        }
        return items.values();
    }

    private void readKeptWriting(PauseBook.Item item,String title){
        String date=DateTimeFormatter.ofPattern("d MMMM uuuu",Locale.ENGLISH).format(item.writingDate());
        String time=item.keptAt==null?period[Integer.parseInt(item.edition.substring(11))]+" edition":
                DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH).format(item.keptAt);
        label(date+"  ·  "+time,15,MUTED,22);
        // LINE already blocks screenshots and recents. No text, view state or gestures
        // from this reader should enter system suggestions, Saved or a share image.
        TextView words=label(item.line,19,INK,22);
        words.setLineSpacing(0,1.38f);
        words.setSaveEnabled(false);
        words.setSaveFromParentEnabled(false);
        words.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(Build.VERSION.SDK_INT>=30)
            words.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        words.setTextClassifier(android.view.textclassifier.TextClassifier.NO_OP);
        if(title!=null){
            divider(24);
            label("The thought you wrote about",14,MUTED,18);
            label(title,20,INK,10);
        }
        button("Edit writing",true,24,()->{
            if(live.writing!=item||!live.client.active())return;
            readingWriting=false;
            draw(0);
        });
    }

    void writeLine(){
        PauseBook.Item item=live.writing;
        String title=item.title(this);
        if(readingWriting&&!item.line.isEmpty()){readKeptWriting(item,title);return;}
        label(title==null?"Private writing":title,23,INK,20);
        subjects.writing(item);
        label(universe.inside()?"Keep as a star saves your words in Saved. Let it drift gives you 24 hours to recover them on this phone in Writing & backup.":"Keep it saves your words in Saved. Let it go keeps an encrypted copy only on this phone for 24 hours. Recover or erase it in Settings → Saved & sync → Writing & backup.",14,MUTED,14);
        if(DeviceSync.active(prefs,DeviceSync.WRITING)){
            label(live.client.writingBackup.needsKey()?"Restore your key in Saved & sync to unlock encrypted writing.":
                    "Kept writing syncs with end-to-end encryption. Save your key in Saved & sync before signing out.",14,MUTED,10);
        }
        if(live.client.history.enabled()&&item.tracksEdition())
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
        if(widgetRoute.focusWriting()){
            line.requestFocus();
            line.post(()->androidx.core.view.WindowCompat.getInsetsController(getWindow(),line)
                    .show(androidx.core.view.WindowInsetsCompat.Type.ime()));
        }
        TextView count=label("",13,MUTED,8);
        TextView warning=label("Couldn’t save this change. Your words are still here. Please try again.",15,INK,10);
        warning.setVisibility(View.GONE);
        warning.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        LinearLayout choices=row(18);
        TextView save=pill(universe.inside()?"Keep as a star":"Keep it",true,()->{
            PauseBook.Item updated=writingTarget(item).write(line.getText().toString(),LocalDateTime.now(zone()));
            if(updated.line.isEmpty())return;
            if(!storeWriting(updated,warning))return;
            if(item.line.isEmpty()&&stack.contains(SAVED))savedPage.writingKept(updated);
            recordPause(item,true);
            back();
        });
        TextView release=pill(universe.inside()?"Let it drift":"Let it go",false,()->{
            if(PauseBook.clean(line.getText().toString()).isEmpty())return;
            Runnable discard=()->{
                if(!live.client.active()||!pauses.release(writingTarget(item),line.getText().toString(),System.currentTimeMillis())){
                    warning.setVisibility(View.VISIBLE);
                    return;
                }
                ReleasedWriting.clean(this,prefs);
                live.client.writingBackup.retry();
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
            else confirmRemoval("Let this writing go?","This removes the kept version. Recover these words for 24 hours on this phone. Your bookmark stays.",discard);
        });
        flex(choices,save);choices.addView(new View(this),dp(10),1);flex(choices,release);
        Runnable update=()->{
            boolean ready=!line.getText().toString().trim().isEmpty();
            save.setEnabled(ready);save.setAlpha(ready?1f:.4f);
            release.setEnabled(ready);release.setAlpha(ready?1f:.4f);
            subjects.writingProgress(line.length());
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
                    if(!storeWriting(writingTarget(item).write(""),warning))return;
                    if(item.tracksEdition())live.client.remember(item.edition,"eraseLine");
                    back();
                }));
    }
    // A cloud response can change a bookmark while the private editor stays open.
    private PauseBook.Item writingTarget(PauseBook.Item item){
        return item.bookmark(pauses.item(item.edition,item.thoughtId,item.text).saved);
    }
    private boolean storeWriting(PauseBook.Item item,TextView warning){
        if(live.client.active()&&pauses.storeWriting(item)){live.client.writingBackup.retry();return true;}
        warning.setVisibility(View.VISIBLE);
        warning.post(()->warning.requestRectangleOnScreen(new android.graphics.Rect(0,0,warning.getWidth(),warning.getHeight())));
        return false;
    }
    void recordPause(PauseBook.Item item,boolean kept){
        if(!ReaderCatalog.id(item.thoughtId))live.goods.paused(item.edition,!kept);
        live.pausedDate=item.edition.substring(0,10);
        if(item.tracksEdition())live.client.remember(item.edition,kept?"wrote":item.line.isEmpty()?"pause":"eraseLine");
    }
    private AlertDialog.Builder warnBeforeErase(AlertDialog.Builder builder,String explanation){
        return warnBeforeErase(builder,explanation,false);
    }
    private AlertDialog.Builder warnBeforeErase(AlertDialog.Builder builder,String explanation,boolean remember){
        WritingBackup backup=live.client.writingBackup;
        if(backup.waiting()||live.client.saved.pending())
            explanation+="\n\nWait for sync to finish before leaving.";
        if(WritingBackup.enabled(prefs)){
            explanation+=remember
                    ?"\n\nThis phone keeps your key protected for your next sign-in. Save a copy too. If you lose this phone or clear its storage without another linked phone, you could permanently lose access to your writing."
                    :"\n\nThis removes your local key. Without a copy or another linked phone with the key, you will permanently lose access to your encrypted writing.";
            if(backup.keyAvailable()){
                String reader=live.client.uid();
                builder.setNeutralButton("Show key",(dialog,index)->{
                    if(!reader.equals(live.client.uid()))return;
                    try{KeyTransfer.show(this,backup.recoveryKey());}
                    catch(Exception unavailable){toast("Couldn’t open your key. Check sync and try again.");}
                });
            }
        }
        return builder.setMessage(explanation);
    }
    void confirmRemoval(String title,String explanation,Runnable confirmed){
        confirmRemoval(title,explanation,false,confirmed);
    }
    void confirmRemoval(String title,String explanation,boolean erasesKey,Runnable confirmed){
        String owner=live.client.uid();
        AlertDialog.Builder builder=new AlertDialog.Builder(this,dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(title).setNegativeButton("Cancel",null);
        if(erasesKey)warnBeforeErase(builder,explanation);
        else builder.setMessage(explanation);
        builder.setPositiveButton("Delete",(dialog,index)->{
                    if(live.client.active()&&owner.equals(live.client.uid()))confirmed.run();
                }).show();
    }
    void openSaved(){
        savedPage.reset();
        syncSaves();
        open(SAVED);
        if(live.client.history.enabled())live.refreshBookmarks();
    }
    void profile(){
        if(subjects.immersive())subjects.profile();else if(universe.inside())universe.profile();
        LinearLayout.LayoutParams portrait=new LinearLayout.LayoutParams(dp(80),dp(80));
        portrait.gravity=Gravity.CENTER_HORIZONTAL;
        portrait.topMargin=dp(20);
        body.addView(new ProfileAvatar(this,false),portrait);
        center(live.client.name(),29,INK,12);
        long created=live.client.createdAt();
        if(created>0)center("With Statify since "+DateTimeFormatter.ofPattern("MMMM uuuu",Locale.ENGLISH)
                .format(Instant.ofEpochMilli(created).atZone(zone())),15,MUTED,8);
        int count=Visits.count(prefs);
        center(count+(count==1?" day here":" days here"),17,INK,10);
        City current=City.restore(prefs);
        if(current!=null)center(current.display(),15,MUTED,6);
        divider(24);
        option(SAVED,"Includes writing",this::openSaved);
        option(CITY,!prefs.getBoolean("automatic",false)?"Manual":
                live.cityIssue==null?"Automatic":"Check location",()->open(CITY));
        option(CUSTOM,"",()->open(CUSTOM));
        option("Move to a new phone","",()->confirmMove(false));
        button("Sign out",false,24,()->confirmAccount(false));
        center("Switching phones? Prepare a move before signing out.",14,MUTED,16);
        option("Delete account","",()->confirmAccount(true));
    }
    private void confirmMove(boolean restoring){
        if(live.busy||live.ending)return;
        AlertDialog.Builder dialog=new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT);
        boolean enable=restoring&&(!prefs.getBoolean(DeviceSync.WRITING,false)||!prefs.getBoolean(DeviceSync.SAVES,false));
        if(!restoring&&!live.client.moveReady()){
            dialog.setMessage("Check Saved & sync first. Finish uploads and restore your writing key if needed. Anything saved only on this phone can’t move.")
                .setNegativeButton("Cancel",null).setPositiveButton("Saved & sync",(d,i)->open(DeviceSync.PAGE)).show();return;
        }
        dialog.setTitle(restoring?"Restore on this phone?":"Move to a new phone?")
            .setMessage(restoring?
                (enable?"This turns on sync for saved readings and encrypted writing.\n\n":"")+
                "Use the same Google account and choose your Statify transfer credential in Google Password Manager. This replaces your old phone and restores synced saves and encrypted writing. To keep both phones, use Link device instead.":
                "Confirm your Google account, then save a transfer credential in Google Password Manager. Choose the same account on both phones. Your selected password manager holds the secret that unlocks your encrypted backup.\n\nYou’ll sign out here. Within 30 days choose Restore from backup on the new phone. It replaces this phone. Signing back in here cancels the move. Local history and Let it go entries won’t transfer.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton(enable?"Enable sync and restore":restoring?"Continue":"Save and sign out",(d,i)->{
                if(live.busy||live.ending||!Agreement.current(prefs))return;
                if(restoring){
                    if(Agreement.existing(prefs))return;
                    if(enable)prefs.edit().putBoolean(DeviceSync.SAVES,true).putBoolean(DeviceSync.WRITING,true).apply();
                    live.restorePhone(this);
                }else live.moveOut(this);
            }).show();
    }
    AlertDialog confirmAccount(boolean delete){
        AlertDialog.Builder builder=new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
                .setTitle(delete?"Delete your Statify account?":"Sign out of Statify?");
        boolean pendingRemoval=!delete&&live.client.saved.removing()&&DeviceSync.blocked(prefs);
        if(delete)builder.setMessage("Choose the same Google account again to confirm. Your Statify data, preferences and history will be removed. This cannot be undone.");
        else warnBeforeErase(builder,(live.client.saved.hasLocalOnly()?SavedSettings.LOCAL_WARNING+"\n\n":"")+
                "This clears local copies, visits and editions. Synced items return on this phone. To switch phones, cancel and choose Move to a new phone. Anything kept only on this phone will be lost. If your session expired, reminders may still arrive."+
                (pendingRemoval?"\n\nCouldn’t finish cloud removal. Synced readings may still be available on a linked phone. Signing out cancels the pending removal request.":""),
                DeviceSync.active(prefs,DeviceSync.WRITING)&&live.client.writingBackup.keyAvailable());
        return builder.setNegativeButton("Cancel",null)
                .setPositiveButton(delete?"Verify and delete":"Sign out",(dialog,index)->live.end(this,delete,pendingRemoval)).show();
    }
    private void updateRefreshControl(){
        if(refreshControl==null)return;
        refreshControl.setEnabled(!fetchingWords);
        refreshControl.setText(fetchingWords?"Checking…":"Check for updates");
    }
    private void group(String title){
        TextView heading=label(title,13,MUTED,16);
        heading.setLetterSpacing(.02f);
        androidx.core.view.ViewCompat.setAccessibilityHeading(heading,true);
    }
    void settings(){
        if(universe.inside())universe.settings();
        group("Your day");
        option(ReaderGuide.TITLE,"",()->open(ReaderGuide.TITLE));
        option(CITY,prefs.getString("city",""),()->open(CITY));
        option(CUSTOM,"",()->open(CUSTOM));
        switchOption("Daily card",live.goods::enabled,()->{
            usage.record(Usage.Action.DAILY_CARD);
            chooseGoodThing(!live.goods.enabled());
        });
        option(ALERTS,"",()->open(ALERTS));
        group("Look & feel");
        option(LOOK,prefs.contains("dark")?dark?"Dark":"Light":"System",()->open(LOOK));
        option("Home screen widgets","",()->{usage.record(Usage.Action.WIDGETS);WidgetPicker.show(this);});
        group("Your data");
        option(DeviceSync.PAGE,DeviceSync.blocked(prefs)?"Paused":"",()->open(DeviceSync.PAGE));
        option(PRIVACY,"",()->open(PRIVACY));
        option(Agreement.ANALYTICS,"",()->open(Agreement.ANALYTICS));
        group("About Statify");
        EditionThought shown=live.current;
        if(reportable(shown))option("Report this thought","",()->openReport(shown));
        option("Contact Statify","",()->openSource(StatifyEndpoint.CONTACT));
        option("Policy notes","",()->openSource(StatifyEndpoint.PRIVACY));
        option("Credits","",()->{
            usage.record(Usage.Action.CREDITS);
            new AlertDialog.Builder(this).setTitle(universe.chip()?"Credits":"City data")
                .setMessage("City data by GeoNames · CC BY 4.0"+(universe.chip()?"\n\nPictures are drawn by Statify. Space facts are written and checked with AI by Statify, using public pages from NASA and ISRO. They haven’t reviewed or approved them.":""))
                .setPositiveButton("GeoNames",(d,i)->openSource("https://www.geonames.org/"))
                .setNeutralButton("License",(d,i)->openSource("https://creativecommons.org/licenses/by/4.0/"))
                .setNegativeButton("Close",null).show();
        });
        center("Statify  "+BuildConfig.VERSION_NAME+"   ·   Reading updates",13,MUTED,28);
        refreshControl=button("Check for updates",false,10,()->{
            usage.record(Usage.Action.UPDATE);checkLibrary(false,true);
        });
        updateRefreshControl();
        space();
    }
    void syncPage(){
        if(DeviceSync.blocked(prefs))label(DeviceSync.explanation(prefs),16,INK,22);
        group("Across your devices");
        if(!DeviceSync.blocked(prefs))SavedSettings.show(this);
        option(WritingBackup.PAGE,live.client.writingBackup.label(),()->open(WritingBackup.PAGE));
        option(DeviceSync.DEVICES,"",()->open(DeviceSync.DEVICES));
        option("Move to a new phone","",()->confirmMove(false));
    }
    void privacy(){
        group("History");
        PauseHistory history=live.client.history;
        if(!history.removal().isEmpty()){
            label("Sync is paused. Reconnect to finish removing your cloud history.",15,MUTED,14);
            button("Retry removing cloud history",false,12,()->live.history(history.removal()));
        }else{
            switchOption("Cloud history",history::enabled,()->{
                if(history.enabled())confirmRemoval("Turn off and delete cloud history?",
                        "This deletes pauses and bookmarks from Cloud history. Synced readings and device saves stay unchanged.",
                        ()->live.history("disable"));
                else live.history("enable");
            });
            if(history.enabled())option("Clear cloud history","",()->confirmRemoval("Clear cloud history?",
                    "This clears pauses and bookmarks from Cloud history. New pauses can still sync. Synced readings and device saves stay unchanged.",
                    ()->live.history("clear")));
        }
        label("Optional. For up to a year, store edition and thought IDs, reactions, saves and whether you kept writing. Writing backup is a separate choice.",14,MUTED,12);
        divider(20);
        option("Delete device saves","",()->confirmRemoval("Delete device saves?",
                "This permanently removes bookmarks, saved stories, wisdom and private writing on this phone. Cloud history and synced readings can restore bookmarks on your next visit.",true,()->{
                    new WritingReturn(this,live.client.uid()).forget();
                    pauses.clear();live.goods.clearSaved();liveChanged();toast("Device saves deleted");
                }));
        label("Deleting device saves removes your local key. Cloud backup stays until you delete it. Keep a copy of your key.",14,MUTED,10);
        divider(20);
        boolean keep=prefs.getBoolean("remember",true);
        switchOption("Remember editions",()->prefs.getBoolean("remember",true),()->{
            if(keep)book.clearHistory();
            toggle("remember");
        });
        label("Keep earlier editions on this device until they expire. Turning this off clears the local archive.",15,MUTED,10);
        if(keep)option("Clear history","",()->{
            book.clearHistory();toast("History cleared");
        });
        group("Shared edition total");
        label(Agreement.COUNT,14,MUTED,8);
        label(Agreement.LIMIT,14,MUTED,8);
        if(live.client.learning()||prefs.getBoolean("withdrawing",false)){
            option("Remove past learned preferences","",live::withdrawLearning);
            label("This version no longer learns from your activity. You can remove the earlier preferences.",14,MUTED,10);
        }
        option("Privacy & account deletion","",()->openSource(StatifyEndpoint.PRIVACY));
        option("Delete account","",()->confirmAccount(true));
    }
    void alerts(){
        label("Two daily editions",20,INK,16);
        label("6 am and 6 pm in "+prefs.getString("city","your city")+
                ". You’ll receive a reminder only when an edition is ready.",14,MUTED,8);
        divider(20);
        reminders();
        option("Android notifications",EditionMessagingService.permitted(this)?"Allowed":"Blocked",this::systemNotifications);
        button("Save reminders",true,24,()->{usage.record(Usage.Action.SAVE_REMINDERS);save();});
        if(reportable(live.current)&&live.client.notifications()&&live.reminders&&EditionMessagingService.permitted(this)){
            button("Send test notification",false,14,()->{usage.record(Usage.Action.TEST_ALERT);live.testPush();});
            label("One test per edition, only if a reminder hasn’t been sent.",14,MUTED,12);
        }
    }
    void systemNotifications(){
        usage.record(Usage.Action.SYSTEM_ALERTS);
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
