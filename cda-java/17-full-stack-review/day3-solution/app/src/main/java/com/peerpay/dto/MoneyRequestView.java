package com.peerpay.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** One request as the viewer sees it. Direction is INCOMING (you are the payer) or OUTGOING (you asked). */
public record MoneyRequestView(
        long id,
        String direction,
        String counterpartyHandle,
        BigDecimal amount,
        String memo,
        String status,
        Instant createdAt) {
}
