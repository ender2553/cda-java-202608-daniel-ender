package com.peerpay.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One feed row as the viewer sees it (FR-26). The status is the constant "COMPLETED": a failed move rolls
 * back, so only completed rows exist. No balance appears here, so a replay can never return a stale one.
 */
public record TransactionView(
        long id,
        String type,
        String direction,
        String counterpartyHandle,
        String sourceLabel,
        BigDecimal amount,
        String memo,
        Instant createdAt,
        String status) {

    public static final String COMPLETED = "COMPLETED";
}
