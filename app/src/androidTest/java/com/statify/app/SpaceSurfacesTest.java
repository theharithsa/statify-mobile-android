package com.statify.app;

import android.content.Intent;
import android.graphics.*;
import android.view.View;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import com.statify.app.StatifyWidgets.Kind;
import java.io.*;
import java.time.*;
import java.util.*;
import org.json.*;
import org.junit.*;
import static org.junit.Assert.*;

public final class SpaceSurfacesTest {
    private final AppFlows flow=new AppFlows();
    private final boolean capture="true".equals(InstrumentationRegistry.getArguments().getString("captureGuide"));
    @Before public void start(){flow.start();}
    @After public void close(){flow.close();}

    @Test public void guideLeavesSignInAvailableAndReopensFromSettings() throws Exception {
        flow.see("A minute for you.");
        if(capture){android.os.SystemClock.sleep(920);flow.shot("intro");}
        flow.tap("Next");flow.see("Tap to go deeper.");
        flow.tap("Next");flow.tap("Next");flow.see("Come back anytime.");
        flow.see("Sign in with Google");flow.tap("Back");flow.see("Make it yours.");
        flow.topics();flow.tap("Life");flow.tap("Continue with my choices");
        flow.see("Start with the words.");
        if(capture)flow.shot("setup");
        flow.tap("See my edition");flow.tap("Settings");flow.tap("How to use Statify");
        flow.tap("Next");flow.see("Keep what matters.");flow.tap("Next");flow.see("Write for yourself.");
        flow.tap("Next");flow.see("Set your own pace.");
    }

    @Test public void shareOpensFromSkyAndFarReading() throws Exception {
        enter();
        flow.tap("Share");flow.editorTap("Portrait\n4:5");flow.editorTap("Invert");
        if(capture)flow.shot("sharing");
        flow.editorTap("Square\n1:1");flow.editorTap("Close");
        flow.tap("One far thing");flow.tap("Share");flow.editorTap("Story\n9:16");
        if(capture)flow.shot("sharingFar");
        flow.editorTap("Close");flow.see("Write about it");
    }

    private void enter(){
        flow.client.prefs.edit().putBoolean(SpaceFacts.PREVIEW,true).putBoolean("motion",false)
                .putBoolean("universe.sound",false).commit();
        flow.topics();flow.tap("Space");flow.tap("Continue with my choices");flow.tap("See my edition");
        flow.see("Your sky");
    }
    @Test public void widgetsOpenTheirOwnEditionAndNeverCountAVisit() throws Exception {
        enter();
        int before=Visits.count(flow.client.prefs);
        ZoneId zone=ZoneId.of(City.restore(flow.client.prefs).zone);
        ZonedDateTime now=ZonedDateTime.now(zone);
        WidgetState previous=WidgetState.read(flow.app,now.minusHours(12).toInstant());
        SpaceFacts.Fact fact=new SpaceFacts(flow.app,flow.client.prefs).forWindow(previous.window,false);
        assertNotNull(previous.scene);assertEquals(fact.id,previous.thoughtId);
        assertEquals(fact.text,previous.thought);assertEquals(fact.scene.name,previous.scene.name);
        Intent read=WidgetTap.intent(flow.app,25,Kind.THOUGHT,previous);
        assertFalse(read.toUri(0).contains(fact.text));
        assertNotNull(WidgetTap.read(flow.app,read));
        assertEquals(before,Visits.count(flow.client.prefs));
        flow.screen.onActivity(a->a.onNewIntent(read));flow.see(fact.close);
        flow.screen.onActivity(a->a.back());
        Intent write=WidgetTap.intent(flow.app,26,Kind.WRITE,WidgetState.read(flow.app));
        flow.screen.onActivity(a->a.onNewIntent(write));flow.see("Let it drift");
        assertEquals(before,Visits.count(flow.client.prefs));
    }
    private String calendar(String id,LocalDate date) throws Exception{
        JSONArray list=new JSONArray();
        for(String slot:new String[]{"morning","evening","far"}){
            JSONObject f=new JSONObject().put("id","space-"+id+"-"+slot).put("slot",slot).put("name","Sample")
                    .put("day",date.toString()).put("reviewed",true).put("text",id+" "+slot)
                    .put("source","NASA").put("url","https://science.nasa.gov/moon/").put("scene","moon")
                    .put("reading",new JSONArray().put("Synthetic first").put("Synthetic second")).put("close",id+"?");
            list.put(f);
        }
        return new JSONObject().put("open",true).put("facts",list).toString();
    }
    @Test public void withdrawnFactFallsBackToCurrentReading() throws Exception {
        enter();
        LocalDate today=Visits.date(WidgetState.read(flow.app).window);
        flow.client.prefs.edit().putBoolean(SpaceFacts.PREVIEW,false).putBoolean(SpaceFacts.OPEN,true)
                .putString(SpaceFacts.CALENDAR,calendar("original",today)).commit();
        Intent original=WidgetTap.intent(flow.app,23,Kind.THOUGHT,WidgetState.read(flow.app));
        flow.client.prefs.edit().putString(SpaceFacts.CALENDAR,calendar("replacement",today)).commit();
        flow.screen.recreate();flow.see("Your sky");
        flow.screen.onActivity(a->a.onNewIntent(original));flow.see("replacement?");
        flow.screen.onActivity(a->assertNull(flow.find(a.content,"original?")));
    }
    private void image(String name,Bitmap image){
        if(!capture)return;
        File dir=new File(flow.app.getFilesDir(),"screens");dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){
            assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,out));
        }catch(IOException error){throw new AssertionError(error);}
    }
    @Test public void allFourWidgetsAndThreeShareRatios() throws Exception {
        enter();
        String words="Saturn’s rings are made of separate pieces.";
        SpaceScene scene=SpaceScene.forKey("saturn");
        flow.screen.onActivity(a->{
            for(Kind k:Kind.values()){
                RemoteViews widget=WidgetViews.make(a,k.action,k.width,k.height,words,12,true,true,true,4,scene);
                View view=widget.apply(a,new FrameLayout(a));
                ImageView art=view.findViewById(k==Kind.ALL?R.id.widget_art:R.id.widget_root);
                Bitmap bitmap=((android.graphics.drawable.BitmapDrawable)art.getDrawable()).getBitmap();
                assertTrue(bitmap.getWidth()>0);
                image(k.action,bitmap);
            }
        });
        try(SpaceRenderer gl=new SpaceRenderer(flow.app,720,1440)){
            Bitmap sky=gl.draw("space-test-saturn",scene,false,.5f,1,0);
            for(int height:new int[]{1080,1350,1920}){
                Bitmap card=SpaceCard.draw(flow.app,sky,scene,words,"NASA","evening",true,height);
                assertEquals(height,card.getHeight());assertEquals(1080,card.getWidth());
                assertNotEquals(card.getPixel(540,72),card.getPixel(540,height-12));
                image("share"+height,card);card.recycle();
            }
            sky.recycle();
        }
    }
}
