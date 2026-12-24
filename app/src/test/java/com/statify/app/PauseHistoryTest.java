package com.statify.app;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class PauseHistoryTest {
    private static final String DAY = "2026-12-24", ID = DAY + "-1", LINE = "Something for me";
    private static PauseBook.Item sample() {
        return new PauseBook.Item(ID,"life-001","One thought",false,"");
    }

    @Test public void bookmarkAndWritingSurviveIndependentEdits() throws Exception {
        PauseBook.Item item = sample().write(LINE).bookmark(true);
        PauseBook.Item copy = PauseBook.Item.restore(item.encode());
        assertNotNull(copy);
        assertEquals(item.key(), copy.key());
        assertEquals(LINE, copy.line);
        assertTrue(copy.saved);
        assertFalse(copy.write("").empty());
        assertFalse(copy.bookmark(false).empty());
        assertTrue(copy.write("").bookmark(false).empty());
        assertTrue(copy.issued());
        assertFalse(new PauseBook.Item(ID,"","Local",true,"").issued());
        assertNull(PauseBook.Item.restore("bad json"));
    }

    @Test public void linesAreBoundedPlainTextAndDoNotSplitSurrogatePairs() {
        assertEquals("\nOne\nline\t", PauseBook.clean("\nOne\r\nline\t"));
        assertEquals("",PauseBook.clean("   \n  "));
        String words="A long paragraph. ".repeat(64)+"\n\nAnd another.";
        assertEquals(words,PauseBook.clean(words));
        assertEquals("a".repeat(PauseBook.MAX_LENGTH), PauseBook.clean("a".repeat(PauseBook.MAX_LENGTH+1)));
        String prefix = "x".repeat(PauseBook.MAX_LENGTH-1);
        assertEquals(prefix, PauseBook.clean(prefix + "\ud83d\udc99"));
    }

    @Test public void historyPayloadNeverContainsAPrivateSentence() {
        for (String action : new String[]{"save","unsave","wrote","eraseLine","pause","heart","minus"}) {
            Map<String,Object> body = PauseHistory.record("00000000-0000-4000-8000-000000000000",ID,action);
            assertEquals(Map.of("op","record","grant","00000000-0000-4000-8000-000000000000","editionId",ID,"action",action),body);
        }
        for (String id : new String[]{DAY + "-0",DAY + "-2","2026-02-30-1",ID + " ",LINE})
            assertThrows(IllegalArgumentException.class, () -> PauseHistory.record("00000000-0000-4000-8000-000000000000",id,"wrote"));
        assertThrows(IllegalArgumentException.class, () -> PauseHistory.record("",ID,"save"));
        assertThrows(IllegalArgumentException.class, () -> PauseHistory.record("00000000-0000-4000-8000-000000000000",ID,LINE));
    }

    @Test public void cloudListUsesOnlySavedIdsFromTheRightDayAndSlot() {
        Map<String,Object> item = Map.of("editionId", ID, "thoughtId","life-001", "saved",true, "wrote",true, "line",LINE);
        Map<String,Object> day = Map.of("date", DAY, "slots", Map.of("1", item, "3", item));
        assertEquals(Map.of(ID,"life-001"), PauseHistory.saved(List.of(day)));
        assertTrue(PauseHistory.saved(Collections.nCopies(32, day)).isEmpty());
        assertTrue(PauseHistory.saved(List.of(Map.of("date","2026-12-25","slots",day.get("slots")))).isEmpty());
        for (Object saved : new Object[]{false,"true",1}) {
            Map<String,Object> copy = new HashMap<>(item);
            copy.put("saved",saved);
            assertTrue(PauseHistory.saved(List.of(Map.of("date",DAY,"slots",Map.of("1",copy)))).isEmpty());
        }
    }
}
