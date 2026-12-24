package com.statify.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.*;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import org.junit.*;
import static org.junit.Assert.*;

public class AppFlows {
    ActivityScenario<MainActivity> screen;

    @Before public void start(){
        Context c=ApplicationProvider.getApplicationContext();
        for(String id:new String[]{"session","local","device"})
            c.getSharedPreferences(id,0).edit().clear().commit();
        c.getSharedPreferences("local",0).edit().putBoolean("motion",false).commit();
        screen=ActivityScenario.launch(MainActivity.class);
    }
    @After public void close(){screen.close();}
    View find(View v,String part){
        if(part.equals(v.getContentDescription()))return v;
        if(v instanceof TextView && ((TextView)v).getText().toString().contains(part))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int n=0;n<g.getChildCount();n++){
                View match=find(g.getChildAt(n),part);if(match!=null)return match;
            }
        }
        return null;
    }
    void tap(String name){screen.onActivity(a->{
        View v=find(a.body,name);assertNotNull(name,v);
        while(!v.isClickable())v=(View)v.getParent();
        assertTrue(v.isEnabled());assertTrue(v.performClick());
    });}
    void see(String name){screen.onActivity(a->assertNotNull(name,find(a.body,name)));}
    void begin(){
        tap("Continue as guest");tap("Nature");tap("Continue");tap("See my edition");
    }
    @Test public void themePersists(){
        begin();tap("Settings");tap("Appearance");tap("Dark");screen.recreate();
        screen.onActivity(a->assertEquals(0xff000000,a.PAPER));tap("Light");
        screen.onActivity(a->assertEquals(0xffffffff,a.PAPER));
    }
    @Test public void launch(){
        see("Sign in with device lock");begin();see("Around you");see("Next edition");
        tap("Profile");tap("Sign out");see("Continue as guest");
    }
    @Test public void navigate(){
        begin();tap("Around you");see("Fictional sample");tap("Back");
        tap("Older edition");screen.onActivity(a->assertEquals(1,a.historyIndex));
        tap("Settings");tap("Preview editions");tap("Morning");see("Morning edition");
    }
    @Test public void createEditSaveReopen(){
        begin();tap("Helpful");screen.recreate();see("Feedback saved");see("Nature");
        tap("Profile");tap("Interests");tap("Politics");tap("Philanthropy");tap("Save interests");
        screen.recreate();see("3 selected");
        tap("Back");see("Feedback saved");
    }
    @Test public void rejectInvalidInput(){
        tap("Continue as guest");screen.onActivity(a->assertFalse(find(a.body,"Continue").isEnabled()));
        tap("Sports");tap("Continue");tap("See my edition");
        tap("Settings");tap("Preview editions");tap("Preview a sensitive");see("Local update");
        screen.onActivity(a->assertNull(find(a.body,"Helpful")));
        tap("Local update");see("Fictional sample");
        screen.onActivity(a->assertNull(find(a.body,"Share thought")));
    }
    @Test public void recoverOffline(){
        begin();screen.close();screen=ActivityScenario.launch(MainActivity.class);
        see("Nature");see("Next edition");
    }
    @Test public void imageRatios(){
        Context c=ApplicationProvider.getApplicationContext();
        for(int height:new int[]{1920,1350,1080}){
            Bitmap b=ThoughtShare.render(c,"Some things unfold while the city sleeps.",1,false,height);
            assertEquals(1080,b.getWidth());assertEquals(height,b.getHeight());
            assertEquals(0xffffffff,b.getPixel(0,0));b.recycle();
        }
    }
    @Test public void olderEditionAndClear(){
        begin();
        screen.onActivity(a->{
            long id=a.currentWindow();
            EditionBook.Entry current=a.book.current(id,false,false);
            assertEquals(current.story.headline,a.book.earlier(id+1).get(0).story.headline);
            assertFalse(a.book.earlier(id+1).get(0).example);
            a.book.clearHistory();
            assertTrue(a.book.earlier(id+1).isEmpty());
        });
    }

    @Test public void preparingPilotChoicesNeverJoinsOrRequestsPermission(){
        Context context=ApplicationProvider.getApplicationContext();
        String permission=android.Manifest.permission.POST_NOTIFICATIONS;
        int before=context.checkSelfPermission(permission);
        assertTrue(com.google.firebase.FirebaseApp.getApps(context).isEmpty());
        tap("Continue as guest");tap("Nature");tap("Continue");
        if(BuildConfig.FIREBASE_CONFIGURED){
            tap("Try live editions");
            see("Connect to Bengaluru");
            see("Read in the app without push notifications");
            screen.onActivity(a->{
                assertFalse(a.live.sync);assertFalse(a.live.reminders);
                assertNull(find(a.body,"Thought style"));
            });
            tap("Sync interests");see("Thought style");
            tap("Edition reminders");see("Send a notification token");
            // Back abandons the draft. Never press Connect or invoke the permission flow.
            tap("Back");tap("Settings");tap("Live editions");
            screen.onActivity(a->{
                assertFalse(a.live.sync);assertFalse(a.live.reminders);
                assertFalse(a.live.client.active());
                assertFalse(a.live.client.training());
                assertNull(find(a.body,"Thought style"));
            });
        }else{
            screen.onActivity(a->assertNull(find(a.body,"Try live editions")));
            tap("See my edition");tap("Settings");
            screen.onActivity(a->assertNull(find(a.body,"Live editions")));
        }
        assertEquals(before,context.checkSelfPermission(permission));
        assertTrue(com.google.firebase.FirebaseApp.getApps(context).isEmpty());
    }

    @Test public void liveHistoryFeedbackAndSamplesStaySeparate() throws Exception {
        begin();
        Context context=ApplicationProvider.getApplicationContext();
        android.content.SharedPreferences prefs=context.getSharedPreferences("local",0);
        EditionBook book=new EditionBook(prefs);
        long id=EditionBook.window(java.time.LocalDate.of(2026,12,24),1);
        long now=System.currentTimeMillis();
        org.json.JSONObject data=new org.json.JSONObject()
                .put("editionId","2026-12-24-1").put("localDate","2026-12-24").put("slot",1)
                .put("publishedMs",now-60000).put("expiresMs",now+3600000)
                .put("publisher","Example").put("url","https://news.example/garden")
                .put("headline","The garden opens").put("thought","Leave room for shade.")
                .put("topic","nature").put("sensitive",false);
        LiveEdition item=new LiveEdition(data,id);
        item.cache(prefs);
        assertNotNull(LiveEdition.cached(prefs,id));
        assertNull(LiveEdition.cached(context.getSharedPreferences("device",0),id));
        assertEquals(1,LiveEdition.earlier(prefs,id+1).size());

        book.vote(new EditionBook.Entry(id,0,true),true);
        assertEquals(.5,book.summary().get("nature"),.0001);
        book.vote(new EditionBook.Entry(new LiveEdition(data.put("sensitive",true),id)),true);
        assertEquals(.5,book.summary().get("nature"),.0001);
        book.vote(new EditionBook.Entry(item),true);
        book.vote(new EditionBook.Entry(item),false);
        assertEquals(2.0/3,book.summary().get("nature"),.0001);
        book.clearHistory();
        assertNull(LiveEdition.cached(prefs,id));
        assertEquals(2.0/3,book.summary().get("nature"),.0001);
        book.forgetVotes();
        assertEquals(.5,book.summary().get("nature"),.0001);
        prefs.edit().putBoolean("remember",false).apply();
        item.cache(prefs);
        assertFalse(prefs.contains(LiveEdition.CACHE+id));
        assertTrue(com.google.firebase.FirebaseApp.getApps(context).isEmpty());
    }
}
