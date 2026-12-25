package com.statify.app;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.Test;
import static org.junit.Assert.*;

public final class GoodThingFileTest {
    static final String URL="https://science.nasa.gov/earth/earth-observatory/new-maps/";
    static final String TITLE="A map of the coast";
    static final String ITEM="{\"id\":\"new-maps\",\"date\":\"DAY\",\"interest\":\"science\","
            + "\"title\":\""+TITLE+"\",\"text\":\"A team mapped the shore. Visitors now have a guide.\","
            + "\"quote\":\"Visitors can use the new map.\",\"source\":\"NASA\",\"url\":\""+URL+"\"}";
    static final String FILE="{\"enabled\":true,\"items\":["+ITEM+"]}";
    static byte[] data(LocalDate day) {
        return FILE.replace("DAY",day.toString()).getBytes(StandardCharsets.UTF_8);
    }

    @Test public void closedWithAnyBadInputEvenForADifferentDay() {
        LocalDate now=LocalDate.parse("2026-12-25");
        byte[] bytes=data(now);
        GoodThing current=GoodThing.read(bytes,now);
        assertNotNull(current);
        assertEquals(TITLE,current.title);
        assertEquals(URL,GoodThing.read(current.copy().getBytes(StandardCharsets.UTF_8),null).url);
        assertNull(GoodThing.read(null,now));
        assertNull(GoodThing.read(new byte[65537],now));
        assertNull(GoodThing.read(bytes,now.plusDays(1)));
        String valid=new String(bytes,StandardCharsets.UTF_8);
        String tomorrow=ITEM.replace("DAY",now.plusDays(1).toString());
        for(String malformed:new String[]{"", "[]", "null", "{", valid+"!", valid+"{}",
                valid.replace("true","false"), valid.replace("true","1"),valid.replace("true","\"true\""),
                valid.replace("true","true,\"enabled\":true"),valid.replace("\"id\":","\"id\":\"original\",\"id\":"),
                valid.replace("NASA","ESA"),valid.replace("NASA","NASA\\u0000"),
                valid.replace(URL,URL+"?redirect"), valid.replace("]}",","+tomorrow+"]}"),
                valid.replace("]}",","+tomorrow.replace("science.nasa.gov","example.org")+"]}")})
            assertNull(malformed,GoodThing.read(malformed.getBytes(StandardCharsets.UTF_8),now));
        bytes[bytes.length-2]=(byte)0xff;
        assertNull(GoodThing.read(bytes,now));
    }
}
