package com.statify.app;

import java.time.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class LocalThoughtTest {
    @Test public void everySlotHasAStableDistinctThoughtInEachStyle() {
        LocalDate start = LocalDate.of(2026, 12, 29);
        Set<String> all = new HashSet<>();
        for (String style : new String[]{"reflective", "practical", "motivational"}) {
            for (int day = 0; day < 6; day++) {
                for (int slot = 0; slot < 4; slot++) {
                    long window = EditionBook.window(start.plusDays(day), slot);
                    String line = LocalThought.forWindow(window, style);
                    assertEquals(line, LocalThought.forWindow(window, style));
                    assertTrue(all.add(line));
                    assertTrue(line.length() >= 20 && line.length() <= 120);
                    assertFalse(line.contains("http"));
                }
            }
        }
        Set<String> auto = new HashSet<>();
        for (int i = 0; i < all.size(); i++) {
            long window = EditionBook.window(start, 0) + i;
            String line = LocalThought.forWindow(window, "");
            assertEquals(line, LocalThought.forWindow(window, "unknown"));
            assertTrue(all.contains(line));
            assertTrue(auto.add(line));
        }
    }

    @Test public void theSameInstantCanHaveDifferentLocalEditions() {
        Instant instant = Instant.parse("2026-12-24T01:00:00Z");
        ZonedDateTime tokyo = instant.atZone(ZoneId.of("Asia/Tokyo"));
        ZonedDateTime toronto = instant.atZone(ZoneId.of("America/Toronto"));
        long morning = EditionBook.window(tokyo.toLocalDate(), Edition.slot(tokyo.getHour()));
        long evening = EditionBook.window(toronto.toLocalDate(), Edition.slot(toronto.getHour()));
        assertNotEquals(LocalThought.forWindow(morning, ""), LocalThought.forWindow(evening, ""));
    }
}
