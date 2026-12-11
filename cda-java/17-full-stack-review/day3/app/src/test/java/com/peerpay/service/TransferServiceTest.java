package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.Role;
import com.peerpay.dto.TransactionView;
import com.peerpay.error.ApiException;
import com.peerpay.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/** The entry service writes the failure audit AFTER the worker's transaction rolled back (Architecture 4.5). */
@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    private static final UUID KEY = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final TransferOutcome OK = new TransferOutcome(
            new TransactionView(1, "TRANSFER", "OUT", "bob", null, new BigDecimal("5.00"), null, Instant.EPOCH, "COMPLETED"), false);

    @Mock TransferWorker worker;
    @Mock AuditService auditService;
    @Mock UserRepository userRepository;
    @InjectMocks TransferService service;

    private void actor() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(
                new AppUser(1, "alice", "A", "B", "a@example.test", Role.USER, false, Instant.EPOCH)));
    }

    @Test
    void aSuccessIsReturnedAndNoFailureIsAudited() {
        when(worker.transfer(1, KEY, "bob", new BigDecimal("5.00"), null)).thenReturn(OK);

        assertThat(service.transfer(1, KEY, "bob", new BigDecimal("5.00"), null)).isSameAs(OK);
        verifyNoInteractions(auditService, userRepository);
    }

    @Test
    void aDomainFailureIsAuditedWithTheReasonCodeThenRethrown() {
        actor();
        ApiException failure = new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS", "x");
        when(worker.transfer(1, KEY, "bob", new BigDecimal("5.00"), "memo text")).thenThrow(failure);

        assertThatThrownBy(() -> service.transfer(1, KEY, "bob", new BigDecimal("5.00"), "memo text")).isSameAs(failure);

        verify(auditService).failure(AuditAction.TRANSFER, 1, "alice", "INSUFFICIENT_FUNDS");
    }

    @Test
    void topUpAndAcceptAreAuditedWithTheirOwnActions() {
        actor();
        ApiException frozen = new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_FROZEN", "x");
        when(worker.topUp(1, KEY, new BigDecimal("5.00"))).thenThrow(frozen);
        when(worker.acceptRequest(1, 9, KEY)).thenThrow(frozen);

        assertThatThrownBy(() -> service.topUp(1, KEY, new BigDecimal("5.00"))).isSameAs(frozen);
        assertThatThrownBy(() -> service.acceptRequest(1, 9, KEY)).isSameAs(frozen);

        verify(auditService).failure(AuditAction.TOPUP, 1, "alice", "ACCOUNT_FROZEN");
        verify(auditService).failure(AuditAction.REQUEST_ACCEPTED, 1, "alice", "ACCOUNT_FROZEN");
    }

    @Test
    void anUnexpectedErrorIsNotAuditedAsADomainFailure() {
        when(worker.topUp(1, KEY, new BigDecimal("5.00"))).thenThrow(new IllegalStateException("bug"));

        assertThatThrownBy(() -> service.topUp(1, KEY, new BigDecimal("5.00"))).isInstanceOf(IllegalStateException.class);
        verify(auditService, org.mockito.Mockito.never()).failure(any(), org.mockito.ArgumentMatchers.anyLong(), any(), any());
    }

    @Test
    void aFailureForAMissingActorIsStillAuditedWithANullHandle() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        ApiException failure = new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "x");
        when(worker.transfer(1, KEY, "bob", new BigDecimal("5.00"), null)).thenThrow(failure);

        assertThatThrownBy(() -> service.transfer(1, KEY, "bob", new BigDecimal("5.00"), null)).isSameAs(failure);
        verify(auditService).failure(AuditAction.TRANSFER, 1, null, "NOT_FOUND");
    }
}
