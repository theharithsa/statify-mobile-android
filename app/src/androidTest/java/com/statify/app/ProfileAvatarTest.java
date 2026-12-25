package com.statify.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.Tasks;
import java.io.ByteArrayOutputStream;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Offline fixtures only. No Google photo or real account is used. */
public final class ProfileAvatarTest {
    private final AppFlows flow=new AppFlows();

    @Before public void start(){
        flow.start();
        flow.client.prefs.edit().putBoolean("motion",false).commit();
    }
    @After public void close(){
        flow.client.simulatedCredential=null;
        flow.client.syntheticPhoto=null;
        flow.close();
    }

    private static Bitmap stripes(){
        Bitmap image=Bitmap.createBitmap(120,40,Bitmap.Config.ARGB_8888);
        image.eraseColor(Color.MAGENTA);
        Paint green=new Paint();
        green.setColor(Color.GREEN);
        new Canvas(image).drawRect(40,0,80,40,green);
        return image;
    }
    private Bitmap render(View avatar){
        assertTrue(avatar instanceof ProfileAvatar);
        assertTrue(avatar.getWidth()>0 && avatar.getHeight()>0);
        Bitmap image=Bitmap.createBitmap(avatar.getWidth(),avatar.getHeight(),Bitmap.Config.ARGB_8888);
        avatar.draw(new Canvas(image));
        return image;
    }
    private void verifyCrop(View view){
        Bitmap image=render(view);
        int cx=image.getWidth()/2,cy=image.getHeight()/2;
        assertEquals(Color.TRANSPARENT,image.getPixel(0,0));
        assertEquals(Color.GREEN,image.getPixel(cx,cy));
        // A stretched thumbnail would show the magenta side bands here.
        assertEquals(Color.GREEN,image.getPixel(cx+Math.round(.4f*cx),cy));
    }
    private void settle(){
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }

    @Test public void trustedPhotoHasNoQueryAndCannotTargetAnotherOrigin(){
        String path="https://lh3.googleusercontent.com/a/fixture=s96-c";
        assertEquals(path,ProfilePhoto.trusted(path+"?example=discard").toString());
        assertNotNull(ProfilePhoto.trusted("https://lh4.ggpht.com/photo.jpg"));
        for(String rejected:new String[]{null,"","file:///photo.png","https://example.com/photo",
                "https://lh3.googleusercontent.com.evil.example/fixture","https://lh3.googleusercontent.com/",
                "https://name@lh3.googleusercontent.com/a/fixture","https://lh3.googleusercontent.com:444/a/fixture",
                "http://lh3.googleusercontent.com/a/fixture"})assertNull(ProfilePhoto.trusted(rejected));
    }

    @Test public void brokenAndOversizeImagesFallBackWithoutNetwork(){
        assertNull(ProfilePhoto.decode(new byte[512*1024+1]));
        assertNull(ProfilePhoto.decode(new byte[]{1,2,3,4}));
        Bitmap wide=Bitmap.createBitmap(2049,2,Bitmap.Config.ARGB_8888);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        assertTrue(wide.compress(Bitmap.CompressFormat.PNG,100,bytes));
        assertNull(ProfilePhoto.decode(bytes.toByteArray()));
        bytes.reset();
        assertTrue(stripes().compress(Bitmap.CompressFormat.PNG,100,bytes));
        assertNotNull(ProfilePhoto.decode(bytes.toByteArray()));
    }

    @Test public void homeAndProfileUseACircularPhotoAndLeaveFeedbackInTheReader() throws Exception {
        flow.client.syntheticPhoto=Tasks.forResult(stripes());
        flow.begin();flow.see("Write");settle();
        flow.screen.onActivity(a->{
            View avatar=flow.find(a.navigation,"Profile");
            assertTrue(avatar.isClickable() && avatar.isFocusable());
            assertTrue(avatar.getWidth()>=a.dp(48) && avatar.getHeight()>=a.dp(48));
            verifyCrop(avatar);
        });
        flow.tap("Profile");flow.see("Saved");flow.see("Includes writing");flow.see("Alex");settle();
        flow.screen.onActivity(a->{
            verifyCrop(a.body.getChildAt(0));
            for(String title:new String[]{"Today’s thought",OfflineClient.REFLECTION,"Helpful",
                    "Less like this","Share thought","Save thought","Report this thought"})
                assertNull(title,flow.find(a.content,title));
        });
        flow.tap("Saved");flow.see("Calendar");flow.tap("Back");flow.see("Alex");
        flow.tap("Back");flow.see("Share thought");
        flow.tap(OfflineClient.REFLECTION);flow.tap("Save thought");flow.see("Remove saved thought");
        flow.tap("Remove saved thought");flow.see("Save thought");
        assertTrue(flow.client.historyActions.isEmpty());
    }

    @Test public void latePhotoCannotCrossAccountsAndFallbackIsTappable(){
        TaskCompletionSource<Bitmap> pending=new TaskCompletionSource<>();
        flow.client.syntheticPhoto=pending.getTask();
        flow.begin();flow.see("Write");settle();
        flow.screen.onActivity(a->{
            Bitmap image=render(flow.find(a.navigation,"Profile"));
            assertTrue(Color.alpha(image.getPixel(image.getWidth()/2,image.getHeight()/2))>0);
            flow.client.simulatedCredential="different-test-account";
            pending.setResult(stripes());
        });
        settle();
        flow.screen.onActivity(a->{
            flow.client.simulatedCredential=null;
            Bitmap image=render(flow.find(a.navigation,"Profile"));
            assertNotEquals(Color.GREEN,image.getPixel(image.getWidth()/2,image.getHeight()/2));
            flow.client.syntheticPhoto=null;
        });
        flow.tap("Profile");flow.see("Alex");flow.see("Saved");
        assertTrue(flow.client.historyActions.isEmpty());
    }
}
