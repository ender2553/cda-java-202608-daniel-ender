package com.peerpay.dto;

import java.time.Instant;

/** One audit row for the admin view (FR-29). The correlation id is deliberately left out. */
public record AuditView(
        long id,
        Instant occurredAt,
        String actorHandle,
        String action,
        String targetType,
        Long targetId,
        String outcome,
        String reasonCode) {
}
