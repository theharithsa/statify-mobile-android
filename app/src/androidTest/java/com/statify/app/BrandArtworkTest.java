package com.statify.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import static org.junit.Assert.*;

/** Read the installed resources, including the active launcher mask and its theme layer. */
public final class BrandArtworkTest {
    private final Context app=ApplicationProvider.getApplicationContext();

    private void sample(String file,Bitmap image)throws Exception{
        if(!"true".equals(InstrumentationRegistry.getArguments().getString("captureBrand16")))return;
        File dir=new File(app.getFilesDir(),"screens");
        assertTrue(dir.isDirectory()||dir.mkdirs());
        try(FileOutputStream out=new FileOutputStream(new File(dir,"brand16-"+file+".png"))){
            assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,out));
        }
    }
    private Bitmap render(Drawable drawable,int size){
        Bitmap image=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        drawable.setBounds(0,0,size,size);
        drawable.draw(new Canvas(image));
        return image;
    }
    private void silhouette(Drawable d){
        Bitmap image=render(d,216);
        int left=0,right=0;
        for(int y=0;y<216;y++)for(int x=0;x<216;x++){
            if(Color.alpha(image.getPixel(x,y))<100)continue;
            assertTrue("art touches edge",Math.min(Math.min(x,y),Math.min(215-x,215-y))>0);
            if(x<108)left++;else right++;
        }
        assertTrue(left>120&&right>120);
    }

    @Test public void installedIconKeepsInkAndGoldInTheLauncherMask()throws Exception{
        Drawable icon=app.getPackageManager().getApplicationIcon(app.getPackageName());
        assertTrue(icon instanceof AdaptiveIconDrawable);
        Bitmap image=render(icon,432);
        int gold=0,ivory=0;
        for(int y=0;y<432;y++)for(int x=0;x<432;x++){
            int c=image.getPixel(x,y);
            if(Color.red(c)>200&&Color.blue(c)>200)ivory++;
            if(Color.red(c)>200&&Color.green(c)>136&&Color.blue(c)<160)gold++;
        }
        assertTrue("paired gold contours",gold>300);
        assertTrue("ivory contours",ivory>1000);
        sample("launcher",image);
        silhouette(((AdaptiveIconDrawable)icon).getForeground());
        if(Build.VERSION.SDK_INT>=33){
            Drawable mono=((AdaptiveIconDrawable)icon).getMonochrome();
            assertNotNull(mono);
            silhouette(mono);
            sample("themed",render(mono,432));
        }
        silhouette(Mark.artwork(app,Color.WHITE));
        silhouette(Mark.artwork(app,Color.BLACK));
        silhouette(app.getDrawable(R.drawable.butterfly));
    }

    @Test public void splashRendersTheSameWingsWithoutMotion() throws Exception {
        AppFlows flow=new AppFlows();
        try{
            flow.start();
            flow.client.prefs.edit().putBoolean("motion",false).apply();
            final Bitmap[] result={null};
            flow.screen.onActivity(a->{
                Splash splash=new Splash(a);
                int w=a.dp(392),h=a.dp(812);
                splash.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                splash.layout(0,0,w,h);
                Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                splash.draw(new Canvas(bitmap));result[0]=bitmap;
                assertEquals(0xff070707,bitmap.getPixel(0,0));
                assertTrue(splash.isClickable());
            });
            sample("splash",result[0]);
        }finally{flow.close();}
    }
}
