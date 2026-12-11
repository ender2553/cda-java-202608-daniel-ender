package com.peerpay.domain;

import java.util.UUID;

/** One row of idempotency_key. The primary key is (userId, key), so a key is private to its user. */
public record IdempotencyRecord(
        long userId,
        UUID key,
        String operation,
        String fingerprint,
        Long transactionId) {
}
