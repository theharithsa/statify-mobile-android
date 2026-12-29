package com.statify.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.widget.FrameLayout;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.time.*;
import java.util.*;
import org.json.*;
import org.junit.*;
import static org.junit.Assert.*;

public final class ReaderIntegrationTest {
    private final AppFlows flow=new AppFlows();
    private JSONArray definitions;
    private final boolean shots="true".equals(InstrumentationRegistry.getArguments().getString("captureReader"));
    @Before public void start()throws Exception{
        flow.start();
        StringBuilder raw=new StringBuilder();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(flow.app.getAssets().open("reader/manifest.json")))){
            for(String line;(line=in.readLine())!=null;)raw.append(line);
        }
        definitions=new JSONArray(raw.toString());
    }
    @After public void close(){flow.close();}
    private JSONObject calendar()throws Exception{
        String[] sample={"What changes when two waves meet?", "A little order in a grain of salt.",
            "A drop of water rests on a leaf.", "A moment before the skids leave the ground.",
            "Some choices are still yours.", "Look for the wind in a painted field."};
        JSONArray packs=new JSONArray();
        String day=LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(1).toString();
        for(int i=0;i<definitions.length();i++){
            JSONObject m=definitions.getJSONObject(i);
            String key=m.getString("category");
            JSONArray entries=new JSONArray();
            for(int j=0;j<3;j++){
                JSONObject e=new JSONObject();
                for(String field:new String[]{"category","scene","url","source"})e.put(field,m.getString(field));
                e.put("id",key+"-00000000000000000000000"+j+"-001").put("day",day)
                    .put("slot",ReaderCatalog.SLOTS.get(j)).put("text",sample[i])
                    .put("reading",new JSONArray().put("First test paragraph.").put("Second test paragraph."))
                    .put("close","What do you notice "+j+"?");
                entries.put(e);
            }
            packs.put(new JSONObject().put("category",key).put("entries",entries));
        }
        return new JSONObject().put("day",day).put("packs",packs).put("version",1);
    }
    private void install(String content){
        flow.client.prefs.edit().putBoolean("motion",false).putString(ReaderCatalog.KEY,content)
            .putLong(ReaderCatalog.UNTIL,System.currentTimeMillis()+3600000).commit();
    }
    private void enter()throws Exception{
        install(calendar().toString());
        flow.topics();
        for(int i=0;i<6;i++)flow.see(definitions.getJSONObject(i).getString("name"));
        flow.tap(definitions.getJSONObject(0).getString("name"));flow.tap("Continue with my choices");
        flow.tap("See my edition");flow.tap("Read today’s words");
        flow.tap("Open reading");flow.see("First test paragraph.");flow.tap("Skip");flow.see("Read more");
    }
    @Test public void emulatorPayloadOrLocalCalendar()throws Exception{
        String raw=calendar().toString();
        if("true".equals(InstrumentationRegistry.getArguments().getString("readerBridge"))){
            raw=new String(java.nio.file.Files.readAllBytes(new File(flow.app.getFilesDir(),"emulator.json").toPath()),"UTF-8");
        }
        ReaderCatalog data=ReaderCatalog.parse(flow.app,raw);
        assertEquals(18,data.rows.size());
        enter();
        install(raw);
        for(String key:ReaderCatalog.IDS){
            flow.screen.onActivity(a->{
                a.prefs.edit().putStringSet("categories",Collections.singleton(key)).commit();
                a.reset(MainActivity.HOME);
                assertEquals(key,a.subjects.current().category);
            });
            String id=WidgetState.read(flow.app).thoughtId;
            assertEquals(key,data.rows.get(id).category);
            flow.tap("Read more");flow.see(data.rows.get(id).data.getJSONArray("reading").getString(0));
            flow.screen.onActivity(a->a.back());
        }
    }
    @Test public void allLayoutsAndRealActions()throws Exception{
        enter();
        for(int i=0;i<6;i++){
            String key=ReaderCatalog.IDS.get(i);
            flow.screen.onActivity(a->{
                a.prefs.edit().putStringSet("categories",Collections.singleton(key)).putBoolean("dark",false).commit();
                a.reset(MainActivity.HOME);assertTrue(a.subjects.immersive());
            });
            if(shots)flow.shot("real-"+i);
            flow.tap("Read more");flow.see("First test paragraph.");
            if(shots)flow.shot("detail-"+i);
            if(i==0){flow.screen.recreate();flow.see("First test paragraph.");}
            flow.screen.onActivity(a->assertFalse(a.subjects.current().pause(a,a.currentWindow()).tracksEdition()));
            flow.tap("Save thought");flow.see("Remove saved thought");
            flow.tap("Share");flow.editorTap("Portrait\n4:5");flow.editorTap("Invert");
            flow.editorTap("Square\n1:1");flow.editorTap("Close");
            flow.screen.onActivity(a->a.back());
            flow.tap("One more thing   ↗");flow.see("What do you notice 2?");
            flow.screen.onActivity(a->a.back());flow.tap("Write");flow.see("Let it go");
            flow.screen.onActivity(a->assertTrue(a.subjects.immersive()));
            flow.screen.onActivity(a->a.back());flow.see("Read more");
            flow.screen.onActivity(a->{a.prefs.edit().putBoolean("dark",true).commit();a.draw(0);});
            if(shots){android.os.SystemClock.sleep(2350);flow.shot("night-"+i);}
            flow.tap("Settings");flow.screen.onActivity(a->{assertTrue(a.subjects.immersive());a.back();});
        }
        flow.tap("Saved");
        flow.screen.onActivity(a->assertTrue(a.pauses.items().size()>=6));
        if(shots)flow.shot("saved-example");
        flow.tap("What changes when two waves meet?");
        flow.see("First test paragraph.");
        flow.screen.onActivity(a->{assertEquals(ReaderMode.PAGE,a.page);a.back();assertEquals(MainActivity.SAVED,a.page);});
    }
    @Test public void widgetRoutesAndExpiry()throws Exception{
        enter();
        int visits=Visits.count(flow.client.prefs);
        WidgetState prior=WidgetState.read(flow.app,Instant.now().minusSeconds(43200));
        assertTrue(ReaderCatalog.id(prior.thoughtId));
        ReaderCatalog.Entry previous=ReaderCatalog.find(flow.app,prior.thoughtId);
        for(StatifyWidgets.Kind k:StatifyWidgets.Kind.values()){
            android.widget.RemoteViews rv=ReaderWidgets.views(flow.app,k,previous,k.width,k.height,visits);
            flow.screen.onActivity(a->assertNotNull(rv.apply(a,new FrameLayout(a))));
        }
        assertEquals(visits,Visits.count(flow.client.prefs));
        Intent write=WidgetTap.intent(flow.app,33,StatifyWidgets.Kind.WRITE,prior);
        flow.screen.onActivity(a->a.onNewIntent(write));flow.see("Let it go");
        flow.screen.onActivity(a->{assertEquals(previous.id,a.live.writing.thoughtId);a.back();});
        Intent days=WidgetTap.intent(flow.app,33,StatifyWidgets.Kind.DAYS,prior);
        flow.screen.onActivity(a->a.onNewIntent(days));flow.see("Read more");
        Intent pin=WidgetTap.intent(flow.app,33,StatifyWidgets.Kind.THOUGHT,prior);
        flow.screen.onActivity(a->a.onNewIntent(pin));flow.see(previous.data.getString("close"));
        flow.screen.onActivity(a->a.back());
        JSONObject data=calendar();
        data.getJSONArray("packs").getJSONObject(0).getJSONArray("entries").remove(ReaderCatalog.SLOTS.indexOf(previous.slot));
        install(data.toString());
        flow.screen.onActivity(a->a.onNewIntent(pin));
        flow.see(ReaderCatalog.find(flow.app,WidgetState.read(flow.app).thoughtId).data.getString("close"));
        flow.client.prefs.edit().putLong(ReaderCatalog.UNTIL,0).commit();
        assertNull(ReaderCatalog.find(flow.app,prior.thoughtId));
        flow.screen.onActivity(a->{a.reset(MainActivity.HOME);assertFalse(a.subjects.immersive());});
    }
    @Test public void shapeMixedAndExport()throws Exception{
        JSONObject data=calendar();
        ReaderCatalog lib=ReaderCatalog.parse(flow.app,data.toString());
        assertEquals(6,lib.packs.size());
        Set<String> mixed=new HashSet<>(ReaderCatalog.IDS);
        Set<String> picked=new HashSet<>();
        long day=LocalDate.now().toEpochDay();
        for(int i=0;i<6;i++)picked.add(lib.current(mixed,(day+i/2)*4+1+2*(i%2)).category);
        assertEquals(mixed,picked);
        for(ReaderCatalog.Entry e:lib.rows.values())for(boolean dark:new boolean[]{false,true})
            for(ReaderCards.Kind k:ReaderCards.Kind.values()){
                flow.screen.onActivity(a->{
                    Bitmap b=new ReaderCards(a,e.pack,e.text,dark,0,134).render(k);
                    if(!k.widget()){assertEquals(1080,b.getWidth());assertEquals(k.h*3,b.getHeight());}
                    if(shots&&!dark&&e.slot.equals("morning")){
                        try(OutputStream out=a.openFileOutput(e.category+"-"+k.name()+".png",0)){
                            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
                        }catch(IOException ex){throw new AssertionError(ex);}
                    }
                    b.recycle();
                });
            }
        for(ReaderPack pack:lib.packs.values())flow.screen.onActivity(a->{
            ReaderCards cards=new ReaderCards(a,pack,"WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW",false,0,12345);
            cards.render(ReaderCards.Kind.THOUGHT,110,110).recycle();
            cards.render(ReaderCards.Kind.WRITE,110,40).recycle();
            cards.render(ReaderCards.Kind.DAYS,110,110).recycle();
            cards.render(ReaderCards.Kind.ALL,250,250).recycle();
        });
        JSONObject item=data.getJSONArray("packs").getJSONObject(0).getJSONArray("entries").getJSONObject(0);
        item.put("url","https://example.invalid/");
        assertThrows(Exception.class,()->ReaderCatalog.parse(flow.app,data.toString()));
    }
}
