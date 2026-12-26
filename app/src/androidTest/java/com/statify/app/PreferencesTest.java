package com.statify.app;

import android.view.View;
import android.widget.Switch;
import android.widget.TextView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public final class PreferencesTest {
    private final AppFlows flow=new AppFlows();

    @Before public void open(){
        flow.start();
        flow.begin();
        flow.see("Write");
        flow.tap("Settings");
        flow.see("Daily card");
    }

    @After public void close(){flow.close();}

    private Switch control(MainActivity screen,String label){
        View view=flow.find(screen.body,label);
        assertTrue(label,view instanceof Switch);
        Switch toggle=(Switch)view;
        assertTrue(toggle.isEnabled() && toggle.isClickable() && toggle.isFocusable());
        assertTrue(toggle.getMinHeight()>=screen.dp(48));
        assertFalse(toggle.getShowText());
        return toggle;
    }

    @Test public void deviceListOffersScanAndProtectsCurrentPhone(){
        flow.tap("Saved & sync");flow.tap("Manage devices");
        flow.see("Link device");flow.see("1 of 4 devices linked");flow.see("This phone · Primary");
        flow.screen.onActivity(a->{
            assertNull(flow.find(a.body,"Link this phone"));
            assertTrue((a.getWindow().getAttributes().flags & android.view.WindowManager.LayoutParams.FLAG_SECURE)!=0);
        });
    }

    @Test public void dailyCardIsOneAlignedSwitchAndPersists(){
        flow.screen.onActivity(a->{
            Switch daily=control(a,"Daily card");
            TextView adjacent=(TextView)flow.find(a.body,"Notifications");
            assertEquals(a.dp(24),daily.getPaddingStart());
            assertEquals(adjacent.getTextSize(),daily.getTextSize(),.1f);
            assertNull(flow.find(a.body,"One good thing each morning and wisdom each evening."));
            assertTrue(daily.isChecked());
            assertTrue(daily.performClick());
            assertFalse(daily.isChecked());
            assertFalse(a.live.goods.enabled());
        });
        flow.tap("Back");
        flow.tap("Settings");
        flow.screen.onActivity(a->assertFalse(control(a,"Daily card").isChecked()));
        flow.tap("Daily card");
        flow.screen.onActivity(a->assertTrue(control(a,"Daily card").isChecked()));
    }

    @Test public void switchesReflectTheSavedSettingWhileConfirmationIsPending(){
        flow.tap("Saved & sync");
        flow.see("Sync saved readings");
        flow.screen.onActivity(a->{
            Switch saved=control(a,"Sync saved readings");
            boolean before=a.live.client.saved.enabled();
            assertEquals(before,saved.isChecked());
            assertTrue(saved.performClick());
            assertEquals(before,saved.isChecked());
            assertEquals(before,a.live.client.saved.enabled());
        });
    }

    @Test public void navigationOpensRealControlsOnTheirOwnPages(){
        flow.tap("Appearance");
        flow.screen.onActivity(a->control(a,"Animate artwork"));
        flow.tap("Back");
        flow.tap("Notifications");
        flow.screen.onActivity(a->control(a,"Edition reminders"));
        flow.tap("Back");
        flow.tap("Privacy & history");
        flow.screen.onActivity(a->{
            control(a,"Cloud history");
            control(a,"Remember editions");
        });
        flow.tap("Back");
        flow.tap("Personalisation");
        flow.screen.onActivity(a->control(a,"Sync categories"));
    }
}
