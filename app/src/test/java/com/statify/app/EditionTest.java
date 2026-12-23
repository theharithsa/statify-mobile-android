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
}
