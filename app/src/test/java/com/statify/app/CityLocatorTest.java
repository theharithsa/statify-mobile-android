package com.statify.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class CityLocatorTest {
    @Test public void rejectOldUnknownAndImpreciseFixes() {
        assertTrue(CityLocator.usable(3_000_000_000L, 1200));
        assertFalse(CityLocator.usable(-1, 1));
        assertFalse(CityLocator.usable(121_000_000_000L, 100));
        assertFalse(CityLocator.usable(0, Float.NaN));
        assertFalse(CityLocator.usable(0, 21000));
    }
    @Test public void currentProviderBeatsStaleCacheAndBroadRacingNetworkFix() {
        long second=1_000_000_000L;
        assertTrue(CityLocator.better(2*second,2000,90*second,50));
        assertFalse(CityLocator.better(90*second,50,2*second,2000));
        assertTrue(CityLocator.better(4*second,1200,second,19000));
        assertFalse(CityLocator.better(second,19000,4*second,1200));
        assertTrue(CityLocator.better(second,1200,4*second,1200));
        assertFalse(CityLocator.better(-1,1000,second,1200));
        assertFalse(CityLocator.better(second,Float.NaN,second,1200));
        assertTrue(CityLocator.better(second,1000,-1,0));
    }
    @Test public void isoCountryCodesOnly() {
        assertEquals("JP", CityLocator.country("jp"));
        assertEquals("", CityLocator.country("India"));
        assertEquals("", CityLocator.country(null));
    }
}
