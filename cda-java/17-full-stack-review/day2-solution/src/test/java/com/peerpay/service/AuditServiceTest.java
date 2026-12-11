package com.peerpay.service;

import static org.mockito.Mockito.verify;

import com.peerpay.domain.AuditAction;
import com.peerpay.domain.Outcome;
import com.peerpay.repository.AuditRepository;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock AuditRepository auditRepository;

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void successRecordsActorTargetAndNoReasonCode() {
        new AuditService(auditRepository).success(AuditAction.REGISTER, 7, "alice_01", "USER", 7);

        verify(auditRepository).insert(7L, "alice_01", AuditAction.REGISTER, "USER", 7L, Outcome.SUCCESS, null, null);
    }

    @Test
    void failureRecordsTheHandleAndAShortReasonCodeButNoActorId() {
        new AuditService(auditRepository).failure(AuditAction.REGISTER, "alice_01", "DUPLICATE");

        verify(auditRepository).insert(null, "alice_01", AuditAction.REGISTER, null, null, Outcome.FAILURE, "DUPLICATE", null);
    }

    @Test
    void theCurrentRequestsCorrelationIdIsStoredWithTheEvent() {
        UUID id = UUID.randomUUID();
        MDC.put("correlationId", id.toString());

        new AuditService(auditRepository).failure(AuditAction.REGISTER, "alice_01", "DUPLICATE");

        verify(auditRepository).insert(null, "alice_01", AuditAction.REGISTER, null, null, Outcome.FAILURE, "DUPLICATE", id);
    }

    @Test
    void aFailureByAKnownUserRecordsTheUserIdFromOurOwnLookup() {
        new AuditService(auditRepository).failure(AuditAction.LOGIN_FAILURE, 7, "alice_01", "BAD_PASSWORD");

        verify(auditRepository).insert(7L, "alice_01", AuditAction.LOGIN_FAILURE, null, null, Outcome.FAILURE, "BAD_PASSWORD", null);
    }
}
