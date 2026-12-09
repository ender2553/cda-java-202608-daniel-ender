package com.peerpay.integration;

import java.util.UUID;

/** Unique data per test: the app role cannot DELETE, so tests never clean up and never assume an empty table. */
final class TestData {

    /** Shaped like a BCrypt hash so it passes the table's CHECK. Not a real credential. */
    static final String BCRYPT_SHAPED_HASH = "$2a$10$" + "a".repeat(53);

    private TestData() {
    }

    static String uniqueHandle() {
        return "t_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    static String emailFor(String handle) {
        return handle + "@example.test";
    }
}
