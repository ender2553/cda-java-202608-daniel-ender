package com.peerpay.service;

import com.peerpay.domain.AuditAction;
import com.peerpay.domain.Outcome;
import com.peerpay.error.CorrelationIdFilter;
import com.peerpay.repository.AuditRepository;
import org.springframework.stereotype.Service;

/**
 * Writes audit events (FR-28). No propagation tricks: each call joins the caller's
 * transaction if there is one, otherwise it commits on its own.
 *   success -> called inside the business transaction, so it commits or rolls back with the action.
 *   failure -> called after the rollback, by the non-transactional entry service.
 */
@Service
public class AuditService {

    private final AuditRepository auditRepository;

    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    public void success(AuditAction action, long actorUserId, String actorHandle, String targetType, long targetId) {
        auditRepository.insert(actorUserId, actorHandle, action, targetType, targetId,
                Outcome.SUCCESS, null, CorrelationIdFilter.currentId());
    }

    /** Only a short reason code is stored, never client text (a failed attempt has no trusted actor id). */
    public void failure(AuditAction action, String actorHandle, String reasonCode) {
        auditRepository.insert(null, actorHandle, action, null, null,
                Outcome.FAILURE, reasonCode, CorrelationIdFilter.currentId());
    }

    /**
     * Failure by a user we found ourselves (a wrong password for a real handle). The id comes from our own
     * lookup, not from the client, so it is safe to record. Still a short reason code only.
     */
    public void failure(AuditAction action, long actorUserId, String actorHandle, String reasonCode) {
        auditRepository.insert(actorUserId, actorHandle, action, null, null,
                Outcome.FAILURE, reasonCode, CorrelationIdFilter.currentId());
    }
}
