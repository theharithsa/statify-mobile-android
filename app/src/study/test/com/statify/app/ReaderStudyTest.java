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
                tap(label);expect(label.equals("Widget")?spoken(i,1):field(i,1,"text"));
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
    @Test public void exportMatrix()throws Exception{
        boolean capture=InstrumentationRegistry.getArguments().getString("exportStudy","false").equals("true");
        android.content.Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        java.util.List<ReaderStudy.Pack> packs=ReaderStudy.load(ctx);
        for(int i=0;i<packs.size();i++)for(boolean dark:new boolean[]{false,true})for(int j=0;j<3;j++){
            int n=i,slot=j;
            for(ReaderCards.Kind kind:ReaderCards.Kind.values()){
                android.graphics.Bitmap[] result=new android.graphics.Bitmap[1];
                screen.onActivity(a->result[0]=new ReaderCards(a,packs.get(n),packs.get(n).items[slot].optString("text"),dark,0,12).render(kind));
                android.graphics.Bitmap bitmap=result[0];
                assertEquals(kind.w*(kind.widget()?((kind.w*kind.h*4>.55*ctx.getResources().getDisplayMetrics().widthPixels*ctx.getResources().getDisplayMetrics().heightPixels)?1:2):3),bitmap.getWidth());
                assertEquals(kind.h*(kind.widget()?((kind.w*kind.h*4>.55*ctx.getResources().getDisplayMetrics().widthPixels*ctx.getResources().getDisplayMetrics().heightPixels)?1:2):3),bitmap.getHeight());
                if(capture&&slot==0){
                    String name="card-"+i+"-"+(dark?"night":"day")+"-"+kind+".png";
                    try(OutputStream out=ctx.openFileOutput(name,0)){
                        assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out));
                    }
                }
                bitmap.recycle();
            }
            screen.onActivity(a->{
                ReaderCards renderer=new ReaderCards(a,packs.get(n),packs.get(n).items[slot].optString("text"),dark,0,12);
                for(ReaderCards.Kind kind:StudyWidget.TYPES){
                    int min=kind==ReaderCards.Kind.ALL?250:110;
                    renderer.render(kind,min,kind==ReaderCards.Kind.WRITE?40:min).recycle();
                }
            });
        }
    }
    private String spoken(int index,int slot)throws Exception{
        return field(index,slot,"text")+" "+rows.getJSONObject(index).getString("source")+". Open explanation";
    }
    @Test public void installedProvidersAndRemoteViews()throws Exception{
        android.content.Context ctx=InstrumentationRegistry.getInstrumentation().getTargetContext();
        java.util.List<ReaderStudy.Pack> all=ReaderStudy.load(ctx);
        android.appwidget.AppWidgetManager mgr=android.appwidget.AppWidgetManager.getInstance(ctx);
        for(Class<?> provider:StudyWidget.PROVIDERS){
            boolean found=false;
            for(android.appwidget.AppWidgetProviderInfo info:mgr.getInstalledProviders()){
                if(info.provider.equals(new android.content.ComponentName(ctx,provider)))found=true;
                if(ctx.getPackageName().equals(info.provider.getPackageName()))
                    assertFalse(info.provider.getClassName().contains("StatifyWidgets"));
            }
            assertTrue(provider.getSimpleName(),found);
        }
        for(ReaderCards.Kind kind:StudyWidget.TYPES){
            screen.onActivity(a->{
                ReaderStudy.Pack pack=all.get(3);
                RemoteViews v=StudyWidget.views(a,pack,1,true,0,kind,kind.w,kind.h);
                View view=v.apply(a,new FrameLayout(a));
                boolean combined=kind==ReaderCards.Kind.ALL;
                int[] targets=combined?new int[]{R.id.widget_thought,R.id.widget_days,R.id.widget_write}:new int[]{R.id.widget_root};
                for(int i=0;i<targets.length;i++){
                    View button=view.findViewById(targets[i]);
                    assertTrue(button.hasOnClickListeners());
                    assertEquals(StudyWidget.description(pack,1,combined?StudyWidget.TYPES[i]:kind),button.getContentDescription());
                }
            });
        }
    }
    @Test public void widgetIdentityAndTargets()throws Exception{
        android.app.Instrumentation runner=InstrumentationRegistry.getInstrumentation();
        android.content.Context ctx=runner.getTargetContext();
        android.app.PendingIntent previous=StudyWidget.link(ctx,ReaderCards.Kind.THOUGHT,field(0,0,"id"));
        assertFalse(previous.equals(StudyWidget.link(ctx,ReaderCards.Kind.THOUGHT,field(0,1,"id"))));
        tap("Evening");
        previous.send();
        await(field(0,0,"close"));
        tap("Back");expect(field(0,1,"text"));
        StudyWidget.link(ctx,ReaderCards.Kind.THOUGHT,"withdrawn").send();
        await(field(0,1,"close"));tap("Back");
        tap("Preferences");tap("How to use Statify");tap("Try a widget");
        tap(spoken(0,1));expect(field(0,1,"close"));tap("Back");
        tap("12 days, sample. View days");expect("Looking at a widget");tap("Back");
        tap("Write a private note");expect("Clear and go back");tap("Clear and go back");
        for(int id:new int[]{R.id.widget_thought,R.id.widget_days,R.id.widget_write}){
            screen.onActivity(a->assertTrue(a.findViewById(id).performClick()));
            expect(id==R.id.widget_thought?field(0,1,"close"):id==R.id.widget_days?"Looking at a widget":"Clear and go back");
            tap(id==R.id.widget_write?"Clear and go back":"Back");
        }
        tap("Back");tap("Back");tap("Reminders");expect(ReaderStudy.reminderText(false));expect(ReaderStudy.reminderText(true));
        for(int i=0;i<rows.length();i++)for(boolean evening:new boolean[]{true,false}){
            assertFalse(ReaderStudy.reminderText(evening).contains(rows.getJSONObject(i).getString("name")));
            assertFalse(ReaderStudy.reminderText(evening).contains(field(i,0,"text")));
        }
    }
    private void await(String title){
        for(int i=0;i<40;i++){
            boolean[] found={false};
            screen.onActivity(a->found[0]=find(a.getWindow().getDecorView(),title)!=null);
            if(found[0])return;
            android.os.SystemClock.sleep(100);
        }
        fail("Widget did not reach the expected reading");
    }
}
