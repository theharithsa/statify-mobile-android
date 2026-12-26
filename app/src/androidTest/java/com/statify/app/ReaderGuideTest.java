package com.statify.app;

import android.view.View;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;

public final class ReaderGuideTest {
    private final AppFlows flow=new AppFlows();
    private final boolean capture="true".equals(InstrumentationRegistry.getArguments().getString("captureGuide"));
    @Before public void start(){flow.start();}
    @After public void close(){flow.close();}
    private void shot(String name) throws Exception {if(capture)flow.shot(name);}
    private void enter(boolean dark) throws Exception {
        flow.see("Sign in with Google");flow.see("Link device");
        if(capture)android.os.SystemClock.sleep(1400);
        flow.client.prefs.edit().putBoolean("dark",dark).apply();
        flow.screen.onActivity(a->a.draw(0));
        shot(dark?"welcome-dark":"welcome");
        flow.topics();flow.tap("Life");flow.tap("Continue with my choices");
        flow.tap("See my edition");
        flow.see("Read today’s words");
        flow.screen.onActivity(a->{
            assertNull(flow.find(a.content,"See my edition"));
            assertNull(flow.find(a.content,"Edition reminders"));
            assertNull(a.navigation);
        });
        shot(dark?"why-dark":"why");
    }
    @Test public void firstReadingIsRealOptionalAndReplayable() throws Exception {
        enter(false);
        flow.tap("Read today’s words");
        flow.see("Open reading");
        String[] words={""};
        flow.screen.onActivity(a->{
            for(int i=0;i<a.body.getChildCount();i++){
                View v=a.body.getChildAt(i);
                if(v instanceof TextView&&v.isClickable())words[0]=((TextView)v).getText().toString();
            }
            assertFalse(words[0].isEmpty());
        });
        shot("words");flow.tap(words[0]);flow.see("Save for later");
        shot("open");
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        flow.screen.onActivity(a->{
            a.scroll.scrollTo(0,a.body.getHeight());
            assertFalse(a.scroll.canScrollVertically(1));
            for(String action:new String[]{"Skip","Save for later","Continue"}){
                View v=flow.find(a.content,action);
                android.graphics.Rect visible=new android.graphics.Rect();
                assertTrue(action,v.getGlobalVisibleRect(visible));
                assertEquals(action,v.getHeight(),visible.height());
            }
        });
        flow.screen.recreate();flow.see(words[0]);flow.see("Save for later");
        flow.tap("Save for later");flow.see("Find it in Profile → Saved");shot("kept");
        flow.tap("Continue");flow.see("Write");shot("private");
        flow.tap("Write");flow.see("Keep it");
        flow.screen.onActivity(a->{
            assertTrue((a.getWindow().getAttributes().flags&android.view.WindowManager.LayoutParams.FLAG_SECURE)!=0);
            a.getOnBackPressedDispatcher().onBackPressed();
        });
        flow.see("What came to mind?");flow.tap("Continue");flow.see("Start my day");shot("return");
        flow.tap("More ways to use Statify");flow.see("Find a favourite");shot("more");
        flow.tap("Back");flow.see("Come back anytime.");
        int days=Visits.count(flow.client.prefs);
        flow.tap("Start my day");flow.see(words[0]);flow.see("Write");
        flow.tap("Profile");flow.tap("Saved");flow.see(words[0]);flow.tap("Back");flow.tap("Back");
        flow.tap("Settings");flow.tap("How to use Statify");
        flow.tap("Read today’s words");flow.tap("Open reading");flow.see("Find it in Profile → Saved");
        flow.tap("Back");flow.see("Open reading");flow.tap("Skip");flow.see("Personalisation");
        assertEquals(days,Visits.count(flow.client.prefs));
    }
    @Test public void restrictedReadingStaysRestricted(){
        flow.client.sensitive=true;
        flow.topics();flow.tap("Life");flow.tap("Continue with my choices");flow.tap("See my edition");
        flow.tap("Read today’s words");flow.tap("Open reading");
        flow.see("This hour asks nothing of you.");
        flow.screen.onActivity(a->{
            assertNull(flow.find(a.content,"Share thought"));
            assertNull(flow.find(a.content,"Read the source ↗"));
            assertNull(flow.find(a.content,"Helpful"));
        });
        flow.tap("Skip");flow.see("Write");
    }

    @Test public void actualFactWithoutSpoilers(){
        flow.client.prefs.edit().putBoolean(SpaceFacts.PREVIEW,true).putBoolean("motion",false)
                .putBoolean("universe.sound",false).commit();
        flow.topics();flow.tap("Space");flow.tap("Continue with my choices");flow.tap("See my edition");
        flow.tap("Read today’s words");flow.tap("Open reading");
        flow.screen.onActivity(a->{
            SpaceFacts.Fact f=a.universe.guideFact();
            assertNotNull(f);assertNotNull(flow.find(a.content,f.first));assertNotNull(flow.find(a.content,f.text));
        });
        flow.tap("Continue");flow.tap("Write");flow.see("Keep as a star");
        flow.screen.onActivity(a->a.getOnBackPressedDispatcher().onBackPressed());
        flow.tap("Skip");flow.see("Your sky");
    }
    @Test public void canLeaveWithoutSavingOrMotion() throws Exception {
        flow.client.prefs.edit().putBoolean("motion",false).apply();
        enter(true);flow.tap("Read today’s words");flow.tap("Open reading");
        flow.see("Save for later");shot("read-dark");
        flow.screen.onActivity(a->{
            assertEquals(1f,a.body.getAlpha(),0f);assertEquals(0f,a.body.getTranslationY(),0f);
            a.getOnBackPressedDispatcher().onBackPressed();
        });
        flow.tap("Open reading");flow.tap("Continue");flow.tap("Continue");flow.tap("Start my day");flow.see("Write");
        flow.screen.onActivity(a->assertFalse(a.live.client.saved.marked(a.homeEdition.item())));
        flow.screen.recreate();flow.see("Write");
    }
}
