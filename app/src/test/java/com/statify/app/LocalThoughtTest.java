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

    private static final long FIRST = EditionBook.window(LocalDate.parse("2026-01-01"),1);
    private static final String A = "fixture-reader-a", B = "fixture-reader-b";

    private List<String> run(ThoughtLibrary copy, String reader, Set<String> categories, int turns) {
        List<String> seen=List.of(), results=new ArrayList<>();
        for(int n=0;n<turns;n++){
            long at=FIRST+n*2L;
            String id=copy.pick(at,"practical",categories,seen,reader).id;
            results.add(id);
            seen=copy.after(at,categories,seen,id);
        }
        return results;
    }

    @Test public void noArchiveUsesTheEditionWithoutChangingThePreferencePhase() throws Exception {
        ThoughtLibrary copy = new ThoughtLibrary(library());
        Set<String> choices = Set.of("business","growth");
        Set<String> distinct = new HashSet<>();
        List<String> marker = List.of();
        for (int n=0;n<180;n++) {
            long at = FIRST + 2L*n;
            ThoughtLibrary.Rotation rotation = new ThoughtLibrary.Rotation(false,marker);
            ThoughtLibrary.Line line = copy.pick(at,"practical",choices,rotation,A);
            assertEquals(line.id,copy.pick(at,"practical",choices,rotation,A).id);
            assertFalse(marker.contains(line.id));
            assertTrue(line.slots.contains(Math.floorMod(at,4)));
            assertTrue(ThoughtLibrary.allowed(line.id,choices));
            assertEquals(ThoughtLibrary.chosenTurn(at,A), choices.contains(line.category));
            distinct.add(line.id);
            marker = List.of(line.id);
        }
        assertTrue(distinct.size()>30);
    }

    @Test public void oneEligibleLineCanStillBeReadWithArchiveOff() throws Exception {
        ThoughtLibrary copy = new ThoughtLibrary(synthetic(1,1));
        ThoughtLibrary.Rotation rotation = new ThoughtLibrary.Rotation(false,List.of("life-100"));
        assertEquals("life-100",copy.pick(FIRST,"",Set.of(),rotation,A).id);
    }

    @Test public void firstTwelveWindowsMatchTheServiceFixtures() throws Exception {
        ThoughtLibrary copy = new ThoughtLibrary(library());
        Set<String> selected=Set.of("business","growth");
        assertEquals(List.of("growth-003","emotions-042","life-006","business-003",
                "gentle-003","life-029","love-055","emotions-039","emotions-057","emotions-053","life-027","love-002"),
                run(copy,A,selected,12));
        assertEquals(List.of("business-003","emotions-042","emotions-005","growth-003",
                "emotions-032","emotions-062","gentle-007","love-096","gentle-010","life-004","life-031","love-024"),
                run(copy,B,selected,12));
        assertFalse(copy.categories().contains("inventions"));
    }

    private JSONObject row(String id, String category, Integer... slots) throws JSONException {
        return new JSONObject().put("id",id).put("text",id).put("category",category)
                .put("active",true).put("reviewed",true).put("style","quiet")
                .put("slots",new JSONArray(Arrays.asList(slots)));
    }

    private JSONObject synthetic(int life, int business) throws JSONException {
        JSONArray items = new JSONArray();
        for(int i=100;i<100+life;i++)items.put(row("life-"+i,"life",1,3));
        for(int i=100;i<100+business;i++)items.put(row("business-"+i,"business",1,3));
        return new JSONObject().put("showUnreviewed",false).put("thoughts",items);
    }

    @Test public void sixtyDaysHaveExactlyFortyChosenTurnsWhenContentAllows() throws Exception {
        ThoughtLibrary copy=new ThoughtLibrary(synthetic(120,45));
        for(String uid:List.of(A,B,"reader-π")){
            List<String> order=run(copy,uid,Set.of("business"),120);
            assertEquals(120,new HashSet<>(order).size());
            assertEquals(40,order.stream().filter(id->id.startsWith("business-")).count());
            for(int n=0;n<120;n++)assertEquals(ThoughtLibrary.chosenTurn(FIRST+n*2,uid),
                    order.get(n).startsWith("business-"));
            List<String> noChoice=run(copy,uid,Set.of(),120);
            assertTrue(noChoice.stream().allMatch(id->id.startsWith("life-")));
            assertEquals(120,new HashSet<>(noChoice).size());
        }
    }

    @Test public void sixtyDaysOfInstalledContentRespectBothSlotsAndEveryChoice() throws Exception {
        JSONObject raw=library();
        ThoughtLibrary copy=new ThoughtLibrary(raw);
        JSONArray items=raw.getJSONArray("thoughts");
        List<ThoughtLibrary.Line> active=new ArrayList<>();
        for(int i=0;i<items.length();i++){
            JSONObject row=items.getJSONObject(i);
            if(row.getBoolean("active") && row.getBoolean("reviewed")) active.add(new ThoughtLibrary.Line(row));
        }
        Set<String> gated=Set.of("business","rich-mindset","inventions");
        for(Set<String> choices:List.of(Set.<String>of(),Set.of("business"),Set.of(Edition.categories))){
            List<String> seen=List.of();
            for(int turn=0;turn<120;turn++){
                long at=FIRST+turn*2;
                int slot=Math.floorMod(at,4);
                Set<String> pool=new HashSet<>(), chosen=new HashSet<>();
                for(ThoughtLibrary.Line line:active){
                    if(!line.slots.contains(slot) || (gated.contains(line.category)&&!choices.contains(line.category)))continue;
                    pool.add(line.id);
                    if(choices.contains(line.category))chosen.add(line.id);
                }
                String id=copy.pick(at,"practical",choices,seen,A).id;
                assertTrue(pool.contains(id));
                if(!seen.containsAll(pool)){
                    assertFalse(seen.contains(id));
                    chosen.removeAll(seen);
                    if(ThoughtLibrary.chosenTurn(at,A)&&!chosen.isEmpty())assertTrue(chosen.contains(id));
                }
                seen=copy.after(at,choices,seen,id);
                assertEquals(id,seen.get(0));
                assertEquals(seen.size(),new HashSet<>(seen).size());
            }
        }
    }

    @Test public void tinyAndEveningOnlyChoicesDoNotForceRepeats() throws Exception {
        JSONObject raw=synthetic(120,1);
        raw.getJSONArray("thoughts").put(row("growth-100","growth",3));
        ThoughtLibrary copy=new ThoughtLibrary(raw);
        List<String> one=run(copy,A,Set.of("business"),120);
        assertEquals(1,Collections.frequency(one,"business-100"));
        List<String> evening=run(copy,A,Set.of("growth"),120);
        assertEquals(1,Collections.frequency(evening,"growth-100"));
        assertEquals(1,evening.indexOf("growth-100")%2);
        assertTrue(evening.stream().noneMatch(id->id.startsWith("business")));
        List<String> all=run(copy,A,Set.of(Edition.categories),120);
        assertEquals(120,new HashSet<>(all).size());
    }

    @Test public void changesTakeEffectWithinAnOngoingRotation() throws Exception {
        JSONObject raw=synthetic(120,45);
        ThoughtLibrary copy=new ThoughtLibrary(raw);
        List<String> seen=List.of();
        for(int n=0;n<120;n++){
            if(n==30){
                JSONArray items=raw.getJSONArray("thoughts");
                for(int i=0;i<items.length();i++)if(items.getJSONObject(i).getString("category").equals("business"))
                    items.getJSONObject(i).put("active",false);
                items.put(row("business-777","business",1,3));
                copy=new ThoughtLibrary(raw);
            }
            long at=FIRST+2*n;
            Set<String> selected=n>=15 && n<60 ? Set.of("business") : Set.of();
            String id=copy.pick(at,"",selected,seen,A).id;
            if(n==30)assertEquals("business-777",id);
            if(n<15 || n>30)assertTrue(id.startsWith("life-"));
            assertFalse(seen.contains(id));
            seen=copy.after(at,selected,seen,id);
            if(n>=30)assertTrue(seen.stream().noneMatch(old->old.startsWith("business-1")));
        }
    }

    @Test public void styleOnlyReordersTheFirstThree() throws Exception {
        JSONObject raw=synthetic(8,0);
        ThoughtLibrary copy=new ThoughtLibrary(raw);
        List<String> order=run(copy,A,Set.of(),8);
        for(int n:new int[]{3,2,1}) {
            JSONArray contents=raw.getJSONArray("thoughts");
            for(int i=0;i<contents.length();i++){
                JSONObject line=contents.getJSONObject(i);
                if(line.getString("id").equals(order.get(n)))line.put("style","practical");
            }
            assertEquals(order.get(n==3?0:n),run(new ThoughtLibrary(raw),A,Set.of(),1).get(0));
        }
    }

    @Test public void migrationAndResetKeepOtherSlotAndNewestHalfUpToFourteen() throws Exception {
        assertEquals(List.of("z","a","b","d","c"),ThoughtLibrary.migrate("z","a,z,c","b,d"));
        for(int size : List.of(1,2,5,32)){
            JSONArray items=new JSONArray().put(row("love-999","love",3));
            List<String> recent=new ArrayList<>(List.of("love-999"));
            for(int i=100;i<100+size;i++){
                items.put(row("life-"+i,"life",1));
                recent.add("life-"+i);
            }
            ThoughtLibrary copy=new ThoughtLibrary(new JSONObject().put("showUnreviewed",false).put("thoughts",items));
            String next=copy.pick(FIRST,"",Set.of(),recent,A).id;
            int keep=Math.min(14,size/2);
            assertFalse(recent.subList(0,keep+1).contains(next));
            List<String> after=copy.after(FIRST,Set.of(),recent,next);
            assertEquals(recent.subList(0,keep+1),after.subList(1,after.size()));
        }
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
