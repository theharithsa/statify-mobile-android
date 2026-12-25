package com.statify.app;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class SavedBookmarkTest {
    @Test public void wireCarriesOnlyStablePublicReferences() {
        SavedBookmark thought = SavedBookmark.thought("life-004","2026-12-26-3",true,true);
        assertEquals(Map.of("kind","thought","id","life-004","date","2026-12-26","slot",3,
                "quoteOnly",true,"saved",true),thought.wire());
        SavedBookmark verse = SavedBookmark.card("wisdom","wisdom-dawn","",true);
        assertEquals(Map.of("kind","wisdom","id","wisdom-dawn","date","","slot",0,"saved",true),verse.wire());
        for (SavedBookmark row : List.of(thought,verse,SavedBookmark.card("news","jan27-1","2027-01-01",true))) {
            assertEquals(row.wire(),SavedBookmark.decode(row.encode()).wire());
            Map<String,Object> server = row.wire();
            server.remove("saved");
            assertEquals(row.encode(),SavedBookmark.from(server).encode());
            assertEquals(row.key(),SavedBookmark.from(server).key());
        }
    }

    @Test public void lastIntentKeepsEachEditionIndependent() {
        SavedBookmark morning = SavedBookmark.thought("life-004","2026-12-26-1",true,true);
        SavedBookmark evening = SavedBookmark.thought("life-004","2026-12-26-3",true,true);
        SavedBookmark remove = SavedBookmark.thought("life-004","2026-12-26-1",false,true);
        assertNotEquals(morning.key(),evening.key());
        assertEquals(morning.key(),remove.key());
        assertFalse(remove.wire().containsKey("quoteOnly"));
        assertFalse(SavedBookmark.decode(remove.encode()).saved);
        assertEquals(SavedBookmark.card("news","ocean","2027-01-02",true).key(),
                SavedBookmark.card("news","ocean","",false).key());
    }

    @Test public void malformedQueueAndInvalidFieldsCannotBecomeAPayload() {
        for (String value : List.of("writing:life-004:2027-01-01:1:y","thought:life-004:2027-01-01:2:y",
                "news:some personal words::0:y","news:safe::3:y","wisdom:valid::0:q",
                "news:valid::0:y:extra","thought:life-004::3:y","wisdom:test:2027-02-29:0:y",
                "news:test:0000-11-11:0:y","thought:life-004:2027-01-01:3:1"))
            assertNull(value,SavedBookmark.decode(value));
        assertNull(SavedBookmark.from(Map.of("kind","wisdom","id","wisdom-dawn","date","","slot","0")));
        assertNull(SavedBookmark.from(Map.of("kind","thought","id","life-004","date","2027-01-01","slot",1,
                "quoteOnly","true")));
    }
}
