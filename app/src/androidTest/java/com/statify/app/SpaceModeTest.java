package com.statify.app;

import android.widget.EditText;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;

public final class SpaceModeTest {
    private final AppFlows flow=new AppFlows();
    @Before public void start(){flow.start();}
    @After public void close(){flow.close();}
    private void photo(String name) throws Exception {
        if("true".equals(InstrumentationRegistry.getArguments().getString("spaceCaptures")))flow.shot(name);
    }
    private void preview(){
        flow.client.prefs.edit().putBoolean(SpaceFacts.PREVIEW,true).putBoolean("motion",false)
                .putBoolean("universe.sound",false).commit();
        flow.topics();flow.tap("Space");
    }
    @Test public void renderEverySceneAtBothDistances() throws Exception {
        String[] keys=("sun blue-star red-star mercury venus earth moon mars jupiter saturn uranus neptune "+
                "nebula nebula-rose nebula-gold galaxy milky-way comet black-hole voyager station unknown").split(" ");
        try(SpaceRenderer gl=new SpaceRenderer(flow.app,450,975)){
            for(String key:keys)for(float distance:new float[]{0,1}){
                android.graphics.Bitmap image=gl.draw("space-morning-01",SpaceScene.forKey(key),true,.45f,distance,0);
                int first=image.getPixel(0,0);
                boolean varied=false;
                for(int y=0;y<image.getHeight();y+=22)
                    if(first!=image.getPixel(240,y))varied=true;
                image.recycle();
                assertTrue(key,varied);
            }
        }
    }
    @Test public void closedByDefault(){
        flow.topics();
        flow.screen.onActivity(a->assertNull(flow.find(a.content,"Space")));
    }
    @Test public void mixedHasOrdinaryHome(){
        preview();flow.tap("Life");flow.tap("Continue with my choices");flow.tap("See my edition");flow.tap("Skip");
        flow.see("Profile");
        flow.screen.onActivity(a->assertFalse(a.universe.inside()));
    }
    @Test public void journeyCanBeSkippedAndPlaysOnce(){
        preview();
        flow.client.prefs.edit().putBoolean("motion",true).commit();
        flow.tap("Continue with my choices");
        flow.screen.onActivity(a->{
            if(a.motion())assertTrue(a.universe.skip());
        });
        flow.tap("See my edition");flow.tap("Skip");flow.see("Your sky");
        flow.screen.onActivity(a->{
            if(a.motion())assertTrue(a.prefs.getBoolean("universe.travelled",false));
        });
        flow.screen.recreate();flow.see("Your sky");
    }
    @Test public void calendarUsesSceneAndRejectsOldBodyAndDrafts() throws Exception {
        org.json.JSONObject row=new org.json.JSONObject()
            .put("id","space-sample").put("text","A synthetic sample.")
            .put("slot","morning").put("source","NASA").put("url","https://science.nasa.gov/moon/")
            .put("reading",new org.json.JSONArray().put("A").put("B"))
            .put("close","Test?").put("body","sun").put("reviewed",true);
        assertEquals("nebula",new SpaceFacts.Fact(row,false).scene.name);
        assertEquals("nebula",new SpaceFacts.Fact(row.put("scene","unknown"),false).scene.name);
        assertEquals("moon",new SpaceFacts.Fact(row.put("scene","moon"),false).scene.name);
        row.put("reviewed",false);
        try {new SpaceFacts.Fact(row,false);fail("Draft in public feed");}
        catch(IllegalArgumentException held){ /* expected */ }
    }
    @Test public void enterReadWriteReturn() throws Exception {
        preview();
        SpaceFacts book=new SpaceFacts(flow.app,flow.client.prefs);
        assertEquals(21,book.facts.size());
        assertEquals("nebula",SpaceScene.forKey("new-planet").name);
        flow.tap("Continue with my choices");flow.tap("See my edition");flow.tap("Skip");flow.see("Your sky");
        if("true".equals(InstrumentationRegistry.getArguments().getString("spaceCaptures")))android.os.SystemClock.sleep(1600);photo("sky");
        int visits=Visits.count(flow.client.prefs);
        flow.tap("Go closer");flow.see("Travel on");flow.see("Report this fact");photo("closer");
        flow.screen.onActivity(a->{
            SpaceFacts.Fact fact=book.forWindow(a.currentWindow(),false);
            assertNotNull(flow.find(a.content,fact.close));
            a.back();
        });
        flow.tap("One far thing");flow.see("Write about it");photo("far");
        flow.screen.onActivity(a->{
            assertNotNull(flow.find(a.content,book.forWindow(a.currentWindow(),true).close));
            a.back();
        });
        flow.tap("Write");flow.see("Let it drift");
        flow.screen.onActivity(a->((EditText)flow.find(a.content,"What’s on your mind?")).setText("Synthetic star"));
        flow.tap("Keep as a star");flow.tap("Settings");flow.see("Music");
        flow.tap("Come back to Earth");flow.see("What moves you?");
        assertEquals(visits,Visits.count(flow.client.prefs));
        flow.screen.onActivity(a->{
            assertTrue(a.selection.isEmpty());
            assertTrue(a.pauses.items().stream().anyMatch(item->item.line.equals("Synthetic star")));
            assertFalse(a.universe.inside());
        });
    }
}
