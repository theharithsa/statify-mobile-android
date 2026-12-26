package com.statify.app;

import com.google.crypto.tink.HybridDecrypt;
import com.google.crypto.tink.HybridEncrypt;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.hybrid.HpkeParameters;
import com.google.crypto.tink.hybrid.HpkePublicKey;
import com.google.crypto.tink.hybrid.HybridConfig2026;
import com.google.crypto.tink.util.Bytes;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A single in-memory receiver. Only public HPKE material appears on screen.
 * Sender authorisation and single-use delivery are enforced by the account relay.
 */
final class LinkEnvelope implements AutoCloseable {
    static final long TTL_MS = 180_000L;
    private static final String PREFIX = "statify-link-v1:";
    private static final Pattern QR = Pattern.compile(PREFIX +
            "([0-9a-f]{64}):" +
            "([1-9][0-9]{12}):([A-Za-z0-9_-]{43})");
    private final String qr, challenge;
    private final LongSupplier wall;
    private final long created, started;
    private HybridDecrypt receiver;

    private static HpkeParameters suite() throws GeneralSecurityException {
        return HpkeParameters.builder()
                .setKemId(HpkeParameters.KemId.DHKEM_X25519_HKDF_SHA256)
                .setKdfId(HpkeParameters.KdfId.HKDF_SHA256)
                .setAeadId(HpkeParameters.AeadId.AES_256_GCM)
                .setVariant(HpkeParameters.Variant.NO_PREFIX).build();
    }

    static LinkEnvelope create() throws GeneralSecurityException {
        return new LinkEnvelope(System::currentTimeMillis);
    }

    LinkEnvelope(LongSupplier wall) throws GeneralSecurityException {
        this.wall = wall;
        KeysetHandle handle = KeysetHandle.generateNew(suite(), HybridConfig2026.get());
        HpkePublicKey key = (HpkePublicKey) handle.getPublicKeysetHandle().getPrimary().getKey();
        receiver = handle.getPrimitive(HybridConfig2026.get(), HybridDecrypt.class);
        challenge = UUID.randomUUID().toString();
        created = wall.getAsLong();
        started = System.nanoTime();
        qr = PREFIX + digest(challenge) + ":" + created + ":" + encode(key.getPublicKeyBytes().toByteArray());
    }

    // Only the requesting installation can redeem the public commitment.
    static String digest(String challenge) throws GeneralSecurityException {
        byte[] bytes = java.security.MessageDigest.getInstance("SHA-256")
                .digest(challenge.getBytes(StandardCharsets.UTF_8));
        StringBuilder out = new StringBuilder(64);
        for(byte b : bytes) out.append(Character.forDigit((b & 255) >>> 4, 16)).append(Character.forDigit(b & 15, 16));
        return out.toString();
    }
    String qr() { return qr; }
    String challenge() { return challenge; }
    synchronized boolean expired() {
        long age = wall.getAsLong() - created;
        return receiver == null || age < 0 || age >= TTL_MS ||
                System.nanoTime() - started >= TTL_MS * 1_000_000L;
    }
    @Override public synchronized void close() { receiver = null; }

    private static void require(boolean valid) throws GeneralSecurityException {
        if (!valid) throw new GeneralSecurityException("Device link unavailable.");
    }
    private static String encode(byte[] raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }
    private static byte[] decode(String data) throws GeneralSecurityException {
        require(data != null && data.length() <= 800 && data.matches("[A-Za-z0-9_-]+"));
        try {
            byte[] raw = Base64.getUrlDecoder().decode(data);
            require(encode(raw).equals(data));
            return raw;
        } catch (IllegalArgumentException invalid) {
            throw new GeneralSecurityException("Invalid link data.");
        }
    }
    private static Matcher parse(String qr) throws GeneralSecurityException {
        require(qr != null && qr.length() <= 150);
        Matcher m = QR.matcher(qr);
        require(m.matches());
        long age = System.currentTimeMillis() - Long.parseLong(m.group(2));
        // The phone displaying the QR always enforces its own three-minute deadline.
        require(age >= -5_000 && age < TTL_MS);
        byte[] key = decode(m.group(3));
        require(key.length == 32 && !Arrays.equals(key, new byte[32]));
        return m;
    }
    static String challengeOf(String qr) throws GeneralSecurityException {
        return parse(qr).group(1);
    }
    private static byte[] context(String qr, String uid) throws GeneralSecurityException {
        require(uid != null && !uid.isEmpty() && uid.length() <= 128 && uid.equals(uid.trim()));
        return (qr + ":" + uid).getBytes(StandardCharsets.UTF_8);
    }

    /** Fixed length conceals whether this reader has a vault. */
    static String seal(String qr, String uid, String key) throws GeneralSecurityException {
        byte[] payload = new byte[44];
        try {
            Matcher m = parse(qr);
            require(key != null);
            if (!key.isEmpty()) {
                WritingKeys.recovery(key);
                payload[0] = 1;
                for (int i = 0; i < key.length(); i++) payload[i + 1] = (byte)key.charAt(i);
            }
            HpkePublicKey recipient = HpkePublicKey.create(suite(), Bytes.copyFrom(decode(m.group(3))), null);
            KeysetHandle handle = KeysetHandle.newBuilder().setConfiguration(HybridConfig2026.get())
                    .addEntry(KeysetHandle.importKey(recipient).withRandomId().makePrimary()).build();
            HybridEncrypt sender = handle.getPrimitive(HybridConfig2026.get(), HybridEncrypt.class);
            return encode(sender.encrypt(payload, context(qr, uid)));
        } catch (GeneralSecurityException | RuntimeException invalid) {
            throw new GeneralSecurityException("Couldn’t prepare the device link.");
        } finally {
            Arrays.fill(payload, (byte)0);
        }
    }

    /** Burn the receiver even on a malformed delivery or a different account. */
    synchronized String open(String uid, String box) throws GeneralSecurityException {
        byte[] payload = null;
        try {
            require(!expired() && box != null && box.length() >= 80);
            payload = receiver.decrypt(decode(box), context(qr, uid));
            require(payload.length == 44 && !expired());
            if (payload[0] == 0) {
                require(Arrays.equals(payload, new byte[44]));
                return "";
            }
            require(payload[0] == 1);
            String key = new String(payload, 1, 43, StandardCharsets.US_ASCII);
            WritingKeys.recovery(key);
            return key;
        } catch (GeneralSecurityException | RuntimeException invalid) {
            throw new GeneralSecurityException("Couldn’t open the device link.");
        } finally {
            if (payload != null) Arrays.fill(payload, (byte)0);
            close();
        }
    }
}
