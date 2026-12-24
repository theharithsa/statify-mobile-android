package com.statify.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import androidx.test.runner.intent.IntentStubberRegistry;
import android.content.Context;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.firebase.FirebaseApp;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.*;
import static org.junit.Assert.*;

public class AppFlows {
    ActivityScenario<MainActivity> screen;
    OfflineClient client;
    Context app;

    @Before public void start(){
        app=ApplicationProvider.getApplicationContext();
        client=(OfflineClient)LiveClient.get(app);
        client.prefs.edit().clear().commit();
        client.cancelled=client.noStory=client.sensitive=client.archiveCapture=client.unregistered=false;
        client.embeddedArticle=client.noArticle=client.failArticle=false;client.pendingArticle=null;
        client.articleStatus=null;client.articleRequests=0;
        client.pending=null;client.newsStatus=null;client.nearby=false;
        client.historyGrant=null;client.failHistory=false;client.historyActions.clear();
        client.events.clear();client.report=null;client.returning=client.failReport=client.failEdition=false;
        screen=ActivityScenario.launch(MainActivity.class);
    }
    @After public void close(){
        if(screen!=null)screen.close();
        if(client!=null)client.prefs.edit().clear().commit();
        assertTrue(FirebaseApp.getApps(app).isEmpty());
    }

    View find(View v,String text){
        if(text.equals(v.getContentDescription()))return v;
        if(v instanceof TextView && text.equals(((TextView)v).getText().toString()))return v;
        if(v instanceof EditText && text.contentEquals(((EditText)v).getHint()))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int n=0;n<g.getChildCount();n++){
                View match=find(g.getChildAt(n),text);if(match!=null)return match;
            }
        }
        return null;
    }
    void see(String name){
        AtomicBoolean found=new AtomicBoolean();
        long until=SystemClock.elapsedRealtime()+4000;
        while(SystemClock.elapsedRealtime()<until){
            screen.onActivity(a->found.set(find(a.content,name)!=null));
            if(found.get())return;
            SystemClock.sleep(40);
        }
        fail("Missing "+name);
    }
    void tap(String name){
        see(name);
        screen.onActivity(a->{
            View v=find(a.content,name);
            while(!v.isClickable())v=(View)v.getParent();
            assertTrue(v.isEnabled());assertTrue(v.performClick());
        });
    }
    void topics(){
        tap("Sign in with Google");see("City name");
        screen.onActivity(a->((EditText)find(a.body,"City name")).setText("Bengaluru"));
        tap("Search");tap("Bengaluru, IN");see("What moves you?");
    }
    void begin(){
        topics();tap("Nature");tap("Continue with my interests");tap("See my edition");
    }
    // These five journey names match the Android PR verification contract.
    @Test public void launch(){
        see("Sign in with Google");see("Privacy & account deletion");
        assertFalse(client.active());assertNull(City.restore(client.prefs));
        screen.onActivity(a->{
            assertNull(find(a.body,"Continue as guest"));
            assertNull(find(a.body,"Share thought"));
        });
        tap("Sign in with Google");see("City name");assertTrue(client.active());
    }
    @Test public void navigate(){
        begin();tap("Helpful");tap("A new walking trail winds beneath Cubbon Park’s rain trees");
        see(OfflineClient.SUMMARY);tap("Back");see("Share thought");
        tap("Settings");tap("Privacy & history");see("Remember editions");
        tap("Back");tap("Back");see("Share thought");assertTrue(client.events.isEmpty());
    }
    @Test public void preparedReaderShowsSummaryWithoutAnotherRequest() throws Exception {
        boolean capture="true".equals(InstrumentationRegistry.getArguments().getString("captureReader"));
        client.embeddedArticle=true;
        begin();see("Helpful");
        if(capture)shot("today");
        tap("A new walking trail winds beneath Cubbon Park’s rain trees");
        see("In brief");see(OfflineClient.SUMMARY);see(OfflineClient.READ_ON);
        see("AI-assisted summary by Statify");see("News data by The GDELT Project");
        assertEquals(0,client.articleRequests);
        screen.onActivity(a->{
            assertNull(find(a.content,"The story"));
            assertNull(find(a.content,a.article.live.url));
            assertTrue(find(a.content,OfflineClient.SUMMARY) instanceof TextView);
            View link=find(a.content,OfflineClient.READ_ON);
            assertTrue(link.isClickable());
            assertTrue(((TextView)link).getMinHeight()>=a.dp(48));
        });
        if(capture){
            shot("native");
            screen.onActivity(a->a.scroll.scrollTo(0,a.dp(95)));shot("compact");
            tap("Back");tap("Settings");tap("Appearance");tap("Dark");tap("Back");tap("Back");
            tap("A new walking trail winds beneath Cubbon Park’s rain trees");see(OfflineClient.SUMMARY);
            shot("native-dark");
        }
    }
    @Test public void privacyAndContactOpenOnlyStatifyWithoutAccountData(){
        java.util.List<Intent> seen=new java.util.ArrayList<>();
        IntentStubberRegistry.load(intent->{
            if(!Intent.ACTION_VIEW.equals(intent.getAction()))return null;
            seen.add(new Intent(intent));
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        });
        try{
            String policy="https://statify.today/docs/privacy.html";
            tap("Privacy & account deletion");
            begin();see("Helpful");tap("Settings");
            tap("Privacy & account deletion");tap("Contact Statify");
            tap("Privacy & history");tap("Privacy & account deletion");
            assertEquals(4,seen.size());
            for(int i=0;i<seen.size();i++){
                Intent intent=seen.get(i);
                assertEquals(i==2?policy+"#contact":policy,intent.getDataString());
                assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE));
                assertNull(intent.getExtras());assertNull(intent.getClipData());
            }
        }finally{IntentStubberRegistry.reset();}
    }
    @Test public void publisherOpensOnlyOnExplicitTap(){
        client.embeddedArticle=true;
        java.util.List<Intent> seen=new java.util.ArrayList<>();
        IntentStubberRegistry.load(intent->{
            if(!Intent.ACTION_VIEW.equals(intent.getAction()))return null;
            seen.add(new Intent(intent));
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        });
        try{
            begin();tap("A new walking trail winds beneath Cubbon Park’s rain trees");
            see(OfflineClient.SUMMARY);see(OfflineClient.READ_ON);assertTrue(seen.isEmpty());
            tap(OfflineClient.READ_ON);
            assertEquals(1,seen.size());
            Intent intent=seen.get(0);
            assertEquals(Intent.ACTION_VIEW,intent.getAction());
            assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE));
            assertEquals(OfflineClient.SOURCE,intent.getDataString());
            assertNull(intent.getExtras());assertNull(intent.getClipData());
            assertEquals(0,client.articleRequests);see(OfflineClient.SUMMARY);
            tap("Back");see("Helpful");
        }finally{IntentStubberRegistry.reset();}
    }
    @Test public void readsInsideStatifyAndReopensWithoutNetwork(){
        String headline="A new walking trail winds beneath Cubbon Park’s rain trees";
        begin();tap(headline);see(OfflineClient.SUMMARY);see("AI-assisted summary by Statify");
        screen.onActivity(a->{
            assertNull(find(a.content,"Read full article  ↗"));
            assertTrue(find(a.content,OfflineClient.SUMMARY) instanceof TextView);
        });
        assertEquals(1,client.articleRequests);
        tap("Back");client.failArticle=true;tap(headline);see(OfflineClient.SUMMARY);
        screen.recreate();see(OfflineClient.SUMMARY);assertEquals(1,client.articleRequests);
    }
    @Test public void readerRetriesAndKeepsTheThoughtWhenTheSourceIsUnavailable(){
        client.noArticle=true;begin();tap("A new walking trail winds beneath Cubbon Park’s rain trees");
        see("A verified summary isn’t available yet.");see(OfflineClient.READ_ON);see("From this edition");
        client.noArticle=false;client.failArticle=true;tap("Try again");
        see("The summary couldn’t load. Please try again.");
        client.failArticle=false;tap("Try again");see(OfflineClient.SUMMARY);tap("Back");see("Helpful");
    }
    @Test public void lateArticleCannotReopenReaderOrModifyHome(){
        client.pendingArticle=new com.google.android.gms.tasks.TaskCompletionSource<>();
        begin();tap("A new walking trail winds beneath Cubbon Park’s rain trees");see("Loading summary…");
        tap("Back");client.pendingArticle.setException(new IOException("Offline"));
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();see("Helpful");
        screen.onActivity(a->{assertEquals(MainActivity.HOME,a.page);assertNull(find(a.content,"Try again"));});
    }
    @Test public void createEditSaveReopen(){
        begin();see("Helpful");tap("Settings");tap("Personalisation");tap("Interests");
        tap("Nature");tap("Culture");tap("Use these interests");tap("Save preferences");see("Helpful");
        screen.close();screen=ActivityScenario.launch(MainActivity.class);
        see("Helpful");tap("Settings");tap("Personalisation");tap("Interests");
        screen.onActivity(a->{
            assertTrue(find(a.body,"Culture").isSelected());
            assertFalse(find(a.body,"Nature").isSelected());
        });
    }
    @Test public void rejectInvalidInput(){
        tap("Sign in with Google");see("City name");
        screen.onActivity(a->((EditText)find(a.body,"City name")).setText("a"));
        tap("Search");see("Enter at least two letters of the city name.");
        assertNull(City.restore(client.prefs));
        screen.onActivity(a->assertNull(find(a.body,"What moves you?")));
    }
    private void localThoughtOnly(){
        screen.onActivity(a->{
            assertNotNull(find(a.body,ThoughtLibrary.forWindow(a,a.currentWindow(),client.thoughtStyle())));
            assertNull(find(a.body,"Share thought"));
            assertNull(find(a.body,"Helpful"));
            assertNull(find(a.body,"Report a story or thought"));
            assertNull(find(a.body,"No verified story yet"));
            assertNull(find(a.body,"Try again"));
            assertNull(find(a.body,"Checking local news…"));
            assertNull(find(a.body,"Couldn’t refresh local news"));
            assertNotNull(find(a.body,"Write a line"));
            assertNull(find(a.body,"A new walking trail winds beneath Cubbon Park’s rain trees"));
        });
    }

    @Test public void recoverOffline(){
        client.failEdition=true;begin();see("Write a line");
        localThoughtOnly();
        client.failEdition=false;tap("Settings");tap("Refresh edition");see("Share thought");
        see("A new walking trail winds beneath Cubbon Park’s rain trees");
        assertTrue(client.active());assertTrue(client.sync());
    }
    @Test public void cancelledSignInStaysSignedOut(){
        client.cancelled=true;tap("Sign in with Google");see("Sign in with Google");
        assertFalse(client.active());see("Privacy & account deletion");
    }
    @Test public void noContentDoesNotDisplayFixtures(){
        client.noStory=true;begin();see("Write a line");localThoughtOnly();
        screen.recreate();see("Write a line");localThoughtOnly();
        client.noStory=false;tap("Settings");tap("Refresh edition");
        see("A new walking trail winds beneath Cubbon Park’s rain trees");
    }
    @Test public void slowNewsNeverHidesTheThought(){
        client.pending=new com.google.android.gms.tasks.TaskCompletionSource<>();
        begin();see("Write a line");localThoughtOnly();
        client.pending.setResult(java.util.Collections.singletonMap("edition",null));
        see("Write a line");localThoughtOnly();
    }
    @Test public void standaloneReflectionCanBeRatedSavedAndReportedWithoutTraining(){
        client.noStory=true;client.newsStatus="quiet";
        topics();tap("Nature");tap("Continue with my interests");tap("Learn from my activity");
        tap("See my edition");see(OfflineClient.REFLECTION);see("Share thought");tap("Helpful");see("Feedback saved");
        tap("Save thought");see("Remove saved thought");
        screen.onActivity(a->{
            assertNull(find(a.body,"Try again"));
            assertFalse(client.prefs.contains(LiveEdition.CACHE+a.currentWindow()));
            assertTrue(client.events.isEmpty());assertTrue(client.historyActions.isEmpty());
        });
        tap("Report a story or thought");tap("Something else");tap("Send report");see("Report received");tap("Done");
        tap("Profile");tap("Saved thoughts");see(OfflineClient.REFLECTION);
        tap("Remove saved thought");see("A place to return to");
        tap("Back");tap("Back");
        client.sensitive=true;client.newsStatus="unavailable";tap("Settings");tap("Refresh edition");
        see(OfflineClient.REFLECTION);
        screen.onActivity(a->{
            assertNull(find(a.body,"Share thought"));assertNull(find(a.body,"Helpful"));assertTrue(client.events.isEmpty());
        });
        client.sensitive=client.noStory=false;client.newsStatus=null;
        tap("Settings");tap("Refresh edition");see("A new walking trail winds beneath Cubbon Park’s rain trees");
    }
    @Test public void optionalCloudHistoryDoesNotUploadWordsOrRequireLearning(){
        client.noStory=true;client.newsStatus="quiet";begin();see(OfflineClient.REFLECTION);
        assertFalse(client.history.enabled());assertFalse(client.learning());
        tap("Settings");tap("Privacy & history");tap("Cloud history");see("Clear cloud history");
        tap("Back");tap("Back");tap("Helpful");tap("Save thought");tap("Write a line");
        final String words="A private sentence";
        screen.onActivity(a->{
            EditText input=(EditText)find(a.content,"One line for yourself");
            assertFalse(input.isSaveEnabled());input.setText(words);
        });
        screen.recreate();see(words);tap("Save line");see("Edit private line");
        tap("Profile");tap("Saved thoughts");see(OfflineClient.REFLECTION);see("Edit private line");
        screen.onActivity(a->{
            assertNull(find(a.content,words));
            assertEquals(java.util.Arrays.asList("heart","save","wrote"),client.historyActions);
            assertTrue(client.events.isEmpty());
        });
        tap("Edit private line");see(words);
        screen.onActivity(a->((EditText)find(a.content,"One line for yourself")).setText("A new phrase"));
        tap("Save line");tap("Edit private line");see("A new phrase");see("Delete line");
        tap("Back");tap("Back");tap("Back");tap("Profile");
        screen.onActivity(a->a.live.end(a,false));
        see("Sign in with Google");assertTrue(client.prefs.getAll().isEmpty());
    }

    @Test public void clearingRotatesGrantAndDiscardsOfflineSavesWithoutTouchingLearning(){
        begin();see("Helpful");
        tap("Settings");tap("Privacy & history");tap("Learn from my activity");see("Cloud history");
        tap("Cloud history");see("Clear cloud history");
        String old=client.history.grant();
        client.failHistory=true;tap("Back");tap("Back");tap("Save thought");see("Remove saved thought");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertNotNull(client.history.next());
        client.failHistory=false;
        screen.onActivity(a->a.live.history("clear"));see("Cloud history cleared. New pauses can still sync.");
        assertNotEquals(old,client.history.grant());assertNull(client.history.next());assertTrue(client.learning());
        screen.onActivity(a->a.live.history("disable"));see("Cloud history is off. Your device saves are unchanged.");
        assertFalse(client.history.enabled());assertTrue(client.historyActions.isEmpty());
        assertTrue(client.learning());see("Remove saved thought");
    }

    @Test public void offlineGentleLinesDoNotRepeatUntilTheirSlotIsExhausted() throws Exception {
        try(InputStream source=app.getAssets().open("thoughts.json");
            java.util.Scanner reader=new java.util.Scanner(source,"UTF-8")){
            org.json.JSONArray rows=new org.json.JSONObject(reader.useDelimiter("\\A").next()).getJSONArray("thoughts");
            for(int slot:new int[]{1,3}){
                java.util.List<String> expected=new java.util.ArrayList<>();
                for(int i=0;i<rows.length();i++){
                    org.json.JSONObject item=rows.getJSONObject(i);
                    if(!"gentle".equals(item.getString("tone")))continue;
                    org.json.JSONArray slots=item.getJSONArray("slots");
                    for(int n=0;n<slots.length();n++)if(slots.getInt(n)==slot)expected.add(item.getString("text"));
                }
                java.util.Set<String> seen=new java.util.HashSet<>();
                for(int day=0;day<expected.size();day++){
                    String copy=ThoughtLibrary.forWindow(app,4L*day+slot,"");
                    assertEquals(expected.get(day),copy);assertTrue(seen.add(copy));
                }
                assertEquals(expected.get(0),ThoughtLibrary.forWindow(app,4L*expected.size()+slot,"motivational"));
            }
        }
    }

    @Test public void foregroundAlertUsesOnlyReviewedOrdinaryLibraryText(){
        assertEquals(ThoughtLibrary.text(app,"life-001"),EditionMessagingService.preview(app,"life-001"));
        for(String id:new String[]{null,"unknown-999","not a library id","gentle-001"})
            assertEquals("Your edition is ready.",EditionMessagingService.preview(app,id));
        begin();see("Helpful");tap("Settings");tap("Notifications");see("Two daily editions");
        screen.onActivity(a->assertNull(find(a.body,"Four daily editions")));
    }

    @Test public void currentCacheSurvivesOutageButExpiredAndOtherCityCopiesAreDiscarded() throws Exception {
        begin();see("Helpful");screen.close();client.failEdition=true;
        screen=ActivityScenario.launch(MainActivity.class);see("Saved copy  ·  Tap to retry");
        see("A new walking trail winds beneath Cubbon Park’s rain trees");
        tap("Saved copy  ·  Tap to retry");see("Saved copy  ·  Tap to retry");see("Helpful");
        for (String field:new String[]{"expiresMs","city"}) {
            screen.close();
            long window=LiveEdition.now(java.time.ZoneId.of("Asia/Kolkata"));
            String key=LiveEdition.CACHE+window;
            org.json.JSONObject invalid=new org.json.JSONObject(client.edition(false));
            invalid.put(field,field.equals("city")?"London":1L);
            client.prefs.edit().putString(key,invalid.toString()).commit();
            screen=ActivityScenario.launch(MainActivity.class);see("Write a line");
            localThoughtOnly();assertFalse(client.prefs.contains(key));
        }
    }
    @Test public void nearbyCreditFollowsTheStoryWithoutMovingTheReader() throws Exception {
        client.nearby=true;begin();
        String credit="Mysuru  ·  about 128 km away";
        see(credit);see("Nature  ·  City Journal");see(" 21°  Mist");
        assertEquals("Bengaluru",City.restore(client.prefs).city);
        tap("Mysuru opens a riverside trail");see(credit);see(OfflineClient.NEARBY_SUMMARY);
        tap("Back");screen.close();
        client.failEdition=true;
        screen=ActivityScenario.launch(MainActivity.class);
        see("Saved copy  ·  Tap to retry");see(credit);screen.close();

        // Move the cached item one slot back and restore a local story for Today.
        long current=LiveEdition.now(java.time.ZoneId.of("Asia/Kolkata"));
        String previousDate=java.time.LocalDate.ofEpochDay(Math.floorDiv(current-1,4)).toString();
        int slot=Math.floorMod(current-1,4);
        org.json.JSONObject older=new org.json.JSONObject(client.prefs.getString(LiveEdition.CACHE+current,null));
        older.put("localDate",previousDate).put("slot",slot).put("editionId",previousDate+"-"+slot);
        client.prefs.edit().remove(LiveEdition.CACHE+current)
                .putString(LiveEdition.CACHE+(current-1),older.toString()).commit();
        client.failEdition=client.nearby=false;
        screen=ActivityScenario.launch(MainActivity.class);
        see("Around you  ·  Nature  ·  City Journal");
        tap("Earlier editions  ");see("History");see(credit);
        tap("Mysuru opens a riverside trail");see(credit);see(OfflineClient.NEARBY_SUMMARY);
    }
    @Test public void sensitiveEditionSuppressesFeedbackAndShare(){
        client.sensitive=true;begin();see("Take the long way if it gives you room to think.");
        screen.onActivity(a->{assertNull(find(a.body,"Share thought"));assertNull(find(a.body,"Helpful"));});
    }
    @Test public void manualCityWithoutPermissions(){
        int notifications=app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS);
        int coarse=app.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION);
        topics();tap("Use city edition only");tap("See my edition");see("Helpful");
        assertFalse(client.notifications());assertFalse(client.learning());assertFalse(client.sync());
        assertEquals(coarse,app.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION));
        assertEquals(notifications,app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS));
    }
    @Test public void automaticCityFollowsAnUnambiguousMove(){
        tap("Sign in with Google");see("City name");
        screen.onActivity(a->{a.live.automatic=true;a.live.search("Bengaluru","IN",false);});
        see("What moves you?");tap("Use city edition only");tap("See my edition");see("Helpful");
        screen.onActivity(a->a.live.search("London","GB",true));
        see("Your editions now follow London, GB. Tap the city to change it.");
        assertEquals("Europe/London",client.prefs.getString("zone",""));
        tap("Settings");tap("Your city");tap("Keep this city manually");
        assertFalse(client.prefs.getBoolean("automatic",true));
    }
    @Test public void learningRecordsViewsBeforeVotes(){
        topics();tap("Nature");tap("Continue with my interests");tap("Learn from my activity");
        tap("See my edition");see("Helpful");
        long limit=SystemClock.elapsedRealtime()+3000;
        while(client.events.isEmpty()&&SystemClock.elapsedRealtime()<limit)SystemClock.sleep(50);
        tap("Helpful");InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        screen.onActivity(a->assertEquals(java.util.Arrays.asList("shown","heart"),client.events));
        tap("Settings");tap("Privacy & history");tap("Learn from my activity");
        see("Privacy & account deletion");assertFalse(client.learning());
        assertFalse(client.prefs.contains("pending"));
        for(String key:client.prefs.getAll().keySet())assertFalse(key.startsWith("shown.")||key.startsWith("queued."));
    }
    @Test public void signOutUnregistersAndClearsLocalAccount(){
        begin();see("Helpful");tap("Profile");
        screen.onActivity(a->a.live.end(a,false));
        see("Sign in with Google");assertTrue(client.unregistered);
        assertFalse(client.active());assertNull(City.restore(client.prefs));
        assertTrue(client.prefs.getAll().isEmpty());
    }
    @Test public void restoresReturningGoogleProfileWithoutReusingDevicePermission(){
        client.returning=true;tap("Sign in with Google");see("Helpful");
        assertEquals("London, England, GB",City.restore(client.prefs).display());
        assertEquals("practical",client.thoughtStyle());assertTrue(client.sync());
        assertTrue(new EditionBook(client.prefs).interests().contains("Culture"));
        assertFalse(client.notifications());assertFalse(client.learning());
    }
    @Test public void cancellingAccountVerificationPreservesAccount(){
        begin();see("Helpful");tap("Profile");client.cancelled=true;
        screen.onActivity(a->a.live.end(a,true));
        see("Delete account");assertTrue(client.active());assertNotNull(City.restore(client.prefs));
    }
    @Test public void deletionAvailableBeforeLocationOrPreferenceCollection(){
        tap("Sign in with Google");see("City name");see("Delete account");
        screen.onActivity(a->a.live.end(a,true));
        see("Account deletion requested. You’re signed out and local history is cleared.");
        see("Sign in with Google");assertFalse(client.active());
    }
    @Test public void reportsSensitiveEditionWithoutLearningOrExternalNavigation(){
        client.sensitive=true;begin();tap("Report a story or thought");
        screen.onActivity(a->assertFalse(find(a.body,"Send report").isEnabled()));
        tap("Harmful or inappropriate");screen.recreate();tap("Send report");
        see("Report received");assertEquals(2,client.report.size());
        assertEquals("harmful",client.report.get("reason"));
        screen.onActivity(a->assertEquals(a.live.current.id,client.report.get("editionId")));
        assertTrue(client.events.isEmpty());tap("Done");see("Report a story or thought");
    }
    @Test public void reportFromReaderCanRetryWithoutSharingArticleText(){
        begin();tap("A new walking trail winds beneath Cubbon Park’s rain trees");
        tap("Report a story or thought");tap("Incorrect or misleading");
        client.failReport=true;tap("Send report");see("We couldn’t send the report. Please try again.");
        assertNull(client.report);client.failReport=false;tap("Send report");see("Report received");
        assertEquals(2,client.report.size());assertEquals("incorrect",client.report.get("reason"));
        tap("Done");see(OfflineClient.SUMMARY);
    }
    @Test public void settingsReportsDoNotRequireConsent(){
        begin();see("Helpful");tap("Settings");tap("Report a story or thought");
        tap("Something else");tap("Send report");see("Report received");
        assertEquals("other",client.report.get("reason"));assertFalse(client.learning());
    }
    @Test public void rotatesAndPersistsTheme(){
        begin();tap("Settings");tap("Appearance");tap("Dark");screen.recreate();
        screen.onActivity(a->assertEquals(0xff000000,a.PAPER));tap("Light");
        screen.onActivity(a->assertEquals(0xffffffff,a.PAPER));
    }
    @Test public void imageRatios(){
        for(int h:new int[]{1920,1350,1080}){
            Bitmap b=ThoughtShare.render(app,"Take the long way if it gives you room to think.",1,false,h);
            assertEquals(1080,b.getWidth());assertEquals(h,b.getHeight());b.recycle();
        }
    }
    private void editorTap(String name) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            for(Activity current:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)){
                if(!(current instanceof ThoughtShare))continue;
                View target=find(current.getWindow().getDecorView(),name);
                assertNotNull(name,target);assertTrue(target.performClick());return;
            }
            fail("Share editor is not visible");
        });
        SystemClock.sleep(500);
    }
    private void shot(String file) throws Exception {
        SystemClock.sleep(900);
        Bitmap image=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        File dir=new File(app.getFilesDir(),"screens");
        assertTrue(dir.exists()||dir.mkdirs());
        try(FileOutputStream out=new FileOutputStream(new File(dir,file+".png"))){
            assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,out));
        }finally{image.recycle();}
    }
    @Test public void captureProduct() throws Exception {
        see("Sign in with Google");
        screen.onActivity(a->assertNull(find(a.body,"Continue as guest")));
        if(!"true".equals(InstrumentationRegistry.getArguments().getString("capture")))return;
        client.archiveCapture=true;SystemClock.sleep(800);shot("signin");
        topics();shot("topics-empty");tap("Nature");tap("Sports");tap("Philanthropy");tap("Culture");shot("topics");
        tap("Continue with my interests");shot("setup");
        tap("See my edition");see("Helpful");shot("light");
        tap("Tribes Art Fest (TAF) 2026 Inaugurated at NGMA Bengaluru to Celebrate India’s Indigenous Artistic Heritage");shot("reader");tap("Back");
        tap("Share thought");shot("share-light");editorTap("Close");
        tap("Settings");tap("Appearance");tap("Dark");tap("Back");tap("Back");see("Helpful");shot("dark");
        tap("Share thought");shot("share");editorTap("Invert");shot("inverted");editorTap("Invert");
        editorTap("Portrait\n4:5");shot("portrait");editorTap("Square\n1:1");shot("square");
        editorTap("Close");
    }
}
