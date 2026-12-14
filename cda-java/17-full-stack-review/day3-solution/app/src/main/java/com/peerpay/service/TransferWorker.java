package com.peerpay.service;

import com.peerpay.domain.Account;
import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.LedgerTransaction;
import com.peerpay.domain.LockedAccount;
import com.peerpay.domain.MoneyRequest;
import com.peerpay.domain.RequestStatus;
import com.peerpay.domain.TxType;
import com.peerpay.dto.TransactionView;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.LedgerRepository;
import com.peerpay.repository.MoneyRequestRepository;
import com.peerpay.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of every money action (Architecture 4.2): send, top-up and accept all run in ONE
 * transaction and share moveMoney. A separate bean from TransferService, so calls always pass through the
 * transaction proxy. LOCK ORDER, everywhere: the idempotency row, then the request row (accept only), then the
 * account rows ordered by id (T30). Any ApiException rolls back everything, including the key claim.
 */
@Service
public class TransferWorker {

    static final String TOPUP_SOURCE = "Demo Bank (simulated)";
    static final BigDecimal TOPUP_DAILY_CAP = new BigDecimal("2000.00");

    private final IdempotencyService idempotencyService;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final LedgerRepository ledgerRepository;
    private final MoneyRequestRepository moneyRequestRepository;
    private final AuditService auditService;

    public TransferWorker(IdempotencyService idempotencyService, UserRepository userRepository,
                          AccountRepository accountRepository, LedgerRepository ledgerRepository,
                          MoneyRequestRepository moneyRequestRepository, AuditService auditService) {
        this.idempotencyService = idempotencyService;
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.ledgerRepository = ledgerRepository;
        this.moneyRequestRepository = moneyRequestRepository;
        this.auditService = auditService;
    }

    /** Send money. The sender is the token's user; the recipient is found by handle (USER rows only). */
    @Transactional
    public TransferOutcome transfer(long actorId, UUID key, String recipientHandle, BigDecimal amount, String memo) {
        BigDecimal cents = amount.setScale(2, RoundingMode.UNNECESSARY);
        String fingerprint = IdempotencyService.fingerprint("TRANSFER", recipientHandle, cents, memo);
        OptionalLong replay = idempotencyService.claim(actorId, key, "TRANSFER", fingerprint); // first DB action
        if (replay.isPresent()) {
            return replayOf(actorId, replay.getAsLong());
        }
        AppUser actor = actor(actorId);
        Account senderAccount = accountOf(actorId);
        AppUser recipient = userRepository.findUserByHandle(recipientHandle).orElseThrow(TransferWorker::notFound);
        if (recipient.id() == actorId) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "SELF_TRANSFER", "You can't send money to yourself.");
        }
        Account recipientAccount = accountOf(recipient.id());
        LedgerTransaction tx = moveMoney(senderAccount.id(), recipientAccount.id(), cents, memo, null);
        idempotencyService.link(actorId, key, tx.id());
        auditService.success(AuditAction.TRANSFER, actorId, actor.handle(), "TRANSFER", tx.id());
        return new TransferOutcome(viewFor(tx.id(), senderAccount.id()), false);
    }

    /**
     * The shared core: lock, re-check INSIDE the lock, debit, credit, write the ledger row. The checks must come
     * after the lock: a check made before it could be true for two requests at once (the double-spend race, T29).
     */
    public LedgerTransaction moveMoney(long senderAccountId, long recipientAccountId, BigDecimal amount,
                                       String memo, Long requestId) {
        // Both rows in ONE statement, lowest id first, so opposite-direction transfers queue instead of deadlocking (T30).
        List<LockedAccount> locked = accountRepository.lockPairForUpdate(senderAccountId, recipientAccountId);
        LockedAccount sender = pick(locked, senderAccountId);
        LockedAccount recipient = pick(locked, recipientAccountId);
        // Re-check with the freshest data: frozen and balance come from the locked rows, not from the token (T36).
        if (sender.frozen()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_FROZEN", "Your account is frozen. You can't move money.");
        }
        if (recipient.frozen()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "RECIPIENT_FROZEN", "That account can't receive money right now.");
        }
        if (sender.balance().compareTo(amount) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS", "You don't have enough balance for this payment.");
        }
        accountRepository.adjustBalance(sender.id(), amount.negate());
        accountRepository.adjustBalance(recipient.id(), amount);
        return ledgerRepository.insert(TxType.TRANSFER, sender.id(), recipient.id(), null, amount, memo, requestId);
    }

    /** Add money from the one fake source. The 24-hour cap is computed UNDER the account lock (T28). */
    @Transactional
    public TransferOutcome topUp(long actorId, UUID key, BigDecimal amount) {
        BigDecimal cents = amount.setScale(2, RoundingMode.UNNECESSARY);
        String fingerprint = IdempotencyService.fingerprint("TOPUP", null, cents, null);
        OptionalLong replay = idempotencyService.claim(actorId, key, "TOPUP", fingerprint);
        if (replay.isPresent()) {
            return replayOf(actorId, replay.getAsLong());
        }
        AppUser actor = actor(actorId);
        Account account = accountOf(actorId);
        LockedAccount locked = accountRepository.lockForUpdate(account.id()).orElseThrow(TransferWorker::notFound);
        if (locked.frozen()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_FROZEN", "Your account is frozen. You can't move money.");
        }
        BigDecimal soFar = ledgerRepository.sumTopupsLast24h(account.id());
        if (soFar.add(cents).compareTo(TOPUP_DAILY_CAP) > 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "TOPUP_LIMIT_EXCEEDED",
                    "That would go over the daily limit for adding money.");
        }
        accountRepository.adjustBalance(account.id(), cents);
        LedgerTransaction tx = ledgerRepository.insert(TxType.TOPUP, null, account.id(), TOPUP_SOURCE, cents, null, null);
        idempotencyService.link(actorId, key, tx.id());
        auditService.success(AuditAction.TOPUP, actorId, actor.handle(), "TOPUP", tx.id());
        return new TransferOutcome(viewFor(tx.id(), account.id()), false);
    }

    /** The named payer accepts a request: the same move as a send, plus the request's state change. */
    @Transactional
    public TransferOutcome acceptRequest(long actorId, long requestId, UUID key) {
        String fingerprint = IdempotencyService.fingerprint("ACCEPT", String.valueOf(requestId), null, null);
        OptionalLong replay = idempotencyService.claim(actorId, key, "ACCEPT", fingerprint);
        if (replay.isPresent()) {
            return replayOf(actorId, replay.getAsLong());
        }
        AppUser actor = actor(actorId);
        // Scoped to the named payer and locked: the requester, a third user and a missing id are all "not found" (T35).
        MoneyRequest request = moneyRequestRepository.findForPayerForUpdate(requestId, actorId)
                .orElseThrow(TransferWorker::notFound);
        if (request.status() != RequestStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_NOT_PENDING", "This request was already answered or cancelled.");
        }
        Account payerAccount = accountOf(actorId);
        Account requesterAccount = accountOf(request.requesterId());
        LedgerTransaction tx = moveMoney(payerAccount.id(), requesterAccount.id(), request.amount(), request.memo(), request.id());
        if (!moneyRequestRepository.markAccepted(request.id(), actorId)) {
            throw new IllegalStateException("request " + request.id() + " was not PENDING for its payer after the row lock"); // rolls back the whole accept
        }
        idempotencyService.link(actorId, key, tx.id());
        auditService.success(AuditAction.REQUEST_ACCEPTED, actorId, actor.handle(), "TRANSFER", tx.id());
        return new TransferOutcome(viewFor(tx.id(), payerAccount.id()), false);
    }

    // ---- small helpers ----

    private static LockedAccount pick(List<LockedAccount> locked, long accountId) {
        return locked.stream().filter(a -> a.id() == accountId).findFirst()
                .orElseThrow(TransferWorker::notFound);
    }

    private AppUser actor(long actorId) {
        return userRepository.findById(actorId).orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication is required."));
    }

    private Account accountOf(long userId) {
        return accountRepository.findByUserId(userId).orElseThrow(TransferWorker::notFound);
    }

    private TransactionView viewFor(long transactionId, long viewerAccountId) {
        return ledgerRepository.findViewById(transactionId, viewerAccountId).orElseThrow(TransferWorker::notFound);
    }

    /** A replay: the original ledger row, rebuilt for the same viewer. No money moves, no new audit event. */
    private TransferOutcome replayOf(long actorId, long transactionId) {
        return new TransferOutcome(viewFor(transactionId, accountOf(actorId).id()), true);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found.");
    }
}
