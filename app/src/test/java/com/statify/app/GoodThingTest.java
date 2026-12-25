package com.statify.app;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public final class GoodThingTest {
    private Map<String,String> example() {
        return new HashMap<>(Map.of("id","new-maps","date","2028-02-29","interest","science",
                "title","A map of the coast","text","A team mapped the shore. Visitors now have a guide.",
                "quote","Visitors can use the new map.","source","NASA",
                "url","https://science.nasa.gov/earth/earth-observatory/new-maps/"));
    }
    private void reject(String field,String value) {
        Map<String,String> data = example();
        data.put(field,value);
        assertFalse(field,GoodThing.valid(data));
    }

    @Test public void exactHostAndArticlePathOnly() {
        assertEquals("https://statify.today/good-things.json",StatifyEndpoint.GOOD_THINGS);
        assertTrue(GoodThing.valid(example()));
        String link = example().get("url");
        for (String suffix:List.of("?query","#fragment","../article/","%2f"," ", "\n","more/")) reject("url",link+suffix);
        for (String invalid:List.of("www.science.nasa.gov","science.nasa.gov.attacker.test",
                "example@science.nasa.gov","science.nasa.gov:443","science.nasa.gov@example.test"))
            reject("url",link.replace("science.nasa.gov",invalid));
        reject("url",link.replace("https:","http:"));
        reject("url",link.replace("new-maps","image-of-the-day"));
        reject("source","Other");
    }

    @Test public void strictPlainTextAndValidCalendar() {
        for(String field:example().keySet()) {
            Map<String,String> missing=example(); missing.remove(field);
            assertFalse(GoodThing.valid(missing));
        }
        reject("id","-bad");
        reject("date","2026-02-29");
        reject("date","0000-02-29");
        reject("date","2028-2-29");
        reject("interest","money");
        reject("title","<em>Hello</em>");
        reject("title","Invisible\u202econtrol");
        reject("title","A".repeat(91));
        reject("text","A guide is now available.");
        reject("text","One sentence. Two sentences. Three sentences. Four sentences.");
        reject("text","A guide is now available. It is " + "a".repeat(400) + ".");
        reject("quote","Short.");
        reject("extra","ignored");
    }
}
