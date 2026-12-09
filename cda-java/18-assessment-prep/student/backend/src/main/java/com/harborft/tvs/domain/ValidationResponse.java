package com.harborft.tvs.domain;

/**
 * Result returned to the caller of {@code POST /api/validate}.
 * Shape is fixed by the shared API contract: { decision, reasonCode, transactionId }.
 * {@code reasonCode} is null when the decision is ACCEPTED.
 */
public class ValidationResponse {

    private final Decision decision;
    private final ReasonCode reasonCode;
    private final String transactionId;

    public ValidationResponse(Decision decision, ReasonCode reasonCode, String transactionId) {
        this.decision = decision;
        this.reasonCode = reasonCode;
        this.transactionId = transactionId;
    }

    public static ValidationResponse accepted(String transactionId) {
        return new ValidationResponse(Decision.ACCEPTED, null, transactionId);
    }

    public static ValidationResponse rejected(ReasonCode reasonCode, String transactionId) {
        return new ValidationResponse(Decision.REJECTED, reasonCode, transactionId);
    }

    public Decision getDecision() {
        return decision;
    }

    public ReasonCode getReasonCode() {
        return reasonCode;
    }

    public String getTransactionId() {
        return transactionId;
    }
}
