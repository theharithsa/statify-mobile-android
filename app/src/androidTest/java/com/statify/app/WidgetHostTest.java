package com.statify.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.util.HashSet;

import static org.junit.Assert.*;

public class WidgetHostTest {
    private final Context app=ApplicationProvider.getApplicationContext();

    @Test public void launcherCanDiscoverFourDistinctPrivateHomeProviders() throws Exception {
        HashSet<Object> taps=new HashSet<>();
        for(StatifyWidgets.Kind kind:StatifyWidgets.Kind.values()){
            ActivityInfo receiver=app.getPackageManager().getReceiverInfo(kind.component(app),0);
            assertFalse(receiver.exported);
            assertTrue(taps.add(kind.open(app)));
            assertEquals(app.getPackageName(),kind.open(app).getCreatorPackage());
            if(android.os.Build.VERSION.SDK_INT>=31)assertTrue(kind.open(app).isImmutable());
            AppWidgetProviderInfo provider=AppWidgetManager.getInstance(app)
                    .getInstalledProvidersForPackage(app.getPackageName(),android.os.Process.myUserHandle())
                    .stream().filter(p->p.provider.equals(kind.component(app))).findFirst().get();
            assertEquals(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,provider.widgetCategory);
            assertEquals(AppWidgetProviderInfo.RESIZE_BOTH,provider.resizeMode);
            assertNotEquals(0,provider.initialLayout);
        }
    }

    @Test public void launcherReapplyRemovesTextAndDescriptionsAtEverySize(){
        String line=ThoughtLibrary.text(app,"life-004");
        assertNotNull(line);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            FrameLayout root=new FrameLayout(app);
            for(StatifyWidgets.Kind kind:StatifyWidgets.Kind.values()){
                for(int width:new int[]{110,180,285,416}){
                    int height=width<200?86:152;
                    RemoteViews view=WidgetViews.make(app,kind.action,width,height,line,14,true,true,false);
                    View card=view.apply(app,root);
                    if(kind==StatifyWidgets.Kind.THOUGHT)assertTrue(card.getContentDescription().toString().contains(line));
                    if(kind==StatifyWidgets.Kind.DAYS)assertEquals("14 days here",card.getContentDescription());
                    if(kind==StatifyWidgets.Kind.GOOD)assertEquals("One wise line",card.getContentDescription());
                    RemoteViews neutral=WidgetViews.make(app,kind.action,width,height,null,0,false,false,false);
                    neutral.reapply(app,card);
                    String label=card.getContentDescription().toString();
                    assertFalse(label.contains(line));
                    assertFalse(label.contains("14"));
                    if(kind==StatifyWidgets.Kind.THOUGHT)
                        assertEquals("Open today’s thought",((TextView)card.findViewById(R.id.widget_text)).getText());
                    if(kind==StatifyWidgets.Kind.DAYS)
                        assertEquals("",((TextView)card.findViewById(R.id.widget_days_count)).getText().toString());
                    Bundle options=new Bundle();
                    options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,340);
                    options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,width);
                    options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,56);
                    options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,height);
                    View rendered=StatifyWidgets.render(app,kind,options,WidgetState.neutral()).apply(app,root);
                    assertTrue(rendered.findViewById(R.id.widget_root).isClickable());
                }
            }
        });
    }
}
