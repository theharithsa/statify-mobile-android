package com.statify.app;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpaceSceneTest {
    @Test public void everyIllustrationAndUnknownFallback(){
        String[] keys=("sun blue-star red-star mercury venus earth moon mars jupiter saturn uranus neptune "+
                "nebula nebula-rose nebula-gold galaxy milky-way comet black-hole voyager station").split(" ");
        for(String key:keys)assertEquals(key,SpaceScene.forKey(key).name);
        for(String key:new String[]{null,"","undefined","body","New"})assertEquals("nebula",SpaceScene.forKey(key).name);
        assertEquals(.021458f,SpaceScene.seedOf("space-morning-01"),.000001f);
    }
    @Test public void creditNamesAiAsTheWriter(){
        for(String agency:new String[]{"NASA","ISRO"})
            assertEquals("Written by AI, using "+agency+" material",SpaceFacts.credit(agency));
    }
    @Test public void stableMixtureNeverTakesTwoSuccessiveSlots(){
        Set<String> topics=new HashSet<>();
        assertFalse(SpaceFacts.only(topics));
        topics.add("space");assertTrue(SpaceFacts.only(topics));
        assertFalse(SpaceFacts.mixed(topics,1));
        for(String category:new String[]{"life","work","nature","hope"}){
            topics.add(category);assertFalse(SpaceFacts.only(topics));
            int n=Math.max(3,topics.size());
            for(int i=0;i<90;i++){
                long window=i/2*4L+(i%2==0?1:3);
                assertEquals(i%n==0,SpaceFacts.mixed(topics,window));
            }
        }
    }
}
