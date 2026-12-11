package com.peerpay.service;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.error.ApiException;
import com.peerpay.repository.UserRepository;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;

/**
 * Entry point for send, top-up and accept. NOT transactional: it calls the worker, and when the worker's
 * transaction has rolled back it records the failure afterwards. A failed action rolls back its own work,
 * so the failure is audited after the rollback (Architecture 4.5).
 */
@Service
public class TransferService {

    private final TransferWorker worker;
    private final AuditService auditService;
    private final UserRepository userRepository;

    public TransferService(TransferWorker worker, AuditService auditService, UserRepository userRepository) {
        this.worker = worker;
        this.auditService = auditService;
        this.userRepository = userRepository;
    }

    public TransferOutcome transfer(long actorId, UUID key, String recipientHandle, BigDecimal amount, String memo) {
        return audited(AuditAction.TRANSFER, actorId, () -> worker.transfer(actorId, key, recipientHandle, amount, memo));
    }

    public TransferOutcome topUp(long actorId, UUID key, BigDecimal amount) {
        return audited(AuditAction.TOPUP, actorId, () -> worker.topUp(actorId, key, amount));
    }

    public TransferOutcome acceptRequest(long actorId, long requestId, UUID key) {
        return audited(AuditAction.REQUEST_ACCEPTED, actorId, () -> worker.acceptRequest(actorId, requestId, key));
    }

    /**
     * Runs one worker call. If it throws a domain error, the worker's transaction is already rolled back (balances,
     * ledger and the key claim are gone), so the failure row is written now, on its own, and the error goes on to
     * ApiExceptionHandler. Only the short reason code is stored, never request text.
     */
    private <T> T audited(AuditAction action, long actorId, Supplier<T> call) {
        try {
            return call.get();
        } catch (ApiException e) {
            String handle = userRepository.findById(actorId).map(AppUser::handle).orElse(null);
            auditService.failure(action, actorId, handle, e.code());
            throw e;
        }
    }
}
