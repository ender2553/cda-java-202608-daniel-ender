package com.harborft.tvs.service;

import com.harborft.tvs.domain.Decision;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.domain.ValidationResponse;
import com.harborft.tvs.persistence.AuditDecision;
import com.harborft.tvs.persistence.AuditDecisionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Application service for transaction validation. Runs the engine and writes an
 * immutable audit record for every decision (accepted or rejected).
 *
 * <p>The collaborators (engine, audit repository, clock) are injected for you.
 * COMPLETE (apprentice): implement {@link #validate(Transaction)} so it runs the engine
 * AND persists an immutable {@link AuditDecision} for the outcome, and implement
 * {@link #getDecisions()}.</p>
 *
 * <p>Implementation note: the original TODO is retained as starter documentation.
 * Every completed validation is recorded using the engine's decision and the
 * injected clock.</p>
 */
@Service
public class ValidationService {

    private final ValidationEngine engine;
    private final AuditDecisionRepository auditRepository;
    private final Clock clock;

    public ValidationService(ValidationEngine engine,
                             AuditDecisionRepository auditRepository,
                             Clock clock) {
        this.engine = engine;
        this.auditRepository = auditRepository;
        this.clock = clock;
    }

    /**
     * Validate and persist. The audit write must happen in the same transaction as the
     * decision so there is always a record of what was decided.
     *
     * <p>SECURITY / INTEGRITY: persist a fresh immutable {@link AuditDecision} built
     * from the engine result — raw client input is never stored, and the record can
     * never be updated afterwards.</p>
     *
     * <p>COMPLETE (apprentice): call {@code engine.evaluate(transaction)}, build and
     * {@code save} an {@link AuditDecision} (use {@code Instant.now(clock)} for the
     * timestamp), and return the response.</p>
     */
    @Transactional
    public ValidationResponse validate(Transaction transaction) {

        // COMPLETE: run the engine, persist an immutable audit record, return the response.
        // The engine performs the authoritative validation.
        ValidationResponse response = engine.evaluate(transaction);

        // Build a fresh immutable audit record from the validation outcome.
        AuditDecision auditDecision = new AuditDecision(
                response.getTransactionId(),
                response.getDecision(),
                response.getReasonCode(),
                Instant.now(clock)
        );

        // Persist accepted and rejected decisions alike.
        auditRepository.save(auditDecision);

        return response;
    }

    @Transactional(readOnly = true)
    public List<AuditDecision> getDecisions() {

        // COMPLETE: return the audit decisions in evaluation order
        // (see AuditDecisionRepository.findAllByOrderByEvaluatedAtAsc()).
        return auditRepository.findAllByOrderByEvaluatedAtAsc();
    }

    /** Convenience accessor used by tests/diagnostics. */
    public Decision decisionFor(Transaction transaction) {
        return engine.evaluate(transaction).getDecision();
    }
}
