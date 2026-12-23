package com.statify.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class EditionTest {
    @Test public void boundaries(){
        for(int s=0;s<4;s++){
            assertEquals(s,Edition.slot(6*s));assertEquals(s,Edition.slot(6*s+5));
        }
    }
    @Test public void negativeFeedbackChangesNextPick(){
        assertEquals(0,Edition.select(.5,.5,2));
        assertEquals(1,Edition.select(Edition.score(0,1),.5,2));
    }
    @Test public void uniqueDailyEditionPerInterest(){
        for(int i=-1;i<Edition.topics.length;i++){
            java.util.Set<String> headlines=new java.util.HashSet<>();
            java.util.Set<String> thoughts=new java.util.HashSet<>();
            for(int slot=0;slot<4;slot++){
                Edition.Story s=Edition.story(slot,i,72);
                assertTrue(headlines.add(s.headline));assertTrue(thoughts.add(s.thought));
                assertEquals(2,s.body.split("\n\n").length);
            }
        }
    }
}
