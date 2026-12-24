package com.statify.app;

import java.time.*;
import java.util.Arrays;
import java.util.HashSet;
import org.junit.Test;
import static org.junit.Assert.*;

public class EditionTest {
    @Test public void boundaries(){
        for (int hour = 0; hour < 24; hour++) {
            ZonedDateTime t = ZonedDateTime.of(2027,1,1,hour,59,59,0,ZoneId.of("Asia/Kathmandu"));
            int expected = hour >= 6 && hour < 18 ? 1 : 3;
            assertEquals(expected, Edition.slot(hour));
            LocalDate date = LocalDate.parse(hour < 6 ? "2026-12-31" : "2027-01-01");
            assertEquals(EditionBook.window(date, expected), Edition.windowAt(t));
            ZonedDateTime next = Edition.nextAt(t);
            assertEquals(expected == 1 ? 18 : 6, next.getHour());
            assertEquals(Edition.windowAt(t), Edition.windowAt(next.minusNanos(1)));
            assertEquals(Edition.windowAt(t) + 2, Edition.windowAt(next));
        }
    }

    @Test public void overnightWindowSpansBothDaylightSavingChanges() {
        ZoneId zone = ZoneId.of("America/New_York");
        for (int month : new int[]{3,11}) {
            ZonedDateTime start = ZonedDateTime.of(2026,month,month == 3 ? 7 : 1,18,0,0,0,zone);
            if (month == 11) start = start.minusDays(1);
            ZonedDateTime end = Edition.nextAt(start);
            assertEquals(month == 3 ? 11 : 13, Duration.between(start,end).toHours());
            assertEquals(6, end.getHour());
            assertEquals(Edition.windowAt(start), Edition.windowAt(end.minusMinutes(1)));
            assertEquals(Edition.windowAt(start) + 2, Edition.windowAt(end));
        }
    }
    @Test public void contiguousAcrossNewYear(){
        LocalDate day=LocalDate.of(2026,12,31);
        assertEquals(EditionBook.window(day,3)+1,EditionBook.window(day.plusDays(1),0));
    }
    @Test public void topicsAreUnique(){
        assertEquals(10,new HashSet<>(Arrays.asList(Edition.categories)).size());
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
