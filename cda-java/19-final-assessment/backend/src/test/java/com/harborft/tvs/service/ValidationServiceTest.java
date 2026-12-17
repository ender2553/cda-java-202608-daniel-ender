package com.harborft.tvs.service;

import com.harborft.tvs.domain.Decision;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.domain.ValidationResponse;
import com.harborft.tvs.persistence.AuditDecision;
import com.harborft.tvs.persistence.AuditDecisionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ValidationServiceTest {

    private ValidationEngine engine;
    private AuditDecisionRepository auditRepository;
    private Clock clock;
    private ValidationService service;

    private final Instant fixedTime =
            Instant.parse("2026-01-01T12:00:00Z");

    @BeforeEach
    void setUp() {
        engine = mock(ValidationEngine.class);
        auditRepository = mock(AuditDecisionRepository.class);

        clock = Clock.fixed(fixedTime, ZoneOffset.UTC);

        service = new ValidationService(
                engine,
                auditRepository,
                clock
        );
    }

    @Test
    void validatesAndAuditsAcceptedTransaction() {
        Transaction transaction = mock(Transaction.class);

        ValidationResponse response =
                ValidationResponse.accepted("txn-001");

        when(engine.evaluate(transaction)).thenReturn(response);

        ValidationResponse result = service.validate(transaction);

        assertThat(result.getDecision()).isEqualTo(Decision.ACCEPTED);
        assertThat(result.getTransactionId()).isEqualTo("txn-001");

        ArgumentCaptor<AuditDecision> captor =
                ArgumentCaptor.forClass(AuditDecision.class);

        verify(auditRepository).save(captor.capture());

        AuditDecision saved = captor.getValue();

        assertThat(saved.getTransactionId()).isEqualTo("txn-001");
        assertThat(saved.getDecision()).isEqualTo(Decision.ACCEPTED);
        assertThat(saved.getReasonCode()).isNull();
        assertThat(saved.getEvaluatedAt()).isEqualTo(fixedTime);
    }

    @Test
    void validatesAndAuditsRejectedTransaction() {
        Transaction transaction = mock(Transaction.class);

        ValidationResponse response = ValidationResponse.rejected(
                ReasonCode.AMOUNT_OVER_LIMIT,
                "txn-002"
        );

        when(engine.evaluate(transaction)).thenReturn(response);

        ValidationResponse result = service.validate(transaction);

        assertThat(result.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(result.getReasonCode())
                .isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);

        ArgumentCaptor<AuditDecision> captor =
                ArgumentCaptor.forClass(AuditDecision.class);

        verify(auditRepository).save(captor.capture());

        AuditDecision saved = captor.getValue();

        assertThat(saved.getTransactionId()).isEqualTo("txn-002");
        assertThat(saved.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(saved.getReasonCode())
                .isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);
        assertThat(saved.getEvaluatedAt()).isEqualTo(fixedTime);
    }

    @Test
    void usesInjectedClockForAuditTimestamp() {
        Transaction transaction = mock(Transaction.class);

        when(engine.evaluate(transaction))
                .thenReturn(ValidationResponse.accepted("txn-003"));

        service.validate(transaction);

        ArgumentCaptor<AuditDecision> captor =
                ArgumentCaptor.forClass(AuditDecision.class);

        verify(auditRepository).save(captor.capture());

        assertThat(captor.getValue().getEvaluatedAt())
                .isEqualTo(fixedTime);
    }

    @Test
    void returnsAuditDecisionsFromRepository() {
        AuditDecision first = new AuditDecision(
                "txn-001",
                Decision.ACCEPTED,
                null,
                fixedTime
        );

        AuditDecision second = new AuditDecision(
                "txn-002",
                Decision.REJECTED,
                ReasonCode.ACCOUNT_ON_HOLD,
                fixedTime.plusSeconds(10)
        );

        List<AuditDecision> expected = List.of(first, second);

        when(auditRepository.findAllByOrderByEvaluatedAtAsc())
                .thenReturn(expected);

        List<AuditDecision> result = service.getDecisions();

        assertThat(result).containsExactly(first, second);

        verify(auditRepository).findAllByOrderByEvaluatedAtAsc();
    }

    @Test
    void decisionForReturnsEngineDecisionWithoutSavingAudit() {
        Transaction transaction = mock(Transaction.class);

        when(engine.evaluate(transaction))
                .thenReturn(ValidationResponse.accepted("txn-004"));

        Decision result = service.decisionFor(transaction);

        assertThat(result).isEqualTo(Decision.ACCEPTED);

        verify(engine).evaluate(transaction);
        verify(auditRepository, never()).save(any(AuditDecision.class));
    }

    @Test
    void rejectedDecisionIsPersistedEvenWhenValidationFails() {
        Transaction transaction = mock(Transaction.class);

        when(engine.evaluate(transaction))
                .thenReturn(ValidationResponse.rejected(
                        ReasonCode.RISK_THRESHOLD,
                        "txn-005"
                ));

        service.validate(transaction);

        verify(auditRepository).save(any(AuditDecision.class));
    }
}
