package com.peerpay.domain;

import java.time.Instant;
import java.util.UUID;

/** One row of audit_event. Nullable columns are boxed or null-able objects. */
public record AuditEvent(
        long id,
        Instant occurredAt,
        Long actorUserId,
        String actorHandle,
        AuditAction action,
        String targetType,
        Long targetId,
        Outcome outcome,
        String reasonCode,
        UUID correlationId) {
}
