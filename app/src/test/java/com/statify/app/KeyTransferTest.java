package com.statify.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class KeyTransferTest {
    @Test public void onlyAcceptExactLocalKeys() {
        String key=WritingKeys.newRecoveryKey(), data=KeyTransfer.payload(key);
        assertEquals(key,KeyTransfer.read(data));
        for(String other:new String[]{null,"",key,"https://example.org/"+data,data+" ",data+"\n",
                data.substring(0,data.length()-1)+"B",data.replace("v1","v2")})
            assertNull(KeyTransfer.read(other));
    }
}
