package com.statify.app;
import android.content.Context;
import android.view.View;
import android.widget.EditText;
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
        NearbyCity.Match bengaluru=NearbyCity.find(app,12.9716,77.5946,2000);
        assertEquals("Bengaluru",bengaluru.city.city);
        assertEquals("geo-1277333",bengaluru.city.id);
        assertEquals("Karnataka",bengaluru.city.region);
        assertEquals("Asia/Kolkata",bengaluru.city.zone);
        assertTrue(bengaluru.clear);
        assertEquals("London",NearbyCity.find(app,51.5072,-0.1276,2000).city.city);
        assertEquals("JP",NearbyCity.find(app,35.6762,139.6503,2000).city.country);
        assertEquals("US",NearbyCity.find(app,40.7128,-74.006,2000).city.country);
        assertNull(NearbyCity.find(app,0,0,2000));
        assertNull(NearbyCity.find(app,Double.NaN,77.5946,2000));
        assertNull(NearbyCity.find(app,12.9716,77.5946,Float.NaN));
        assertNull(NearbyCity.find(app,12.9716,77.5946,0));
    }

    @Test public void distantAndBorderMatchesRequireReview() throws Exception {
        Context app=ApplicationProvider.getApplicationContext();
        NearbyCity.Match remote=NearbyCity.find(app,68,17.55,2000);
        assertEquals("Beisfjord",remote.city.city);
        assertFalse(remote.clear);
        NearbyCity.Match border=NearbyCity.find(app,49.001,-122.75,2000);
        assertFalse(border.clear);
        assertEquals("US",border.city.country);
        assertEquals("CA",border.alternative.country);
        assertEquals(22.24,NearbyCity.km(0,179.9,0,-179.9),.01);
    }

    @Test public void localMatchConfirmsTheDirectoryIdAndOnlyFollowsClearMoves() throws Exception {
        AppFlows flow=new AppFlows();
        try {
            flow.start();flow.signIn();flow.see("City name");
            NearbyCity.Match here=NearbyCity.find(flow.app,12.9716,77.5946,2000);
            NearbyCity.Match there=NearbyCity.find(flow.app,51.5072,-0.1276,100);
            assertTrue(there.clear);
            flow.screen.onActivity(a->a.live.nearby(here,false));
            flow.see("Nearest city");assertNull(flow.client.registration);
            flow.tap(here.city.display());flow.tap("Skip for now");flow.tap("See my edition");flow.tap("Skip");flow.see("Write");
            assertEquals(here.city.id,flow.client.registration.get("city"));
            assertTrue(flow.client.prefs.getBoolean("automatic",false));
            assertFalse(flow.client.registration.containsKey("latitude"));
            assertFalse(flow.client.registration.containsKey("longitude"));
            flow.screen.onActivity(a->a.live.nearby(there,true));
            flow.see("Your editions now follow "+there.city.display()+". To change it, open Your city in Settings.");
            assertEquals(there.city.id,flow.client.registration.get("city"));
            NearbyCity.Match ambiguous=NearbyCity.find(flow.app,49.001,-122.75,2000);
            flow.screen.onActivity(a->a.live.nearby(ambiguous,true));
            flow.see(ambiguous.city.display()); flow.see(ambiguous.alternative.display());
            assertEquals(there.city.id,flow.client.registration.get("city"));
            flow.tap("Keep this city manually");
            flow.screen.onActivity(a->a.live.nearby(here,true));
            assertEquals(there.city.id,flow.client.registration.get("city"));
            assertFalse(flow.client.prefs.getBoolean("automatic",true));
        } finally { flow.close(); }
    }

    @Test public void suburbAlsoOffersNearbyCityAndKeepsConfirmedClock() throws Exception {
        AppFlows flow=new AppFlows();
        try {
            flow.start();flow.signIn();flow.see("City name");
            NearbyCity.Match suburb=NearbyCity.find(flow.app,12.9705,77.74994,2000);
            assertEquals("Dommasandra",suburb.city.city);
            assertEquals("Bengaluru",suburb.nearbyHub.city);
            flow.screen.onActivity(a->{
                a.live.nearby(suburb,false);
                assertEquals(suburb.city.id,a.live.results.get(0).id);
            });
            flow.see(suburb.nearbyHub.display());
            assertNull(flow.client.registration);
            flow.tap(suburb.nearbyHub.display());flow.tap("Skip for now");flow.tap("See my edition");flow.tap("Skip");flow.see("Write");
            assertEquals(suburb.nearbyHub.id,flow.client.registration.get("city"));
            flow.screen.onActivity(a->{
                flow.client.registration=null;
                a.live.nearby(suburb,true);
                assertEquals(MainActivity.HOME,a.page);
                assertFalse(a.live.busy);
                assertEquals(suburb.nearbyHub.id,City.restore(a.prefs).id);
                assertNull(flow.client.registration);
            });
        } finally { flow.close(); }
    }

    @Test public void locationRecoveryExplainsSettingsAndManualSearchStillWorks() {
        AppFlows flow=new AppFlows();
        try {
            flow.start();flow.signIn();flow.see("City name");
            flow.screen.onActivity(a->a.resumeLocation(false));
            flow.see("Open app permissions");
            flow.screen.onActivity(a->{
                a.live.cityIssue=CityLocator.Issue.DISABLED;
                a.draw(0);
            });
            flow.see("Open location settings");
            flow.screen.onActivity(a->((EditText)flow.find(a.body,"City name")).setText("Bengaluru"));
            flow.tap("Search");flow.see("Bengaluru, IN");
            flow.screen.onActivity(a->{
                assertNull(a.live.cityIssue);
                assertFalse(a.live.automatic);
                assertNull(flow.find(a.body,"Open location settings"));
            });
        } finally { flow.close(); }
    }

    @Test public void manualTypingCancelsLookupAndSurvivesRedraw(){
        AppFlows flow=new AppFlows();
        try {
            flow.start();flow.signIn();flow.see("City name");
            flow.screen.onActivity(a->{
                // Simulate an in-flight lookup without requesting a device fix.
                a.live.locating=true;
                a.draw(0);
                assertFalse(flow.find(a.body,"Finding your city…").isEnabled());
                EditText city=(EditText)flow.find(a.body,"City name");
                city.setText("Bengaluru");
                assertFalse(a.live.locating);
                assertTrue(flow.find(a.body,"Use approximate location").isEnabled());
                a.draw(0);
                assertEquals("Bengaluru",((EditText)flow.find(a.body,"City name")).getText().toString());
            });
            flow.tap("Search");flow.see("Bengaluru, IN");
        } finally { flow.close(); }
    }

    @Test public void lateTravelResultWaitsForTodayAndRespectsOptOut() throws Exception {
        AppFlows flow=new AppFlows();
        try {
            flow.start();flow.begin();flow.see("Write");
            NearbyCity.Match there=NearbyCity.find(flow.app,51.5072,-0.1276,100);
            flow.screen.onActivity(a->{
                a.prefs.edit().putBoolean("automatic",true).putBoolean("motion",false).apply();
                String reader=a.live.client.uid();
                View link=flow.find(a.body,"Stay with this thought");
                if(link==null)link=flow.find(a.body,"Open thought");
                assertTrue(((View)link.getParent()).performClick());
                assertNotNull(a.reading);
                a.automaticCity("another-reader",there);
                assertNull(a.cityCheckFor);
                a.automaticCity(reader,there);
                assertEquals(reader,a.cityCheckFor);
                assertNotNull(a.reading);
                // A queued retry must recheck consent before any device lookup.
                a.prefs.edit().putBoolean("automatic",false).apply();
                a.reading.close();
                assertNull(a.cityCheckFor);
                assertNull(a.locator);
                assertEquals("Bengaluru",City.restore(a.prefs).city);
            });
        } finally { flow.close(); }
    }

    @Test public void playRequestIsBoundedFreshAndCoarse() {
        com.google.android.gms.location.CurrentLocationRequest request=CityLocator.currentRequest();
        assertEquals(com.google.android.gms.location.Granularity.GRANULARITY_COARSE,request.getGranularity());
        assertEquals(com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,request.getPriority());
        assertEquals(0,request.getMaxUpdateAgeMillis());
        assertTrue(request.getDurationMillis()>0 && request.getDurationMillis()<=11000);
    }

    @Test public void optInDeviceLocation() throws Exception {
        String expected=InstrumentationRegistry.getArguments().getString("expectedCountry");
        OfflineRunner.TestApp app=ApplicationProvider.getApplicationContext();
        // CI exercises a denied permission. Only an explicit expectedCountry permits a device fix.
        CompletableFuture<NearbyCity.Match> result=new CompletableFuture<>();
        CompletableFuture<CityLocator.Issue> status=new CompletableFuture<>();
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            scenario.onActivity(a->{
                app.checkedLocation=false;
                app.denyLocation=expected==null;
                CityLocator.start(a,(match,issue)->{status.complete(issue);result.complete(match);});
            });
            NearbyCity.Match fix=result.get(14,TimeUnit.SECONDS);
            if(expected==null){
                assertTrue(app.checkedLocation);
                assertEquals(CityLocator.Issue.PERMISSION,status.get());
                assertNull(fix);
            }else{
                if ("true".equals(InstrumentationRegistry.getArguments().getString("expectedFresh")))
                    assertNull("A cached position must not pass the live-fix test",status.get());
                assertNotNull(fix);
                assertFalse(fix.city.city.isEmpty());
                assertEquals(expected,fix.city.country);
            }
        }finally{app.denyLocation=false;}
    }
}
