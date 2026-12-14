package com.harborft.tvs.persistence;

import com.harborft.tvs.domain.Decision;
import com.harborft.tvs.domain.ReasonCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Immutable audit record of a single validation decision.
 *
 * <p>SECURITY / DATA INTEGRITY: this entity is insert-only. There are NO setters and
 * columns are marked {@code updatable = false}, so once persisted a decision cannot be
 * mutated through the JPA layer. This is the tamper-evidence guarantee for the audit
 * trail — a settled transaction's recorded outcome can never be silently rewritten.</p>
 */
@Entity
@Table(name = "audit_decision")
public class AuditDecision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Long id;

    @Column(name = "transaction_id", nullable = false, updatable = false, length = 64)
    private String transactionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, updatable = false, length = 16)
    private Decision decision;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason_code", updatable = false, length = 32)
    private ReasonCode reasonCode;

    @Column(name = "evaluated_at", nullable = false, updatable = false)
    private Instant evaluatedAt;

    protected AuditDecision() {
        // Required by JPA; not for application use.
    }

    public AuditDecision(String transactionId, Decision decision, ReasonCode reasonCode, Instant evaluatedAt) {
        this.transactionId = transactionId;
        this.decision = decision;
        this.reasonCode = reasonCode;
        this.evaluatedAt = evaluatedAt;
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

    // Intentionally NO setters: immutability is the data-integrity guarantee.
}
