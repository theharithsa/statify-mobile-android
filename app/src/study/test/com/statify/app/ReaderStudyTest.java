package com.statify.app;

import android.view.*;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import org.json.*;
import java.io.*;
import static org.junit.Assert.*;

public class ReaderStudyTest {
    private ActivityScenario<ReaderStudy> screen;
    private JSONArray rows;

    @Before public void start()throws Exception{
        StringBuilder s=new StringBuilder();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(
                InstrumentationRegistry.getInstrumentation().getTargetContext().getAssets().open("study.json")))){
            for(String line;(line=in.readLine())!=null;)s.append(line);
        }
        rows=new JSONObject(s.toString()).getJSONArray("packs");
        screen=ActivityScenario.launch(ReaderStudy.class);
    }
    @After public void close(){if(screen!=null)screen.close();}
    private View find(View v,String title){
        if(title.contentEquals(String.valueOf(v.getContentDescription()))||
           v instanceof TextView && ((TextView)v).getText().toString().contains(title))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View child=find(g.getChildAt(i),title);
                if(child!=null)return child;
            }
        }
        return null;
    }
    private void tap(String label){
        screen.onActivity(a->{
            View v=find(a.getWindow().getDecorView(),label);
            assertNotNull(label,v);assertTrue(label,v.performClick());
        });
    }
    private void expect(String label){
        screen.onActivity(a->assertNotNull(label,find(a.getWindow().getDecorView(),label)));
    }
    private String field(int n,int slot,String key)throws Exception{
        return rows.getJSONObject(n).getJSONArray("items").getJSONObject(slot).getString(key);
    }
    @Test public void allEntriesAndBack()throws Exception{
        for(int i=0;i<rows.length();i++){
            tap("Choose subject");tap(rows.getJSONObject(i).getString("name"));
            for(int slot=0;slot<3;slot++){
                if(slot==1)tap("Evening");
                tap(slot==2?"One more thing":field(i,slot,"text"));
                expect(field(i,slot,"close"));expect(rows.getJSONObject(i).getString("source"));
                tap("Back");expect(field(i,Math.min(slot,1),"text"));
            }
            tap("Preview share and widgets");
            for(String label:new String[]{"Story","Portrait","Square","Widget"}){
                tap(label);expect(field(i,1,"text"));
            }
            tap("Back");
        }
    }
    @Test public void savedIdentityAndWritingIsolation()throws Exception{
        tap("Evening");tap("Save");tap("Choose subject");tap(rows.getJSONObject(1).getString("name"));
        tap("Saved");tap(field(0,1,"text"));expect(field(0,1,"close"));
        screen.recreate();tap("Back");tap("Back");expect(field(1,0,"text"));
        tap("Write");
        screen.onActivity(a->assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0));
        tap("Clear and go back");expect(field(1,0,"text"));
        tap("Saved");tap(field(0,1,"text"));tap("Remove from Saved");tap("Back");expect("Your saved readings");
    }
    private void capture(String name)throws Exception{
        if(!InstrumentationRegistry.getArguments().getString("captureStudy","false").equals("true"))return;
        android.os.SystemClock.sleep(990);
        android.app.Instrumentation runner=InstrumentationRegistry.getInstrumentation();
        android.graphics.Bitmap bitmap=runner.getUiAutomation().takeScreenshot();
        assertNotNull(bitmap);
        try(OutputStream stream=runner.getTargetContext().openFileOutput(name+".jpg",0)){
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,93,stream);
        }finally{bitmap.recycle();}
    }
    @Test public void surfaces()throws Exception{
        String[] controls={"Shift source","Rotate","Trace the veins","Inspect photograph","Reply","View brushwork"};
        assertEquals(controls.length,rows.length());
        for(int i=0;i<controls.length;i++){
            int no=i+1;
            tap("Choose subject");tap(rows.getJSONObject(i).getString("name"));
            capture("d"+no);
            tap("Dark appearance");capture("n"+no);
            tap(controls[i]);
            if(i==4){expect("Clear and go back");tap("Clear and go back");}
            if(i==1){
                tap("Highlight Sodium ions");tap("Highlight Chlorine ions");
            }
            capture("x"+no);
            tap("Evening");capture("v"+no);
            tap("Light appearance");capture("e"+no);
            tap("One more thing");expect(field(i,2,"close"));capture("s"+no);
            tap("Dark appearance");capture("r"+no);
            tap("Back");tap("Light appearance");
            tap("Save");tap("Saved");expect(field(i,1,"text"));tap("Back");
            tap("Preview share and widgets");tap("Portrait");capture("p"+no);tap("Back");
        }
    }
}
