package com.statify.app;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import org.junit.Test;
import static org.junit.Assert.*;

public class EditionTest {
    @Test public void boundaries(){
        for(int s=0;s<4;s++){
            assertEquals(s,Edition.slot(6*s));assertEquals(s,Edition.slot(6*s+5));
        }
    }
    @Test public void contiguousAcrossNewYear(){
        LocalDate day=LocalDate.of(2026,12,31);
        assertEquals(EditionBook.window(day,3)+1,EditionBook.window(day.plusDays(1),0));
    }
    @Test public void topicsAreUnique(){
        assertEquals(14,new HashSet<>(Arrays.asList(Edition.topics)).size());
    }
    @Test public void automaticCityRequiresOneExactMatchWithinTheCountry(){
        City gb = new City("1","London","GB","Europe/London","England");
        City ohio = new City("2","London","US","America/New_York","Ohio");
        City kentucky = new City("3","London","US","America/New_York","Kentucky");
        assertEquals("London, Ohio, US",ohio.display());
        assertSame(gb,City.exact(Arrays.asList(gb,ohio),"LONDON","GB"));
        assertNull(City.exact(Arrays.asList(gb,ohio),"London","CA"));
        assertNull(City.exact(Arrays.asList(gb,ohio),"Londo","GB"));
        assertNull(City.exact(Arrays.asList(gb,ohio,kentucky),"London","US"));
        assertFalse(gb.matches("London","US"));
    }
    @Test public void requiresCountryAndRealTimeZone(){
        assertThrows(IllegalArgumentException.class,()->new City("12","Lisbon","", "Europe/Lisbon"));
        assertThrows(java.time.DateTimeException.class,()->new City("12","Lisbon","PT","Unknown/City"));
    }
}
