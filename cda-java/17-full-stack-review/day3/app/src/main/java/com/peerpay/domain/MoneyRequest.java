package com.peerpay.domain;

import java.math.BigDecimal;
import java.time.Instant;

/** One row of money_request. */
public record MoneyRequest(
        long id,
        long requesterId,
        long payerId,
        BigDecimal amount,
        String memo,
        RequestStatus status,
        Instant createdAt,
        Instant updatedAt) {
}
