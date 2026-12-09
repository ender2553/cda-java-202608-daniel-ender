package com.harborft.tvs.web;

import com.harborft.tvs.domain.Decision;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.persistence.AuditDecision;

import java.time.Instant;

/**
 * Read DTO for {@code GET /api/decisions}: { id, transactionId, decision, reasonCode, evaluatedAt }.
 */
public class DecisionDto {

    private final Long id;
    private final String transactionId;
    private final Decision decision;
    private final ReasonCode reasonCode;
    private final Instant evaluatedAt;

    public DecisionDto(Long id, String transactionId, Decision decision, ReasonCode reasonCode, Instant evaluatedAt) {
        this.id = id;
        this.transactionId = transactionId;
        this.decision = decision;
        this.reasonCode = reasonCode;
        this.evaluatedAt = evaluatedAt;
    }

    public static DecisionDto from(AuditDecision a) {
        return new DecisionDto(a.getId(), a.getTransactionId(), a.getDecision(), a.getReasonCode(), a.getEvaluatedAt());
    }

    public Long getId() {
        return id;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public Decision getDecision() {
        return decision;
    }

    public ReasonCode getReasonCode() {
        return reasonCode;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }
}
