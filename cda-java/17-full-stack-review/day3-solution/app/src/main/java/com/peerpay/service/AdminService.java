package com.peerpay.service;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.AuditEvent;
import com.peerpay.dto.AuditView;
import com.peerpay.dto.PageResponse;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AuditRepository;
import com.peerpay.repository.UserRepository;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin actions that change or read evidence: freeze, unfreeze, audit view (FR-27, FR-29). An admin cannot touch
 * money or hashes from here (Architecture 6.2). Only USER accounts can be frozen; the database agrees
 * (CHECK ck_admin_not_frozen), but this code refuses first.
 */
@Service
public class AdminService {

    static final int PAGE_SIZE = 20;
    private static final int MAX_PAGE = 100_000;
    private static final Pattern HANDLE_SHAPE = Pattern.compile("^[A-Za-z0-9_]{1,20}$");

    private final UserRepository userRepository;
    private final AuditRepository auditRepository;
    private final AuditService auditService;

    public AdminService(UserRepository userRepository, AuditRepository auditRepository, AuditService auditService) {
        this.userRepository = userRepository;
        this.auditRepository = auditRepository;
        this.auditService = auditService;
    }

    /**
     * Freeze (true) or unfreeze (false) one user. Repeating the current state is a harmless no-op that is still
     * audited. The effect is immediate for money actions because they read the flag from the database (T36).
     */
    @Transactional
    public void setFrozen(long adminId, long targetUserId, boolean frozen) {
        if (!userRepository.setFrozen(targetUserId, frozen)) {
            // Zero rows: nobody has this id (404), or it is an admin, who can never be frozen (422).
            boolean exists = userRepository.findById(targetUserId).isPresent();
            throw exists
                    ? new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "TARGET_NOT_FREEZABLE", "That account can't be frozen.")
                    : new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found.");
        }
        String adminHandle = userRepository.findById(adminId).map(AppUser::handle).orElse(null);
        auditService.success(frozen ? AuditAction.FREEZE : AuditAction.UNFREEZE, adminId, adminHandle, "USER", targetUserId);
    }

    /** Audit log, newest first. Both filters are optional; an unknown action or a malformed handle is 400. */
    @Transactional(readOnly = true)
    public PageResponse<AuditView> auditPage(String action, String actorHandle, int page) {
        String actionFilter = blankToNull(action);
        if (actionFilter != null) {
            try {
                AuditAction.valueOf(actionFilter);
            } catch (IllegalArgumentException e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Check the filter values.");
            }
        }
        String actorFilter = blankToNull(actorHandle);
        if (actorFilter != null && !HANDLE_SHAPE.matcher(actorFilter).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Check the filter values.");
        }
        int safePage = Math.max(0, Math.min(page, MAX_PAGE));
        List<AuditEvent> rows = auditRepository.search(actionFilter, actorFilter, PAGE_SIZE + 1, (long) safePage * PAGE_SIZE);
        boolean hasNext = rows.size() > PAGE_SIZE;
        List<AuditView> items = rows.stream().limit(PAGE_SIZE).map(e -> new AuditView(
                e.id(), e.occurredAt(), e.actorHandle(), e.action().name(), e.targetType(), e.targetId(),
                e.outcome().name(), e.reasonCode())).toList();
        return new PageResponse<>(items, safePage, hasNext);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
