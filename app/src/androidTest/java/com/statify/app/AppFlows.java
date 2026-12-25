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
        freshInstall();
        tap("Agree and continue");
    }
    void freshInstall(){
        app=ApplicationProvider.getApplicationContext();
        client=(OfflineClient)LiveClient.get(app);
        client.prefs.edit().clear().commit();
        client.companion=false;client.fixtureDate=null;
        client.cancelled=client.empty=client.sensitive=client.unregistered=false;
        client.pending=null;client.pendingPresence=null;client.reader="offline-test";client.editionRequests=0;
        client.full=client.oldProfile=client.failPresence=false;
        client.goodRequests=0;client.pendingGood=null;client.publicFile=null;
        client.historyGrant=null;client.failHistory=false;client.historyActions.clear();
        client.presenceRequests.clear();client.count=null;client.registration=null;
        client.report=null;client.returning=client.failReport=client.failEdition=false;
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
    void signIn(){
        tap("Sign in with Google");
        tap("No, thanks");
    }
    void topics(){
        signIn();see("City name");
        screen.onActivity(a->((EditText)find(a.body,"City name")).setText("Bengaluru"));
        tap("Search");tap("Bengaluru, IN");see("What moves you?");
    }
    void begin(){
        topics();tap("Life");tap("Continue with my choices");tap("See my edition");
    }
    // These five journey names match the Android PR verification contract.
    @Test public void launch(){
        see("Sign in with Google");see("Privacy & account deletion");
        assertFalse(client.active());assertNull(City.restore(client.prefs));
        screen.onActivity(a->{
            assertNull(find(a.body,"Continue as guest"));
            assertNull(find(a.body,"Share thought"));
        });
        signIn();see("City name");assertTrue(client.active());
    }
    @Test public void navigate(){
        begin();tap("Helpful");see("Feedback saved");tap("Write privately");see("Talk to someone");
        tap("Back");tap("Settings");tap("Privacy & history");see("Remember editions");
        tap("Back");tap("Back");see("Share thought");
    }
    @Test public void supportIsAlwaysAvailableAndUsesOnlyAnExplicitDialOrDirectoryIntent(){
        java.util.List<Intent> seen=new java.util.ArrayList<>();
        IntentStubberRegistry.load(intent->{
            if(!Intent.ACTION_VIEW.equals(intent.getAction())&&!Intent.ACTION_DIAL.equals(intent.getAction()))return null;
            seen.add(new Intent(intent));
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        });
        try {
            client.failPresence=client.failEdition=true;
            begin();see("Talk to someone");tap("Profile");see("Talk to someone");tap("Back");
            tap("Write privately");see("Talk to someone");
            screen.onActivity(a->{
                ((EditText)find(a.content,"What’s on your mind?")).setText("This never leaves the app.");
                assertTrue(seen.isEmpty());
                android.app.AlertDialog phone=a.talk();
                assertEquals("Dial 14416",phone.getButton(android.app.AlertDialog.BUTTON_POSITIVE).getText().toString());
                phone.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
                android.app.AlertDialog directory=a.talk();
                directory.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals(2,seen.size());assertEquals(Intent.ACTION_DIAL,seen.get(0).getAction());
            assertEquals("tel:14416",seen.get(0).getDataString());
            assertEquals("https://findahelpline.com/",seen.get(1).getDataString());
            for(Intent item:seen){assertNull(item.getExtras());assertNull(item.getClipData());}
        } finally {IntentStubberRegistry.reset();}
    }
    @Test public void outsideIndiaKeepsDirectoryAvailableWithoutSuggestingAnIndianNumber(){
        client.returning=true;signIn();see("Helpful");
        screen.onActivity(a->{
            android.app.AlertDialog dialog=a.talk();
            assertEquals("Find A Helpline",dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).getText().toString());
            assertNull(find(dialog.getWindow().getDecorView(),"Dial 14416"));
            dialog.dismiss();
        });
    }
    @Test public void countIsOptInIndependentOfCloudHistoryAndNeverSynthetic(){
        begin();see("Helpful");see("You’re here. That’s enough.");
        assertFalse(client.history.enabled());
        assertFalse(client.presenceRequests.contains(true));
        client.count=7;tap("I’m here");see("I’m here  ✓");see("7 people paused here this edition.");
        screen.recreate();see("I’m here  ✓");
        assertEquals(java.util.Arrays.asList(false,true),client.presenceRequests);
        assertTrue(client.historyActions.isEmpty());
    }
    @Test public void failedJoinDoesNotClaimAPauseAndCanRetry(){
        client.failPresence=true;begin();see("Helpful");tap("I’m here");
        see("You’re here. That’s enough.");
        screen.recreate();client.flush();
        screen.onActivity(a->{assertFalse(a.live.joining);assertFalse(a.live.joined);});
        assertEquals(java.util.Arrays.asList(false,true),client.presenceRequests);
        client.failPresence=false;tap("I’m here");see("I’m here  ✓");
        see("You’re here. That’s enough.");
        screen.onActivity(a->assertNull(find(a.content,"1 people paused here this edition.")));
    }
    @Test public void capacityMessageLeavesNewAccountOutsideToday(){
        client.full=true;begin();
        see("Statify is full for now. Thank you for coming. Please try again another day.");
        assertNull(City.restore(client.prefs));
        client.full=false;tap("See my edition");see("Helpful");
    }
    @Test public void legacyTopicsNeverOptSomeoneIntoRestrictedCategories(){
        client.returning=client.oldProfile=true;signIn();see("Helpful");
        assertEquals("categories",client.registration.get("topicMode"));
        assertEquals(java.util.Collections.emptyList(),client.registration.get("topics"));
        assertTrue(new EditionBook(client.prefs).categories().isEmpty());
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
            tap("Policy notes");tap("Contact Statify");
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
    @Test public void createEditSaveReopen(){
        begin();see("Helpful");tap("Settings");tap("Personalisation");tap("Thought categories");
        tap("Life");tap("Love");tap("Use these categories");tap("Save preferences");see("Helpful");
        screen.close();screen=ActivityScenario.launch(MainActivity.class);
        see("Helpful");tap("Settings");tap("Personalisation");tap("Thought categories");
        screen.onActivity(a->{
            assertTrue(find(a.body,"Love").isSelected());
            assertFalse(find(a.body,"Life").isSelected());
        });
    }
    @Test public void rejectInvalidInput(){
        signIn();see("City name");
        screen.onActivity(a->((EditText)find(a.body,"City name")).setText("a"));
        tap("Search");see("Enter at least two letters of the city name.");
        assertNull(City.restore(client.prefs));
        screen.onActivity(a->assertNull(find(a.body,"What moves you?")));
    }
    private void localThoughtOnly(){
        screen.onActivity(a->{
            assertNotNull(find(a.body,ThoughtLibrary.forWindow(a,a.currentWindow(),client)));
            assertNotNull(find(a.body,"Share thought"));
            assertNull(find(a.body,"Helpful"));
            assertNotNull(find(a.body,"Report this thought"));
            assertNull(find(a.body,"Try again"));
            assertNotNull(find(a.body,"Write privately"));
        });
    }

    @Test public void recoverOffline(){
        client.failEdition=true;begin();see("Write privately");localThoughtOnly();
        long window=EditionThought.now(java.time.ZoneId.of("Asia/Kolkata"));
        String pinned=VisibleThought.id(client.prefs,window);
        String text=ThoughtLibrary.text(app,pinned);
        assertNotNull(text);
        screen.close();client.failEdition=false;
        screen=ActivityScenario.launch(MainActivity.class);
        see("Write privately");see(text);localThoughtOnly();
        assertEquals(1,client.editionRequests);
        assertEquals(pinned,VisibleThought.id(client.prefs,window));
        assertTrue(client.active());assertTrue(client.sync());
    }
    @Test public void aDifferentServiceReplyCannotAttachToACachedLine() throws Exception {
        begin();see("Helpful");screen.close();
        long now=EditionThought.now(java.time.ZoneId.of("Asia/Kolkata"));
        client.sensitive=true;
        screen=ActivityScenario.launch(MainActivity.class);
        see("Write privately");see(OfflineClient.REFLECTION);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        screen.onActivity(a->{
            assertNull(a.live.current);
            assertNull(find(a.body,"Helpful"));
            assertNotNull(find(a.body,"Report this thought"));
            assertTrue(VisibleThought.local(client.prefs,now));
        });
        assertFalse(client.prefs.contains(EditionThought.CACHE+now));
    }

    @Test public void categoriesWithNoAvailableThoughtsAreHidden(){
        topics();
        screen.onActivity(a->{
            assertNull(find(a.content,"Inventions"));
            assertNotNull(find(a.content,"Business"));
            assertNotNull(find(a.content,"Rich Mindset"));
        });
    }

    @Test public void firstVisibleAlertWinsUntilCityWindowOrConsentChanges(){
        City city=new City("bengaluru","Bengaluru","IN","Asia/Kolkata");
        android.content.SharedPreferences.Editor edit=client.prefs.edit();
        city.write(edit);
        edit.putStringSet("categories",java.util.Collections.singleton("business")).commit();
        long now=EditionThought.now(java.time.ZoneId.of(city.zone));
        String edition=Edition.id(now);
        assertNull(EditionMessagingService.firstAlert(client,Edition.id(now-2),"life-001"));
        assertEquals(ThoughtLibrary.text(app,"business-003"),
                EditionMessagingService.firstAlert(client,edition,"business-003"));
        assertNull(EditionMessagingService.firstAlert(client,edition,"life-001"));
        assertFalse(VisibleThought.claim(client.prefs,now,"life-001",VisibleThought.Source.ISSUED));
        assertEquals("business-003",VisibleThought.id(client.prefs,now));
        assertNull(VisibleThought.id(client.prefs,now+2));
        client.prefs.edit().remove("categories").commit();
        assertNull(VisibleThought.id(client.prefs,now));
        assertTrue(VisibleThought.claim(client.prefs,now,"life-001",VisibleThought.Source.LOCAL));
        assertNull(EditionMessagingService.firstAlert(client,edition,"growth-003"));
        assertFalse(VisibleThought.claim(client.prefs,now,"growth-003",VisibleThought.Source.ISSUED));
        client.prefs.edit().putString("id","london").commit();
        assertNull(VisibleThought.id(client.prefs,now));
    }

    @Test public void offlineJoinNeverWaitsBehindAnEditionAndStaleWindowFails(){
        client.pending=new com.google.android.gms.tasks.TaskCompletionSource<>();
        begin();see("Write privately");
        client.count=6;tap("I’m here");see("6 people paused here this edition.");
        long now=EditionThought.now(java.time.ZoneId.of("Asia/Kolkata"));
        assertFalse(client.pausePresence(true,now-2).isSuccessful());
        assertEquals(java.util.Arrays.asList(false,true),client.presenceRequests);
        client.pending.setResult(java.util.Collections.emptyMap());
    }

    @Test public void noStalePresenceCanSurviveACityChange(){
        begin();see("Helpful");
        client.pendingPresence=new com.google.android.gms.tasks.TaskCompletionSource<>();
        tap("I’m here");see("Joining…");
        client.prefs.edit().putString("id","another-city").commit();
        client.pendingPresence.setResult(java.util.Collections.singletonMap("count",5));
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        screen.onActivity(a->{assertNull(a.live.count);assertFalse(a.live.joined);assertFalse(a.live.joining);});
    }

    @Test public void offlineBookmarkAndWritingNeverBecomeCloudActionsOnReconnect(){
        client.failEdition=true;begin();see("Write privately");
        tap("Settings");tap("Privacy & history");tap("Cloud history");see("Clear cloud history");
        tap("Back");tap("Back");tap("Save thought");tap("Write privately");
        screen.onActivity(a->((EditText)find(a.content,"What’s on your mind?")).setText("Only on this device"));
        tap("Keep it");see("Edit writing");
        client.failEdition=false;screen.close();screen=ActivityScenario.launch(MainActivity.class);
        see("Edit writing");see("Remove saved thought");tap("Edit writing");see("Only on this device");
        assertNull(client.history.next());assertTrue(client.historyActions.isEmpty());
    }

    @Test public void cancelledSignInStaysSignedOut(){
        client.cancelled=true;tap("Sign in with Google");see("Sign in with Google");
        assertFalse(client.active());see("Privacy & account deletion");
    }
    @Test public void emptyResponseKeepsTheLocalThought(){
        client.empty=true;begin();see("Write privately");localThoughtOnly();
        screen.recreate();see("Write privately");localThoughtOnly();
    }
    @Test public void delayedEditionDoesNotEraseDraftOrChangeTheWritingTarget(){
        client.pending=new com.google.android.gms.tasks.TaskCompletionSource<>();
        begin();see("Write privately");localThoughtOnly();tap("Write privately");
        screen.onActivity(a->((EditText)find(a.content,"What’s on your mind?")).setText("A private draft"));
        java.util.Map<String,Object> response=new java.util.HashMap<>();
        response.put("edition",null);response.put("reflection",client.edition(false));
        client.pending.setResult(response);
        screen.recreate();see("A private draft");tap("Keep it");see("Edit writing");
        screen.onActivity(a->{
            assertNull(a.live.current);assertNull(find(a.body,"Helpful"));
            assertFalse(client.prefs.contains(EditionThought.CACHE+a.currentWindow()));
            assertNotNull(find(a.body,"Report this thought"));
        });
        tap("Profile");tap("Saved thoughts");tap("Edit writing");see("A private draft");
        assertTrue(client.historyActions.isEmpty());
    }
    @Test public void reflectionCanBeRatedSavedAndReportedWithoutTraining(){
        begin();see("Helpful");see("Share thought");tap("Helpful");see("Feedback saved");
        tap("Save thought");see("Remove saved thought");
        assertTrue(client.historyActions.isEmpty());
        tap("Report this thought");tap("Something else");tap("Send report");see("Report received");tap("Done");
        tap("Profile");tap("Saved thoughts");see(OfflineClient.REFLECTION);
        tap("Remove saved thought");see("A place to return to");
    }
    @Test public void lettingGoDoesNotSaveDraftOrJoinTheCount(){
        begin();see("Helpful");tap("Settings");tap("Privacy & history");
        tap("Cloud history");see("Clear cloud history");tap("Back");tap("Back");
        tap("Write privately");see("Keep it");
        String secret="These words stay here.";
        screen.onActivity(a->{
            EditText area=(EditText)find(a.content,"What’s on your mind?");
            assertFalse(area.isSaveEnabled());
            assertFalse(area.isSaveFromParentEnabled());
            assertTrue((area.getImeOptions() & android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0);
            assertTrue((area.getInputType() & android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)!=0);
            if(android.os.Build.VERSION.SDK_INT>=30)
                assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS,area.getImportantForContentCapture());
            assertFalse(find(a.content,"Keep it").isEnabled());
            assertFalse(find(a.content,"Let it go").isEnabled());
            area.setText("  \n ");
            assertFalse(find(a.content,"Let it go").isEnabled());
            assertTrue(client.historyActions.isEmpty());
            assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS,area.getImportantForAutofill());
            assertTrue((a.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE)!=0);
            area.setText(secret);
        });
        tap("Let it go");see("You paused today.");
        screen.onActivity(a->{
            assertNull(a.live.draft);assertNull(a.live.writing);assertTrue(a.pauses.items().isEmpty());
            assertFalse(client.prefs.getAll().toString().contains(secret));
            assertEquals(java.util.Collections.singletonList("pause"),client.historyActions);
            assertFalse(client.presenceRequests.contains(true));
        });
        screen.recreate();tap("Write privately");
        screen.onActivity(a->assertEquals(0,((EditText)find(a.content,"What’s on your mind?")).length()));
    }
    @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    @Test public void releasingKeptWritingClearsTheFlagAndPreservesOnlyTheBookmark(){
        begin();see("Helpful");tap("Settings");tap("Privacy & history");tap("Cloud history");
        see("Clear cloud history");tap("Back");tap("Back");tap("Save thought");tap("Write privately");
        screen.onActivity(a->((EditText)find(a.content,"What’s on your mind?")).setText("Please forget this."));
        tap("Keep it");tap("Edit writing");tap("Let it go");
        // Inspect our dialog within the app. Do not disable the secure window to drive it.
        screen.onActivity(a->{
            for (View root:android.view.inspector.WindowInspector.getGlobalWindowViews()) {
                View positive=root.findViewById(android.R.id.button1);
                if (positive!=null) {assertTrue(positive.performClick());return;}
            }
            fail("Missing discard confirmation");
        });
        see("Write privately");see("Remove saved thought");see("You paused today.");
        assertEquals(java.util.Arrays.asList("save","wrote","eraseLine"),client.historyActions);
        assertFalse(client.prefs.getAll().toString().contains("Please forget this."));
        assertFalse(client.presenceRequests.contains(true));
    }
    @Test public void backAsksBeforeAbandoningADraftAndReducedMotionSkipsTheReleaseAnimation(){
        client.prefs.edit().putBoolean("motion",false).commit();begin();see("Helpful");
        for(String action:new String[]{"Back","Let it go"}){
            tap("Write privately");
            screen.onActivity(a->((EditText)find(a.content,"What’s on your mind?")).setText("Never saved."));
            tap(action);
            if(action.equals("Back")){
                screen.onActivity(a->{
                    assertEquals("Never saved.",a.live.draft);
                    assertTrue(a.leaveWriting.isShowing());
                    a.leaveWriting.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
                });
            }
            see("Write privately");
            screen.onActivity(a->{assertNull(a.live.draft);assertNull(a.live.writing);
                assertFalse(client.prefs.getAll().toString().contains("Never saved."));});
        }
        assertTrue(client.historyActions.isEmpty());
        assertFalse(client.presenceRequests.contains(true));
    }
    @Test public void twoWeeksAwayReturnsToOneThoughtAndBlankWritingNeedsNoConfirmation(){
        begin();see("Helpful");
        screen.onActivity(a->{
            long now=a.currentWindow(),past=now-14*4;
            String oldKey=EditionThought.CACHE+past;
            client.prefs.edit().putLong("rotation.window",past).putString(oldKey,"stale")
                    .putBoolean("notifications",false).commit();
            a.live.pausedDate=java.time.LocalDate.now(a.zone()).minusDays(14).toString();
            a.draw(0);
            assertEquals(now,a.shownWindow);
            assertFalse(client.prefs.contains(oldKey));
            assertNull(find(a.content,"Earlier editions  "));
            assertNull(find(a.content,"You paused today."));
            assertFalse(client.notifications());
        });
        tap("Write privately");tap("Back");see("Write privately");
        screen.onActivity(a->{assertNull(a.live.draft);assertNull(a.leaveWriting);assertTrue(a.pauses.items().isEmpty());});
        assertFalse(client.presenceRequests.contains(true));
        assertTrue(client.historyActions.isEmpty());
    }
    @Test public void failedKeepLeavesTheWordsAndDoesNotMarkHistory(){
        begin();see("Helpful");tap("Settings");tap("Privacy & history");tap("Cloud history");
        see("Clear cloud history");tap("Back");tap("Back");tap("Write privately");
        final String words="Before 6 pm · ಸಂಜೆ · नमस्ते 🦋";
        screen.onActivity(a->{
            ((EditText)find(a.content,"What’s on your mind?")).setText(words);
            // Simulate SharedPreferences reporting failure after changing its memory map.
            android.content.SharedPreferences data=client.prefs;
            Class<?> prefs=android.content.SharedPreferences.class;
            Class<?> editor=android.content.SharedPreferences.Editor.class;
            a.pauses=new PauseBook((android.content.SharedPreferences)java.lang.reflect.Proxy.newProxyInstance(
                    prefs.getClassLoader(),new Class<?>[]{prefs},(target,method,args)->{
                Object value=method.invoke(data,args);
                if(!method.getName().equals("edit"))return value;
                return java.lang.reflect.Proxy.newProxyInstance(editor.getClassLoader(),new Class<?>[]{editor},
                        (proxy,call,values)->{
                    if(call.getName().equals("commit")){((android.content.SharedPreferences.Editor)value).apply();return false;}
                    Object changed=call.invoke(value,values);
                    return changed==value?proxy:changed;
                });
            }));
        });
        tap("Keep it");see(words);
        screen.onActivity(a->{
            assertTrue(find(a.content,"Couldn’t save this change. Your words are still here. Please try again.").isShown());
            assertEquals(words,a.live.draft);
            assertTrue(a.pauses.items().isEmpty());
            assertTrue(client.historyActions.isEmpty());
            a.pauses=new PauseBook(client.prefs);
        });
        tap("Keep it");see("Edit writing");
        assertEquals(java.util.Collections.singletonList("wrote"),client.historyActions);
    }
    @Test public void onlyTheOriginalReaderCanResumeInMemoryAndKeepTheStartingEdition(){
        begin();see("Helpful");tap("Write privately");
        String words="ಹಲೋ\nनमस्ते 🦋 "+new String(new char[11940]).replace((char)0,'a');
        screen.onActivity(a->{
            EditText input=(EditText)find(a.content,"What’s on your mind?");
            input.setText(words);input.onTextContextMenuItem(android.R.id.undo);
            assertEquals(words,input.getText().toString());
            String handle=client.holdWriting(a.live.writing,a.live.draft);
            assertFalse(handle.contains(words));
            LiveState replacement=new LiveState();
            client.takeWriting("wrong",replacement);assertNull(replacement.draft);
            client.takeWriting(handle,replacement);assertEquals(words,replacement.draft);
            assertFalse(client.prefs.getAll().toString().contains(words));
            LiveState second=new LiveState();client.takeWriting(handle,second);assertNull(second.draft);
            String stale=client.holdWriting(a.live.writing,words);
            String original=client.uid();
            client.prefs.edit().putString("uid","reader-b").apply();
            client.takeWriting(stale,second);assertNull(second.draft);
            client.prefs.edit().putString("uid",original).apply();
            client.takeWriting(stale,second);assertNull(second.draft);
            // Simulate the next-edition tick while the original item is open.
            a.live.writing=new PauseBook.Item("2026-01-01-1","","Original thought",false,"");
        });
        screen.recreate();see(words);screen.onActivity(a->a.tick.run());tap("Keep it");
        screen.onActivity(a->assertEquals(words,a.pauses.item("2026-01-01-1","","Original thought").line));
    }
    @Test public void optionalCloudHistoryDoesNotUploadWordsOrRequireLearning(){
        begin();see("Helpful");see(OfflineClient.REFLECTION);
        assertFalse(client.history.enabled());assertFalse(client.learning());
        tap("Settings");tap("Privacy & history");tap("Cloud history");see("Clear cloud history");
        tap("Back");tap("Back");tap("Helpful");tap("Save thought");tap("Write privately");
        final String words=new String(new char[300]).replace('\0','a')+"\n\nSecond paragraph.";
        screen.onActivity(a->{
            EditText input=(EditText)find(a.content,"What’s on your mind?");
            assertFalse(input.isSaveEnabled());input.setText(words);
        });
        screen.recreate();see(words);tap("Keep it");see("Edit writing");
        tap("Profile");tap("Saved thoughts");see(OfflineClient.REFLECTION);see("Edit writing");
        screen.onActivity(a->{
            assertNull(find(a.content,words));
            assertEquals(java.util.Arrays.asList("heart","save","wrote"),client.historyActions);
        });
        tap("Edit writing");see(words);
        screen.onActivity(a->((EditText)find(a.content,"What’s on your mind?")).setText("A new phrase"));
        tap("Keep it");tap("Edit writing");see("A new phrase");see("Delete writing");
        tap("Back");tap("Back");tap("Back");tap("Profile");
        screen.onActivity(a->a.live.end(a,false));
        see("Before you begin");assertTrue(client.prefs.getAll().isEmpty());
    }

    @Test public void clearingRotatesGrantAndDiscardsOfflineSavesWithoutTouchingLearning(){
        begin();see("Helpful");
        client.prefs.edit().putBoolean("learning",true).commit();
        tap("Settings");tap("Privacy & history");see("Cloud history");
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

    @Test public void foregroundAlertUsesReviewedLibraryTextForBothTones(){
        assertEquals(ThoughtLibrary.text(app,"life-001"),EditionMessagingService.preview(app,"life-001"));
        assertEquals(ThoughtLibrary.text(app,"gentle-003"),EditionMessagingService.preview(app,"gentle-003"));
        for(String id:new String[]{null,"unknown-999","not a library id"})
            assertEquals("Your edition is ready.",EditionMessagingService.preview(app,id));
        begin();see("Helpful");tap("Settings");tap("Notifications");see("Two daily editions");
        screen.onActivity(a->assertNull(find(a.body,"Four daily editions")));
    }

    @Test public void currentCacheSurvivesOutageButExpiredAndOtherCityCopiesAreDiscarded() throws Exception {
        begin();see("Helpful");screen.close();client.failEdition=true;
        screen=ActivityScenario.launch(MainActivity.class);see("Helpful");see(OfflineClient.REFLECTION);
        for (String field:new String[]{"expiresMs","city"}) {
            screen.close();
            long window=EditionThought.now(java.time.ZoneId.of("Asia/Kolkata"));
            String key=EditionThought.CACHE+window;
            org.json.JSONObject invalid=new org.json.JSONObject(client.edition(false));
            invalid.put(field,field.equals("city")?"London":1L);
            client.prefs.edit().putString(key,invalid.toString()).commit();
            screen=ActivityScenario.launch(MainActivity.class);see("Write privately");
            localThoughtOnly();assertFalse(client.prefs.contains(key));
        }
    }
    @Test public void sensitiveEditionSuppressesFeedbackAndShare(){
        client.sensitive=true;begin();see("Report this thought");
        screen.onActivity(a->{assertNull(find(a.body,"Share thought"));assertNull(find(a.body,"Helpful"));});
    }
    @Test public void manualCityWithoutPermissions(){
        int notifications=app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS);
        int coarse=app.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION);
        topics();tap("Skip for now");tap("See my edition");see("Helpful");
        assertFalse(client.notifications());assertFalse(client.learning());assertFalse(client.sync());
        assertEquals(coarse,app.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION));
        assertEquals(notifications,app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS));
    }
    @Test public void automaticCityFollowsAnUnambiguousMove(){
        signIn();see("City name");
        screen.onActivity(a->{a.live.automatic=true;a.live.search("Bengaluru","IN",false);});
        see("What moves you?");tap("Skip for now");tap("See my edition");see("Helpful");
        screen.onActivity(a->a.live.search("London","GB",true));
        see("Your editions now follow London, GB. Tap the city to change it.");
        assertEquals("Europe/London",client.prefs.getString("zone",""));
        tap("Settings");tap("Your city");tap("Keep this city manually");
        assertFalse(client.prefs.getBoolean("automatic",true));
    }
    @Test public void legacyPreferencesCanBeRemovedWithoutReenablingTraining(){
        client.prefs.edit().putBoolean("learning",true).putStringSet("pending",java.util.Collections.singleton("test")).commit();
        begin();see("Helpful");
        tap("Settings");screen.onActivity(a->assertNull(find(a.content,"Refresh edition")));
        tap("Privacy & history");screen.onActivity(a->assertNull(find(a.content,"Learn from my activity")));
        tap("Remove past learned preferences");see("Past learned preferences removed.");
        assertFalse(client.learning());assertFalse(client.prefs.contains("withdrawing"));
    }
    @Test public void signOutUnregistersAndClearsLocalAccount(){
        begin();see("Helpful");tap("Profile");
        screen.onActivity(a->a.live.end(a,false));
        see("Before you begin");assertTrue(client.unregistered);
        assertFalse(client.active());assertNull(City.restore(client.prefs));
        assertTrue(client.prefs.getAll().isEmpty());
    }
    @Test public void restoresReturningGoogleProfileWithoutReusingDevicePermission(){
        client.returning=true;signIn();see("Helpful");
        assertEquals("London, England, GB",City.restore(client.prefs).display());
        assertEquals("practical",client.thoughtStyle());assertTrue(client.sync());
        assertTrue(new EditionBook(client.prefs).categories().contains("emotions"));
        assertFalse(client.notifications());assertFalse(client.learning());
    }
    @Test public void cancellingAccountVerificationPreservesAccount(){
        begin();see("Helpful");tap("Profile");client.cancelled=true;
        screen.onActivity(a->a.live.end(a,true));
        see("Delete account");assertTrue(client.active());assertNotNull(City.restore(client.prefs));
    }
    @Test public void deletionAvailableBeforeLocationOrPreferenceCollection(){
        signIn();see("City name");see("Delete account");
        screen.onActivity(a->a.live.end(a,true));
        see("Account deletion requested. You’re signed out and local history is cleared.");
        see("Before you begin");assertFalse(client.active());
    }
    @Test public void reportsSensitiveEditionWithoutLearningOrExternalNavigation(){
        client.sensitive=true;begin();tap("Report this thought");
        screen.onActivity(a->assertFalse(find(a.body,"Send report").isEnabled()));
        tap("Harmful or inappropriate");screen.recreate();tap("Send report");
        see("Report received");assertEquals(5,client.report.size());
        assertEquals("harmful",client.report.get("reason"));
        screen.onActivity(a->assertEquals(a.live.current.thoughtId,client.report.get("itemId")));
        tap("Done");see("Report this thought");
    }
    @Test public void reportCanRetryWithoutSharingThoughtText(){
        begin();see("Helpful");
        tap("Report this thought");tap("Incorrect or misleading");
        client.failReport=true;tap("Send report");see("We couldn’t send the report. Please try again.");
        assertNull(client.report);client.failReport=false;tap("Send report");see("Report received");
        assertEquals(5,client.report.size());assertEquals("incorrect",client.report.get("reason"));
        tap("Done");see(OfflineClient.REFLECTION);
    }
    @Test public void wisdomReportsWithoutAnalytics(){
        client.fixtureDate=DailyCard.FIRST;
        client.companion=true;
        begin();tap("Open one line of wisdom");tap("Report a mistake");
        tap("Incorrect or misleading");tap("Send report");see("Report received");
        assertEquals(5,client.report.size());assertEquals("wisdom",client.report.get("kind"));
        assertEquals(DailyCard.library(app).evening(client.fixtureDate).id,client.report.get("itemId"));
        assertFalse(client.learning());
    }
    @Test public void morningReportHasNoStoryText(){
        client.fixtureDate=DailyCard.FIRST.plusDays(3);
        begin();tap(DAILY);tap("Report a mistake");tap("Something else");
        tap("Send report");see("Report received");assertEquals(5,client.report.size());
        assertEquals("news",client.report.get("kind"));assertFalse(client.report.toString().contains("Dublin"));
    }
    @Test public void opensCountOnceWithoutAnalytics(){
        begin();see("Helpful");tap("Profile");see("1 day here");screen.recreate();see("1 day here");
        screen.onActivity(a->a.live.end(a,false));see("Before you begin");
        assertEquals(0,Visits.count(client.prefs));
    }
    @Test public void settingsReportsDoNotRequireConsent(){
        begin();see("Helpful");tap("Settings");tap("Report this thought");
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
            Bitmap daily=ThoughtShare.render(app,GoodThingFileTest.TITLE+"\n"+
                    new String(new char[420]).replace('\0','M'),1,true,h,"NASA");
            assertEquals(1080,daily.getWidth());assertEquals(h,daily.getHeight());
            for(float row:new float[]{.705f,.74f,.775f}){
                boolean ink=false;
                int y=(int)(h*row)-6;
                for(int x=24;x<1056;x++) if (daily.getPixel(x,y)!=android.graphics.Color.BLACK) ink=true;
                assertTrue("Missing share credit at "+row,ink);
            }
            daily.recycle();
        }
    }
    private void editorTap(String name) {
        // Main-looper idle can precede the new activity's RESUMED event.
        AtomicBoolean tapped=new AtomicBoolean();
        long deadline=SystemClock.elapsedRealtime()+5000;
        while(!tapped.get() && SystemClock.elapsedRealtime()<deadline){
            InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
                for(Activity current:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)){
                    if(!(current instanceof ThoughtShare))continue;
                    View target=find(current.getWindow().getDecorView(),name);
                    if(target==null||!target.isEnabled()||!target.isShown())continue;
                    assertTrue(target.performClick());tapped.set(true);return;
                }
            });
            if(!tapped.get())SystemClock.sleep(30);
        }
        assertTrue("No resumed share editor with control "+name,tapped.get());
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }
    void shot(String file) throws Exception {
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
        SystemClock.sleep(800);shot("signin");
        topics();shot("topics-empty");tap("Life");tap("Emotions");tap("Gentle");tap("Love");shot("topics");
        tap("Continue with my choices");shot("setup");
        tap("See my edition");see("Helpful");shot("light");
        tap("Profile");shot("profile");tap("Back");
        tap("Share thought");shot("share-light");editorTap("Close");
        tap("Settings");tap("Appearance");tap("Dark");tap("Back");tap("Back");see("Helpful");shot("dark");
        tap("Share thought");shot("share");editorTap("Invert");shot("inverted");editorTap("Invert");
        editorTap("Portrait\n4:5");shot("portrait");editorTap("Square\n1:1");shot("square");
        editorTap("Close");
    }

    private static final String OFFER="Would you like one good thing from the world too?";
    private static final String DAILY="One good thing today";
    private void publicFile() {
        client.fixtureDate=DailyCard.FIRST.minusDays(3);
        client.publicFile=GoodThingFileTest.data(client.fixtureDate);
    }
    private void goodShot(String file) throws Exception {
        if (!"true".equals(InstrumentationRegistry.getArguments().getString("captureGoods"))) return;
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        screen.onActivity(a->a.scroll.fullScroll(View.FOCUS_DOWN));
        // Let any previous save confirmation finish before taking a review image.
        if ("offer".equals(file) || "dark".equals(file)) SystemClock.sleep(1900);
        shot(file);
    }

    @Test public void dailySwitchAndSavedCopyOpenOffline() throws Exception {
        publicFile();begin();see("Helpful");see(DAILY);
        screen.onActivity(a->assertNull(find(a.content,OFFER)));
        assertEquals(1,client.goodRequests);
        screen.onActivity(a->assertNull(find(a.content,GoodThingFileTest.TITLE)));
        tap(DAILY);see(GoodThingFileTest.TITLE);see(GoodThing.BYLINE);see(GoodThing.DISCLAIMER);
        goodShot("open");
        tap("Save good thing");see("Remove saved good thing");
        if ("true".equals(InstrumentationRegistry.getArguments().getString("captureGoods"))) {
            tap("Settings");tap("Appearance");tap("Dark");tap("Back");tap("Back");
            see(GoodThingFileTest.TITLE);goodShot("dark");
            tap("Settings");tap("Appearance");tap("Light");tap("Back");tap("Back");
        }
        assertTrue(client.historyActions.isEmpty());
        tap("Settings");tap("Daily card");tap("Back");see("Helpful");
        screen.onActivity(a->{assertNull(find(a.content,DAILY));assertNull(find(a.content,OFFER));});
        client.publicFile=null;
        screen.close();
        screen=ActivityScenario.launch(MainActivity.class);
        see("Write privately");
        tap("Profile");tap("Saved thoughts");tap("Good things");see(GoodThingFileTest.TITLE);
        see("Share good thing");see(GoodThing.DISCLAIMER);goodShot("saved");
        tap("Share good thing");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        if ("true".equals(InstrumentationRegistry.getArguments().getString("captureGoods"))) shot("card");
        editorTap("Close");see("Share good thing");
        java.util.List<String> sources=new java.util.ArrayList<>();
        IntentStubberRegistry.load(intent->{
            if(!Intent.ACTION_VIEW.equals(intent.getAction()))return null;
            sources.add(intent.getDataString());
            return new Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null);
        });
        try {
            tap("Original source · NASA ↗");
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals(java.util.Collections.singletonList(GoodThingFileTest.URL),sources);
        } finally { IntentStubberRegistry.reset(); }
        tap("Remove saved good thing");see("Good things you save will stay on this phone.");
        assertEquals(1,client.goodRequests);
    }

    @Test public void releaseHidesBothUntilTheNextVisit() {
        client.fixtureDate=DailyCard.FIRST;
        begin();see(DAILY);
        tap("Write privately");
        screen.onActivity(a->((EditText)find(a.content,"What’s on your mind?")).setText("Synthetic"));
        tap("Let it go");see("You paused today.");
        screen.recreate();see("Write privately");
        screen.onActivity(a->{assertNull(find(a.content,OFFER));assertNull(find(a.content,DAILY));});
        screen.moveToState(androidx.lifecycle.Lifecycle.State.CREATED);
        screen.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
        see(DAILY);assertEquals(0,client.goodRequests);
    }

    @Test public void lateDownloadIsDiscardedAfterOptOutAndReleaseHidesExistingCard() {
        publicFile();
        client.pendingGood=new com.google.android.gms.tasks.TaskCompletionSource<>();
        begin();see("Helpful");
        assertEquals(1,client.goodRequests);
        tap("Settings");tap("Daily card");tap("Back");
        screen.onActivity(a->client.pendingGood.setResult(GoodThing.read(client.publicFile,client.fixtureDate)));
        screen.onActivity(a->assertNull(find(a.content,DAILY)));
        client.pendingGood=null;
        tap("Settings");tap("Daily card");tap("Back");see(DAILY);
        tap("Write privately");
        screen.onActivity(a->((EditText)find(a.content,"What’s on your mind?")).setText("Synthetic"));
        tap("Let it go");see("You paused today.");
        screen.onActivity(a->assertNull(find(a.content,DAILY)));
        assertEquals(2,client.goodRequests);
        client.publicFile=new String(client.publicFile,java.nio.charset.StandardCharsets.UTF_8)
                .replace("true","false").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        screen.moveToState(androidx.lifecycle.Lifecycle.State.CREATED);
        screen.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
        screen.onActivity(a->assertNull(find(a.content,DAILY)));
        assertEquals(3,client.goodRequests);
    }

    @Test public void noFileBadFileAndMissingDayLeaveTheReaderAlone() {
        client.fixtureDate=DailyCard.FIRST.minusDays(2);begin();see("Helpful");tap("Save thought");
        assertEquals(1,client.goodRequests);
        screen.onActivity(a->assertNull(find(a.content,DAILY)));
        for (byte[] bytes:new byte[][]{new byte[]{'{','}'},
                GoodThingFileTest.data(java.time.LocalDate.parse("2001-02-03"))}) {
            client.publicFile=bytes;
            screen.moveToState(androidx.lifecycle.Lifecycle.State.CREATED);
            screen.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
            see("Write privately");
            screen.onActivity(a->{
                assertNull(find(a.content,DAILY));
                assertNull(find(a.content,OFFER));
                assertEquals("",a.live.message);
            });
        }
        assertEquals(3,client.goodRequests);
    }

    @Test public void dailySeedsStayOfflineAndRotateOncePerTradition(){
        DailyCard library=DailyCard.library(app);
        java.util.Set<String> books=new java.util.HashSet<>();
        java.util.Set<String> headlines=new java.util.HashSet<>();
        for(int round=0;round<3;round++){
            java.util.Set<String> groups=new java.util.HashSet<>();
            for(int i=0;i<9;i++){
                java.time.LocalDate d=DailyCard.FIRST.plusDays(round*9+i);
                DailyCard.Wisdom w=library.evening(d);
                assertNotNull(w);
                assertSame(w,library.evening(d));assertTrue(groups.add(w.tradition));books.add(w.art);
                if(library.testWeek(d))assertTrue(headlines.add(library.morning(d).title));
                else assertNull(library.morning(d));
                screen.onActivity(a->new WisdomArt(a,w.art,false).seek(3930));
            }
        }
        assertEquals(11,books.size());assertEquals(7,headlines.size());
        assertNull(library.evening(DailyCard.FIRST.minusDays(1)));
    }

    private static final class Events implements Usage.State,Usage.Sink {
        private Boolean answer;
        final java.util.List<Usage.Action> recorded=new java.util.ArrayList<>();
        public Boolean choice(){return answer;}
        public void choose(boolean yes){answer=yes;}
        public int masks(){return 0;}
        public void masks(int masks){}
        public boolean start(){assertEquals(Boolean.TRUE,answer);return true;}
        public void stop(){}
        public void count(int days){assertTrue(days>=1 && days<=7);}
        public void record(Usage.Action action){recorded.add(action);}
    }
    private void observe(Events events){
        screen.onActivity(a->{
            a.usage=a.live.usage=new Usage(events,events);
            a.usage.choose(false);
        });
    }

    @Test public void analyticsCountsOnlyDeliberateEveningOpensAfterYes(){
        client.companion=true;client.fixtureDate=DailyCard.FIRST;
        client.prefs.edit().putBoolean("motion",false).commit();
        begin();see("Open one line of wisdom");
        Events events=new Events();observe(events);
        tap("Open one line of wisdom");tap("Close wisdom");
        assertTrue(events.recorded.isEmpty());
        tap("Settings");tap("Analytics");tap("Yes, share");tap("Back");
        tap(ThoughtLibrary.text(app,"life-004"));tap("Close reflection");
        tap("Open one line of wisdom");tap("Close wisdom");
        tap("Settings");tap("Analytics");tap("No, thanks");tap("Back");
        tap("Open one line of wisdom");tap("Close wisdom");
        assertEquals(java.util.Arrays.asList(Usage.Action.REFLECTION,Usage.Action.WISDOM),events.recorded);
    }

    @Test public void analyticsDoesNotCountStoryCollapseSaveOrPrivateWriting(){
        client.fixtureDate=DailyCard.FIRST;begin();see(DAILY);
        Events events=new Events();observe(events);
        tap("Settings");tap("Analytics");tap("Yes, share");tap("Back");
        tap(DAILY);tap("Save good thing");tap(DAILY);
        tap("Write privately");tap("Back");
        assertEquals(java.util.Collections.singletonList(Usage.Action.GOOD_NEWS),events.recorded);
    }

    @Test public void januaryMotionWalkthrough() throws Exception {
        if(!"true".equals(InstrumentationRegistry.getArguments().getString("recordJanuary")))return;
        client.fixtureDate=DailyCard.FIRST;
        client.companion=true;
        client.prefs.edit().putBoolean("dark",true).commit();
        begin();see("Tap the thought");see("Open one line of wisdom");
        String title=ThoughtLibrary.text(app,"life-004");
        SystemClock.sleep(950);
        try(FileOutputStream out=app.openFileOutput("motion-ready",Context.MODE_PRIVATE)){out.write(1);}
        SystemClock.sleep(2300);
        tap(title);see("Write about it");SystemClock.sleep(3200);
        screen.onActivity(a->a.getOnBackPressedDispatcher().onBackPressed());
        SystemClock.sleep(1650);
        screen.onActivity(a->a.scroll.fullScroll(View.FOCUS_DOWN));
        SystemClock.sleep(650);
        tap("Open one line of wisdom");see("Report a mistake");SystemClock.sleep(4700);
        screen.onActivity(a->a.getOnBackPressedDispatcher().onBackPressed());
        SystemClock.sleep(2000);
    }

    @Test public void eveningCardOpensFromItsBoundsAndReturns() throws Exception {
        client.fixtureDate=DailyCard.FIRST;
        client.companion=true;
        client.prefs.edit().putBoolean("dark",true).commit();
        DailyCard.Wisdom book=DailyCard.library(app).evening(client.fixtureDate);
        begin();see("Open one line of wisdom");
        screen.onActivity(a->{
            assertNull(find(a.content,book.line));assertNull(find(a.content,DAILY));
            a.scroll.fullScroll(View.FOCUS_DOWN);
        });
        boolean capture="true".equals(InstrumentationRegistry.getArguments().getString("captureJanuary"));
        if(capture)shot("evening");
        tap("Open one line of wisdom");see(book.line);see("Report a mistake");
        if(capture){SystemClock.sleep(3200);shot("wisdom");}
        screen.onActivity(a->{
            assertTrue(a.reading.panel.getClipToOutline());
            assertEquals(1f,find(a.reading.panel,book.line).getScaleX(),0f);
            a.getOnBackPressedDispatcher().onBackPressed();
        });
        see("Open one line of wisdom");
        SystemClock.sleep(1100);
        screen.onActivity(a->assertNull(a.reading));
        tap("Settings");tap("Daily card");tap("Back");see("Helpful");
        screen.onActivity(a->assertNull(find(a.content,"Open one line of wisdom")));
        assertEquals(0,client.goodRequests);
    }

    @Test public void bundledMorningCanBeSavedAndErasedOnSignOut() throws Exception {
        client.fixtureDate=DailyCard.FIRST.plusDays(3);
        begin();see(DAILY);tap(DAILY);see("Report a mistake");
        see("A rare seabird nests in Dublin");
        screen.onActivity(a->assertNull(find(a.content,GoodThing.DISCLAIMER)));
        if("true".equals(InstrumentationRegistry.getArguments().getString("captureJanuary"))){
            screen.onActivity(a->a.scroll.fullScroll(View.FOCUS_DOWN));shot("morning");
        }
        tap("Save good thing");see("Remove saved good thing");
        screen.onActivity(a->{
            assertEquals("BirdWatch Ireland",a.live.goods.savedItems().get(0).source);
            a.live.end(a,false);
        });
        see("Before you begin");
        for (String key:client.prefs.getAll().keySet()) assertFalse(key.startsWith("good."));
        assertEquals(0,client.goodRequests);
    }

    @Test public void reflectionUsesActualThoughtAndBackReturnsToIt() throws Exception {
        client.companion=true;
        client.prefs.edit().putBoolean("motion",false).commit();
        begin();
        String title=ThoughtLibrary.text(app,"life-004");
        see("Tap the thought");
        final View[] source={null};
        screen.onActivity(a->source[0]=find(a.content,title));
        tap(title);see("Write about it");see("Report a mistake");
        screen.onActivity(a->{
            assertSame(source[0],find(a.content,title));
            assertEquals(.72f,source[0].getScaleX(),.01f);
        });
        if("true".equals(InstrumentationRegistry.getArguments().getString("captureJanuary")))shot("reflection");
        screen.onActivity(a->a.getOnBackPressedDispatcher().onBackPressed());
        see("Tap the thought");
        screen.onActivity(a->{
            assertSame(source[0],find(a.content,title));
            assertEquals(1f,source[0].getScaleX(),0f);
            assertNull(a.reading);
        });
        tap(title);tap("Write about it");see("What’s on your mind?");
    }

    @Test public void reflectionCanReverseDuringFlight(){
        client.companion=true;begin();see("Tap the thought");
        tap(ThoughtLibrary.text(app,"life-004"));
        SystemClock.sleep(130);
        screen.onActivity(a->a.getOnBackPressedDispatcher().onBackPressed());
        SystemClock.sleep(350);
        screen.onActivity(a->assertNull(a.reading));
    }

    @Test public void unknownOrUnreviewedReflectionDoesNotOpen(){
        assertNull(Reflection.find(app,OfflineClient.REFLECTION));
        assertFalse(Reflection.valid("Unfinished."));
        assertFalse(Reflection.valid("Two?\n\nMore?"));
        begin();see("Helpful");
        screen.onActivity(a->assertNull(find(a.content,"Tap the thought")));
    }
}
