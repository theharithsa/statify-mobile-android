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
    @Test public void isoCountryCodesOnly() {
        assertEquals("JP", CityLocator.country("jp"));
        assertEquals("", CityLocator.country("India"));
        assertEquals("", CityLocator.country(null));
    }
}
