package com.statify.app;

import java.io.FileInputStream;
import org.junit.Test;
import static org.junit.Assert.*;

public final class CityNetworkTest {
    @Test public void currentCallbacksCanStillBeStale() {
        long second=1_000_000_000L;
        long started=200*second, now=201*second;
        assertTrue(CityLocator.fresh(false,started,started,now));
        assertFalse(CityLocator.fresh(false,started-1,started,now));
        assertFalse(CityLocator.fresh(true,now,started,now));
        assertFalse(CityLocator.fresh(false,now+1,started,now));
        assertFalse(CityLocator.fresh(false,started,started,started+31*second));
    }

    @Test public void divergentPositionsCannotMoveTheClock() throws Exception {
        assertFalse(CityLocator.disagree(3,1500,2100));
        assertTrue(CityLocator.disagree(80,1500,2100));
        NearbyCity.Match fix=lookup(12.9716,77.5946,2000);
        assertTrue(fix.clear);
        assertFalse(fix.requireReview().clear);
        assertEquals(fix.city.id,fix.requireReview().city.id);
    }

    @Test public void settingsOnlyForActionableProviderFailures() {
        assertTrue(CityLocator.Issue.DISABLED.openLocationSettings());
        assertTrue(CityLocator.Issue.ACCURACY.openLocationSettings());
        assertTrue(CityLocator.Issue.NO_FIX.openLocationSettings());
        assertFalse(CityLocator.Issue.PERMISSION.openLocationSettings());
        assertFalse(CityLocator.Issue.OUTSIDE.openLocationSettings());
        assertFalse(CityLocator.Issue.OLDER.openLocationSettings());
    }

    private NearbyCity.Match lookup(double lat,double lon,float metres) throws Exception {
        return NearbyCity.read(new FileInputStream("src/main/res/raw/city_centres.gz"),lat,lon,metres);
    }

    @Test public void largeDistrictStillOffersMetroInSameArea() throws Exception {
        NearbyCity.Match district=lookup(19.04,72.854,2000);
        assertEquals("Dhārāvi",district.city.city);
        assertNotNull(district.nearbyHub);
        assertEquals("Mumbai",district.nearbyHub.city);
        assertEquals(district.city.region,district.nearbyHub.region);
        assertEquals(district.city.zone,district.nearbyHub.zone);
        assertEquals(district.city.country,district.nearbyHub.country);
    }

    @Test public void doNotAutomaticallyMoveOnCoarseOrOverlappingCentres() throws Exception {
        assertFalse(lookup(12.9716,77.5946,8000).clear);
        assertTrue(lookup(12.9716,77.5946,2000).clear);
        NearbyCity.Match london=lookup(51.5072,-.1276,2000);
        assertFalse(london.clear);
        assertNotNull(london.alternative);
        assertEquals("London",london.city.city);
        assertNull(london.nearbyHub);
    }
}
