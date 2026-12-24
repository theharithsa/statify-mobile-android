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

    private JSONObject library() throws Exception {
        return new JSONObject(Files.readString(Path.of("src/main/assets/thoughts.json")));
    }

    @Test public void installedLabelsAndSlugsMatchTheLibrary() throws Exception {
        JSONObject labels = library().getJSONObject("categories");
        for(int i=0;i<Edition.categories.length;i++)
            assertEquals(Edition.labels[i],labels.getJSONObject(Edition.categories[i]).getString("label"));
    }

    @Test public void sameCleanAccountAsBackendPicksTheSameThought() throws Exception {
        ThoughtLibrary copy = new ThoughtLibrary(library());
        long today=EditionBook.window(LocalDate.parse("2026-12-25"),1);
        assertEquals("life-023",copy.pick(today,"",Set.of(),List.of(),"").id);
        assertEquals("gentle-001",copy.pick(today+2,"",Set.of(),List.of(),"").id);
        assertEquals("love-001",copy.pick(today,"",Set.of("love"),List.of(),"").id);
        assertEquals("gentle-003",copy.pick(today,"",Set.of("gentle"),List.of(),"").id);
    }

    @Test public void everyAllowedEntryBeforeRepeatingAndNoImplicitOptIn() throws Exception {
        JSONObject raw = library();
        JSONArray items = raw.getJSONArray("thoughts");
        Set<String> gated = Set.of("business","rich-mindset","inventions");
        for(int slot : new int[]{1,3}) {
            Set<String> expected = new HashSet<>();
            for(int i=0;i<items.length();i++) {
                JSONObject row = items.getJSONObject(i);
                if(row.getBoolean("active") && new ThoughtLibrary.Line(row).slots.contains(slot)
                        && !gated.contains(row.getString("category"))) expected.add(row.getString("id"));
            }
            ThoughtLibrary copy = new ThoughtLibrary(raw);
            List<String> picks = new ArrayList<>();
            for(int n=0;n<expected.size();n++) {
                ThoughtLibrary.Line line=copy.pick(4L*n+slot,"",Set.of(),picks,"");
                assertTrue(expected.contains(line.id));
                assertFalse(picks.contains(line.id));
                picks.add(0,line.id);
            }
            assertEquals(expected,new HashSet<>(picks));
        }
        for(String name:gated) {
            assertFalse(ThoughtLibrary.allowed(name+"-001", Set.of("Business")));
            assertTrue(ThoughtLibrary.allowed(name+"-001", Set.of(name)));
        }
    }

    @Test public void draftAndRetiredEntriesCannotEnterRotation() throws Exception {
        JSONObject raw=library();
        JSONObject first=raw.getJSONArray("thoughts").getJSONObject(0);
        raw.put("thoughts",new JSONArray().put(first));
        assertNotNull(new ThoughtLibrary(raw).pick(1,"",Set.of(),List.of(),""));
        first.put("reviewed",false);
        assertNull(new ThoughtLibrary(raw).pick(1,"",Set.of(),List.of(),""));
        first.put("reviewed",true).put("active",false);
        assertNull(new ThoughtLibrary(raw).pick(1,"",Set.of(),List.of(),""));
        first.put("active",true);
        raw.put("showUnreviewed",true);
        assertNull(new ThoughtLibrary(raw).pick(1,"",Set.of(),List.of(),""));
    }
}
