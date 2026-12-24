package com.statify.app;

import org.json.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class LocalThoughtTest {
    @Test public void onlyReviewedActiveLinesCanReachTheInstalledLibrary() throws Exception {
        JSONObject library = new JSONObject(Files.readString(Path.of("src/main/assets/thoughts.json")));
        assertFalse(library.getBoolean("showUnreviewed"));
        Set<String> ids = new HashSet<>();
        Set<String> texts = new HashSet<>();
        JSONArray items = library.getJSONArray("thoughts");
        int[] ordinary = new int[4], gentle = new int[4];
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            assertTrue(item.getBoolean("reviewed"));

            String id = item.getString("id"), line = item.getString("text");
            assertTrue(EditionThought.validId(id));
            assertTrue(ids.add(id));
            assertTrue(texts.add(line));
            assertTrue(line.length() > 0 && line.length() <= 320 && !line.contains("http"));
            if (!item.getBoolean("active")) continue;
            JSONArray slots = item.getJSONArray("slots");
            boolean quiet = item.getString("tone").equals("gentle");
            assertEquals(id.startsWith("gentle-"), quiet);
            for (int s=0; s<slots.length(); s++) {
                int slot = slots.getInt(s);
                if (quiet) gentle[slot]++; else ordinary[slot]++;
            }
        }
        for (int slot : new int[]{1,3}) {
            assertTrue(ordinary[slot] >= 60);
            assertTrue(gentle[slot] >= 2);
        }
    }

    @Test public void theSameInstantCanHaveDifferentLocalEditions() {
        Instant instant = Instant.parse("2026-12-24T01:00:00Z");
        ZonedDateTime tokyo = instant.atZone(ZoneId.of("Asia/Tokyo"));
        ZonedDateTime toronto = instant.atZone(ZoneId.of("America/Toronto"));
        assertEquals(EditionBook.window(LocalDate.of(2026,12,24),1), Edition.windowAt(tokyo));
        assertEquals(EditionBook.window(LocalDate.of(2026,12,23),3), Edition.windowAt(toronto));
    }
}
