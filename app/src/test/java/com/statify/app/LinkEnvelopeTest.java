package com.statify.app;

import java.security.GeneralSecurityException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;
import static org.junit.Assert.*;

public class LinkEnvelopeTest {
    private static final String ACCOUNT = "synthetic-reader";
    @Test public void oneReceiverWithOrWithoutWriting() throws Exception {
        int size = -1;
        for (String key : new String[]{WritingKeys.newRecoveryKey(), ""}) {
            LinkEnvelope link = LinkEnvelope.create();
            UUID id = UUID.fromString(link.challenge());
            assertEquals(4, id.version());
            assertEquals(2, id.variant());
            assertFalse(link.qr().contains(id.toString()));
            assertEquals(LinkEnvelope.digest(id.toString()), LinkEnvelope.challengeOf(link.qr()));
            assertFalse(link.qr().contains(ACCOUNT));
            String box = LinkEnvelope.seal(link.qr(), ACCOUNT, key);
            assertTrue(box.matches("[A-Za-z0-9_-]{80,800}"));
            if (!key.isEmpty()) {
                assertFalse(box.contains(key));
                assertFalse(link.qr().contains(key));
                size = box.length();
            }
            assertEquals(size, box.length());
            assertEquals(key, link.open(ACCOUNT, box));
            assertTrue(link.expired());
            assertThrows(GeneralSecurityException.class, () -> link.open(ACCOUNT, box));
        }
    }

    @Test public void authenticatedContextBindsAccountChallengeAndReceiver() throws Exception {
        String key = WritingKeys.newRecoveryKey();
        LinkEnvelope grant = LinkEnvelope.create(), other = LinkEnvelope.create();
        String box = LinkEnvelope.seal(grant.qr(), ACCOUNT, key);
        assertThrows(GeneralSecurityException.class, () -> other.open(ACCOUNT, box));
        GeneralSecurityException wrong = assertThrows(GeneralSecurityException.class,
                () -> grant.open("another-reader", box));
        assertFalse(wrong.getMessage().contains(key));
        assertFalse(wrong.getMessage().contains(ACCOUNT));
        assertNull(wrong.getCause());
        assertThrows(GeneralSecurityException.class, () -> grant.open(ACCOUNT, box));

        LinkEnvelope original = LinkEnvelope.create();
        String different = original.qr().replace(LinkEnvelope.challengeOf(original.qr()), LinkEnvelope.digest(UUID.randomUUID().toString()));
        String redirected = LinkEnvelope.seal(different, ACCOUNT, key);
        assertThrows(GeneralSecurityException.class, () -> original.open(ACCOUNT, redirected));
    }

    @Test public void expiredCancelledOrRewoundReceiversAreUnavailable() throws Exception {
        AtomicLong clock = new AtomicLong(System.currentTimeMillis());
        LinkEnvelope link = new LinkEnvelope(clock::get);
        String box = LinkEnvelope.seal(link.qr(), ACCOUNT, "");
        clock.addAndGet(LinkEnvelope.TTL_MS - 1);
        assertFalse(link.expired());
        clock.incrementAndGet();
        assertTrue(link.expired());
        assertThrows(GeneralSecurityException.class, () -> link.open(ACCOUNT, box));

        LinkEnvelope revoked = LinkEnvelope.create();
        String sent = LinkEnvelope.seal(revoked.qr(), ACCOUNT, "");
        revoked.close();
        assertThrows(GeneralSecurityException.class, () -> revoked.open(ACCOUNT, sent));

        clock.set(System.currentTimeMillis());
        LinkEnvelope changedTime = new LinkEnvelope(clock::get);
        clock.decrementAndGet();
        assertTrue(changedTime.expired());
    }

    @Test public void acceptsOnlyFreshCanonicalDeviceRequests() throws Exception {
        String key = WritingKeys.newRecoveryKey();
        LinkEnvelope link = LinkEnvelope.create();
        String qr = link.qr();
        String[] pieces = qr.split(":");
        String invalidId = "00000000-0000-0000-0000-000000000000";
        long old = System.currentTimeMillis() - LinkEnvelope.TTL_MS;
        long future = System.currentTimeMillis() + LinkEnvelope.TTL_MS;
        for (String invalid : new String[]{null, "", "statify-key-v1:" + key, "https://example.org/" + qr,
                qr + "=", qr + "\n", qr.replace("v1:", "v2:"), qr.replace(pieces[1], invalidId),
                qr.replace(pieces[2], String.valueOf(old)), qr.replace(pieces[2], String.valueOf(future)),
                qr.replace(pieces[3], "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"),
                qr.replace(pieces[3], "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAB"),
                qr.substring(0, qr.length() - 1)}) {
            assertThrows(GeneralSecurityException.class, () -> LinkEnvelope.challengeOf(invalid));
            assertThrows(GeneralSecurityException.class, () -> LinkEnvelope.seal(invalid, ACCOUNT, key));
        }
        for (String uid : new String[]{null, "", " ", ACCOUNT + " "})
            assertThrows(GeneralSecurityException.class, () -> LinkEnvelope.seal(qr, uid, key));
        for (String invalidKey : new String[]{null, key + "=", key + " ", "123"})
            assertThrows(GeneralSecurityException.class, () -> LinkEnvelope.seal(qr, ACCOUNT, invalidKey));
    }

    @Test public void encryptedPayloadRequiresCanonicalEncodingAndAuthenticity() throws Exception {
        String key = WritingKeys.newRecoveryKey();
        for (int i = 0; i < 5; i++) {
            LinkEnvelope link = LinkEnvelope.create();
            String box = LinkEnvelope.seal(link.qr(), ACCOUNT, key);
            int middle = box.length() / 2;
            String edited = box.substring(0, middle) + (box.charAt(middle) == 'a' ? 'b' : 'a') +
                    box.substring(middle + 1);
            String value = new String[]{null, box + "=", box.substring(1), edited, box + "\n"}[i];
            assertThrows(GeneralSecurityException.class, () -> link.open(ACCOUNT, value));
            assertTrue(link.expired());
        }
    }
}
