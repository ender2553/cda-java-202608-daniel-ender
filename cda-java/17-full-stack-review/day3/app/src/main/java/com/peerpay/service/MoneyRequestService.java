package com.peerpay.service;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.MoneyRequest;
import com.peerpay.dto.MoneyRequestView;
import com.peerpay.dto.PageResponse;
import com.peerpay.error.ApiException;
import com.peerpay.repository.MoneyRequestRepository;
import com.peerpay.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Money requests: create, decline, cancel, list (FR-23 to FR-25). It never moves money: accepting goes through
 * TransferService, because that is a payment. Success audits are written inside the transaction; these actions
 * record no failure events (Architecture 4.5). Every id that arrives from the client is checked against the caller.
 */
@Service
public class MoneyRequestService {

    static final int PAGE_SIZE = 20;
    private static final int MAX_PAGE = 100_000;

    private final MoneyRequestRepository moneyRequestRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public MoneyRequestService(MoneyRequestRepository moneyRequestRepository, UserRepository userRepository,
                               AuditService auditService) {
        this.moneyRequestRepository = moneyRequestRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional
    public MoneyRequestView create(long actorId, String payerHandle, BigDecimal amount, String memo) {
        AppUser actor = userRepository.findById(actorId).orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication is required."));
        if (actor.frozen()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_FROZEN", "Your account is frozen. You can't move money.");
        }
        AppUser payer = userRepository.findUserByHandle(payerHandle).orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));
        if (payer.id() == actorId) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "SELF_TRANSFER", "You can't request money from yourself.");
        }
        if (payer.frozen()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "RECIPIENT_FROZEN", "That account can't be asked for money right now.");
        }
        MoneyRequest request = moneyRequestRepository.insert(actorId, payer.id(), amount.setScale(2, RoundingMode.UNNECESSARY), memo);
        auditService.success(AuditAction.REQUEST_CREATED, actorId, actor.handle(), "REQUEST", request.id());
        return view(request.id(), actorId);
    }

    /** Only the named payer can decline. Frozen users may still decline (UI-Spec 3.4). */
    @Transactional
    public MoneyRequestView decline(long actorId, long requestId) {
        if (!moneyRequestRepository.decline(requestId, actorId)) {
            // Zero rows: not yours / missing is 404, yours but already answered is 409.
            throw moneyRequestRepository.existsForPayer(requestId, actorId) ? notPending() : notFound();
        }
        auditService.success(AuditAction.REQUEST_DECLINED, actorId, handleOf(actorId), "REQUEST", requestId);
        return view(requestId, actorId);
    }

    /** Only the requester can cancel. */
    @Transactional
    public MoneyRequestView cancel(long actorId, long requestId) {
        if (!moneyRequestRepository.cancel(requestId, actorId)) {
            throw moneyRequestRepository.existsForRequester(requestId, actorId) ? notPending() : notFound();
        }
        auditService.success(AuditAction.REQUEST_CANCELLED, actorId, handleOf(actorId), "REQUEST", requestId);
        return view(requestId, actorId);
    }

    /** The caller's own requests. box is incoming, outgoing or all; anything else is 400. */
    @Transactional(readOnly = true)
    public PageResponse<MoneyRequestView> list(long actorId, String box, int page) {
        boolean incoming = "incoming".equals(box) || "all".equals(box);
        boolean outgoing = "outgoing".equals(box) || "all".equals(box);
        if (!incoming && !outgoing) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Choose incoming, outgoing or all.");
        }
        int safePage = Math.max(0, Math.min(page, MAX_PAGE));
        List<MoneyRequestView> rows = moneyRequestRepository.findPage(
                actorId, incoming, outgoing, PAGE_SIZE + 1, (long) safePage * PAGE_SIZE);
        boolean hasNext = rows.size() > PAGE_SIZE;
        return new PageResponse<>(rows.stream().limit(PAGE_SIZE).toList(), safePage, hasNext);
    }

    private MoneyRequestView view(long requestId, long viewerId) {
        return moneyRequestRepository.findViewById(requestId, viewerId).orElseThrow(MoneyRequestService::notFound);
    }

    private String handleOf(long userId) {
        return userRepository.findById(userId).map(AppUser::handle).orElse(null);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found.");
    }

    private static ApiException notPending() {
        return new ApiException(HttpStatus.CONFLICT, "REQUEST_NOT_PENDING", "This request was already answered or cancelled.");
    }
}
