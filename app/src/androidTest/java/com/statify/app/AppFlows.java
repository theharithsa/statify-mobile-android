package com.statify.app;

import android.view.*;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import android.content.Context;
import org.junit.*;
import static org.junit.Assert.*;

public class AppFlows {
    ActivityScenario<MainActivity> screen;
    @Before public void start(){
        Context c=ApplicationProvider.getApplicationContext();
        c.getSharedPreferences("local",0).edit().clear().commit();
        screen=ActivityScenario.launch(MainActivity.class);
    }
    @After public void close(){screen.close();}
    View find(View v,String part){
        if(part.equals(v.getContentDescription()))return v;
        if(v instanceof TextView && ((TextView)v).getText().toString().contains(part))return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int n=0;n<g.getChildCount();n++){
                View match=find(g.getChildAt(n),part);if(match!=null)return match;
            }
        }
        return null;
    }
    boolean click(View v){return v.isClickable()?v.performClick():((View)v.getParent()).performClick();}
    void tap(String name){screen.onActivity(a->assertTrue(click(find(a.body,name))));}
    void see(String name){screen.onActivity(a->assertNotNull(name,find(a.body,name)));}
    @Test public void themePersists(){tap("Settings");tap("Switch to");screen.onActivity(a->assertEquals(a.dark?0xff000000:0xffffffff,a.PAPER));tap("Done");see("Around you");}
    @Test public void launch(){see("Around you");see("Next edition");}
    @Test public void navigate(){tap("Settings");tap("Morning");see("Morning");tap("Profile");see("Interests");tap("Done");see("Morning");}
    @Test public void createEditSaveReopen(){
        tap("Profile");tap("Nature");tap("Done");tap("Helpful");screen.recreate();see("Feedback saved");see("Nature");
        tap("Profile");tap("Clear feedback");tap("Done");see("Helpful");
    }
    @Test public void rejectInvalidInput(){
        tap("Settings");tap("Preview a sensitive");see("Local update");
        screen.onActivity(a->assertNull(find(a.body,"Helpful")));
    }
    @Test public void recoverOffline(){
        tap("Profile");tap("Culture");tap("Done");screen.close();
        screen=ActivityScenario.launch(MainActivity.class);see("Culture");see("Next edition");
    }
}
