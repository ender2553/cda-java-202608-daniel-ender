package com.harborft.tvs.persistence;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

/**
 * SECURITY: every query here is parameterized JPQL or a Spring Data derived query.
 * No method builds SQL by string concatenation, so a hostile transactionId/reference
 * value (e.g. {@code "'; DROP TABLE ..."}) is bound as a literal parameter and can
 * never alter query structure.
 */
public interface AuditDecisionRepository extends JpaRepository<AuditDecision, Long> {

    List<AuditDecision> findAllByOrderByEvaluatedAtAsc();

    // SECURITY: :transactionId is a bound parameter, not concatenated into the query string.
    @Query("SELECT COUNT(a) FROM AuditDecision a WHERE a.transactionId = :transactionId")
    long countByTransactionId(@Param("transactionId") String transactionId);

    // Used for the per-account velocity window. Parameterized.
    @Query("SELECT a FROM AuditDecision a WHERE a.evaluatedAt >= :since")
    List<AuditDecision> findEvaluatedSince(@Param("since") Instant since, Sort sort);
}
