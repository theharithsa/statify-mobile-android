package com.statify.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RemoteViews;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import com.statify.app.StatifyWidgets.Kind;
import org.junit.Test;
import static org.junit.Assert.*;

public class WidgetHostTest {
    private final Context app=ApplicationProvider.getApplicationContext();

    @Test public void launcherCanDiscoverFourDistinctPrivateHomeProviders() throws Exception {
        assertEquals(4,Kind.values().length);
        assertFalse(app.getPackageManager().getActivityInfo(WidgetTap.entry(app),0).exported);
        for(Kind kind:Kind.values()){
            assertFalse(app.getPackageManager().getReceiverInfo(kind.component(app),0).exported);
            AppWidgetProviderInfo provider=AppWidgetManager.getInstance(app)
                    .getInstalledProvidersForPackage(app.getPackageName(),android.os.Process.myUserHandle())
                    .stream().filter(p->p.provider.equals(kind.component(app))).findFirst().get();
            assertEquals(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,provider.widgetCategory);
            int resize=kind==Kind.DAYS?AppWidgetProviderInfo.RESIZE_HORIZONTAL:AppWidgetProviderInfo.RESIZE_BOTH;
            assertEquals(resize,provider.resizeMode);
            assertEquals(R.layout.widget_initial,provider.initialLayout);
            if(android.os.Build.VERSION.SDK_INT>=31){
                assertEquals(kind==Kind.THOUGHT||kind==Kind.ALL?4:2,provider.targetCellWidth);
                assertEquals(kind==Kind.ALL?4:kind==Kind.THOUGHT?3:2,provider.targetCellHeight);
                assertNotEquals(0,provider.previewLayout);
            }
        }
        PendingIntent tap=WidgetTap.open(app,1,Kind.THOUGHT,WidgetState.neutral());
        assertEquals(app.getPackageName(),tap.getCreatorPackage());
        if(android.os.Build.VERSION.SDK_INT>=31)assertTrue(tap.isImmutable());
        assertNotEquals(tap,WidgetTap.open(app,2,Kind.THOUGHT,WidgetState.neutral()));
    }

    @Test public void oldDailyTileKeepsOneNeutralTargetUntilThereIsRoom(){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Bundle tiny=new Bundle();
            tiny.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,148);
            tiny.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,58);
            View card=StatifyWidgets.render(app,Kind.ALL,3,tiny,WidgetState.neutral())
                    .apply(app,new FrameLayout(app));
            assertEquals("Open Statify",card.getContentDescription());
            assertTrue(card.isClickable());
            assertNull(card.findViewById(R.id.widget_write));
        });
    }

    @Test public void hourlyGoldSkipsShortWordsAndReachesBothEnds(){
        String[] words="A thought can visit tonight without moving in.".split(" ");
        assertEquals(1,WidgetArt.goldWord(words,0));
        assertEquals(6,WidgetArt.goldWord(words,11));
        for(int i=0;i<12;i++)assertTrue(WidgetArt.goldWord(words,i)>=1 && WidgetArt.goldWord(words,i)<=6);
        assertEquals(-1,WidgetArt.goldWord(new String[]{"I","am","in."},6));
    }

    @Test public void launcherReapplyRemovesImagesAndDescriptionsAtEverySize(){
        String line=ThoughtLibrary.text(app,"life-004");
        assertNotNull(line);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            FrameLayout root=new FrameLayout(app);
            for(Kind kind:Kind.values()){
                boolean all=kind==Kind.ALL;
                int[] ids=all?new int[]{R.id.widget_thought,R.id.widget_days,R.id.widget_write}:new int[]{R.id.widget_root};
                for(int[] box:new int[][]{{118,118},{300,56},{320,160},{350,215},{320,320}}){
                    int width=box[0],height=box[1];
                    RemoteViews view=WidgetViews.make(app,kind.action,width,height,line,14,true,true,true,11);
                    View card=view.apply(app,root);
                    if(kind==Kind.THOUGHT||all)
                        assertEquals(line+" Open its explanation",card.findViewById(ids[0]).getContentDescription());
                    if(kind==Kind.DAYS||all)
                        assertEquals("14 days here. Open Statify",card.findViewById(all?R.id.widget_days:ids[0]).getContentDescription());
                    if(kind==Kind.WRITE||all)
                        assertEquals("Write about today’s thought",card.findViewById(all?R.id.widget_write:ids[0]).getContentDescription());
                    ImageView image=card.findViewById(all?R.id.widget_art:R.id.widget_root);
                    android.graphics.drawable.Drawable old=image.getDrawable();
                    assertNotNull(old);
                    WidgetViews.make(app,kind.action,width,height,null,0,false,false,false,0).reapply(app,card);
                    assertNotSame(old,image.getDrawable());
                    for(int id:ids)assertEquals("Open Statify",card.findViewById(id).getContentDescription());
                }
                Bundle options=new Bundle();
                options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,340);
                options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,all?280:180);
                options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,all?250:56);
                options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,all?320:180);
                View rendered=StatifyWidgets.render(app,kind,76,options,WidgetState.neutral()).apply(app,root);
                for(int id:ids)assertTrue(rendered.findViewById(id).isClickable());
            }
        });
    }
}
