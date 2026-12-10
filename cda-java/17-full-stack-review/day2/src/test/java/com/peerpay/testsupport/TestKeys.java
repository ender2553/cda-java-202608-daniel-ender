package com.peerpay.testsupport;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Signing keys for tests, generated randomly when the test JVM starts (Architecture 7.5): no secret is
 * committed, and a token signed for one test run can never be valid anywhere else.
 */
public final class TestKeys {

    private static final SecureRandom RANDOM = new SecureRandom();

    /** The key the application under test verifies with. */
    public static final byte[] APP_KEY = randomKey();

    /** A different key, for "signed by someone else" tokens. */
    public static final byte[] OTHER_KEY = randomKey();

    private TestKeys() {
    }

    /** The value for the peerpay.jwt.secret property: Base64 of the app key. */
    public static String secretBase64() {
        return Base64.getEncoder().encodeToString(APP_KEY);
    }

    private static byte[] randomKey() {
        byte[] key = new byte[32];
        RANDOM.nextBytes(key);
        return key;
    }
}
