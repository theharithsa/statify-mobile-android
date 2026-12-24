package com.statify.app;
import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

public final class CityFixTest {
    @Test public void directoryUsesPublicCityCentres() throws Exception {
        Context app=ApplicationProvider.getApplicationContext();
        assertEquals("Bengaluru",NearbyCity.find(app,12.9716,77.5946)[0]);
        assertEquals("London",NearbyCity.find(app,51.5072,-0.1276)[0]);
        assertEquals("JP",NearbyCity.find(app,35.6762,139.6503)[1]);
        assertEquals("US",NearbyCity.find(app,40.7128,-74.006)[1]);
        assertEquals("",NearbyCity.find(app,0,0)[0]);
    }
    @Test public void optInDeviceLocation() throws Exception {
        String expected=InstrumentationRegistry.getArguments().getString("expectedCountry");
        org.junit.Assume.assumeNotNull(expected);
        CompletableFuture<String> result=new CompletableFuture<>();
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(a->CityLocator.start(a,(city,country)->result.complete(country)));
            assertEquals(expected,result.get(14,TimeUnit.SECONDS));
        }
    }
}
