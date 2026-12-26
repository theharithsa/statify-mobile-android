package com.statify.app;

import java.security.GeneralSecurityException;
import org.junit.Test;
import static org.junit.Assert.*;

public class KeyTransferTest {
    @Test public void scannerRejectsOldRecoveryCodesAndUrls() throws Exception {
        try(LinkEnvelope link=LinkEnvelope.create()){
            assertEquals(LinkEnvelope.digest(link.challenge()),LinkEnvelope.challengeOf(link.qr()));
            String key=WritingKeys.newRecoveryKey();
            for(String other:new String[]{null,"",key,"statify-key-v1:"+key,"https://example.org/"+link.qr()})
                assertThrows(GeneralSecurityException.class,()->LinkEnvelope.challengeOf(other));
        }
    }
}
