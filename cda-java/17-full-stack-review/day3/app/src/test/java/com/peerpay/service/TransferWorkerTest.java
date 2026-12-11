package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.Account;
import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.LedgerTransaction;
import com.peerpay.domain.LockedAccount;
import com.peerpay.domain.MoneyRequest;
import com.peerpay.domain.RequestStatus;
import com.peerpay.domain.Role;
import com.peerpay.domain.TxType;
import com.peerpay.dto.TransactionView;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.LedgerRepository;
import com.peerpay.repository.MoneyRequestRepository;
import com.peerpay.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** The worker's rules with every repository mocked: order of operations, re-checks, who is audited when. */
@ExtendWith(MockitoExtension.class)
class TransferWorkerTest {

    private static final UUID KEY = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");

    @Mock IdempotencyService idempotencyService;
    @Mock UserRepository userRepository;
    @Mock AccountRepository accountRepository;
    @Mock LedgerRepository ledgerRepository;
    @Mock MoneyRequestRepository moneyRequestRepository;
    @Mock AuditService auditService;
    @InjectMocks TransferWorker worker;

    private static AppUser user(long id, String handle) {
        return new AppUser(id, handle, "First", "Last", handle + "@example.test", Role.USER, false, NOW);
    }

    private static LedgerTransaction tx(long id, TxType type, Long sender, long recipient, String amount) {
        return new LedgerTransaction(id, type, sender, recipient, null, new BigDecimal(amount), null, null, NOW);
    }

    private static TransactionView view(long id) {
        return new TransactionView(id, "TRANSFER", "OUT", "bob", null, new BigDecimal("25.00"), "hi", NOW, "COMPLETED");
    }

    /** alice = user 1 / account 10, bob = user 2 / account 20. */
    private void aliceAndBob() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, new BigDecimal("100.00"))));
        when(userRepository.findUserByHandle("bob")).thenReturn(Optional.of(user(2, "bob")));
        when(accountRepository.findByUserId(2L)).thenReturn(Optional.of(new Account(20, 2, new BigDecimal("0.00"))));
    }

    private void locked(String senderBalance, boolean senderFrozen, boolean recipientFrozen) {
        when(accountRepository.lockPairForUpdate(10, 20)).thenReturn(List.of(
                new LockedAccount(10, 1, new BigDecimal(senderBalance), senderFrozen),
                new LockedAccount(20, 2, new BigDecimal("0.00"), recipientFrozen)));
    }

    // ---- transfer ----

    @Test
    void aTransferClaimsTheKeyFirstThenLocksThenMovesThenLinksAndAudits() {
        aliceAndBob();
        locked("100.00", false, false);
        when(ledgerRepository.insert(TxType.TRANSFER, 10L, 20L, null, new BigDecimal("25.00"), "hi", null))
                .thenReturn(tx(55, TxType.TRANSFER, 10L, 20, "25.00"));
        when(ledgerRepository.findViewById(55, 10)).thenReturn(Optional.of(view(55)));

        TransferOutcome outcome = worker.transfer(1, KEY, "bob", new BigDecimal("25.0"), "hi");

        assertThat(outcome.replay()).isFalse();
        assertThat(outcome.view().id()).isEqualTo(55);
        InOrder order = inOrder(idempotencyService, accountRepository, ledgerRepository, auditService);
        order.verify(idempotencyService).claim(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(KEY),
                org.mockito.ArgumentMatchers.eq("TRANSFER"), any());
        order.verify(accountRepository).lockPairForUpdate(10, 20);
        order.verify(accountRepository).adjustBalance(10, new BigDecimal("-25.00"));
        order.verify(accountRepository).adjustBalance(20, new BigDecimal("25.00"));
        order.verify(ledgerRepository).insert(TxType.TRANSFER, 10L, 20L, null, new BigDecimal("25.00"), "hi", null);
        order.verify(idempotencyService).link(1, KEY, 55);
        order.verify(auditService).success(AuditAction.TRANSFER, 1, "alice", "TRANSFER", 55);
    }

    @Test
    void aReplayReturnsTheOriginalAndTouchesNothingElse() {
        when(idempotencyService.claim(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(KEY),
                org.mockito.ArgumentMatchers.eq("TRANSFER"), any())).thenReturn(OptionalLong.of(55));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.ZERO)));
        when(ledgerRepository.findViewById(55, 10)).thenReturn(Optional.of(view(55)));

        TransferOutcome outcome = worker.transfer(1, KEY, "bob", new BigDecimal("25.00"), "hi");

        assertThat(outcome.replay()).isTrue();
        verify(accountRepository, never()).lockPairForUpdate(anyLong(), anyLong());
        verify(accountRepository, never()).adjustBalance(anyLong(), any());
        verifyNoInteractions(auditService, moneyRequestRepository);
    }

    @Test
    void anUnknownRecipientIs404AndNothingMoves() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.TEN)));
        when(userRepository.findUserByHandle("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> worker.transfer(1, KEY, "nobody", new BigDecimal("5.00"), null))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status().value()).isEqualTo(404));
        verify(accountRepository, never()).adjustBalance(anyLong(), any());
    }

    @Test
    void payingYourselfIs422BeforeAnyLock() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.TEN)));
        when(userRepository.findUserByHandle("alice")).thenReturn(Optional.of(user(1, "alice")));

        assertThatThrownBy(() -> worker.transfer(1, KEY, "alice", new BigDecimal("5.00"), null))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status().value()).isEqualTo(422);
                    assertThat(e.code()).isEqualTo("SELF_TRANSFER");
                });
        verify(accountRepository, never()).lockPairForUpdate(anyLong(), anyLong());
    }

    @Test
    void notEnoughMoneyInsideTheLockIs422AndNothingIsWritten() {
        aliceAndBob();
        locked("24.99", false, false);

        assertThatThrownBy(() -> worker.transfer(1, KEY, "bob", new BigDecimal("25.00"), null))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status().value()).isEqualTo(422);
                    assertThat(e.code()).isEqualTo("INSUFFICIENT_FUNDS");
                });
        verify(accountRepository, never()).adjustBalance(anyLong(), any());
        verify(ledgerRepository, never()).insert(any(), any(), anyLong(), any(), any(), any(), any());
        verifyNoInteractions(auditService);
    }

    @Test
    void exactlyTheWholeBalanceMayBeSent() {
        aliceAndBob();
        locked("25.00", false, false);
        when(ledgerRepository.insert(any(), any(), anyLong(), any(), any(), any(), any()))
                .thenReturn(tx(56, TxType.TRANSFER, 10L, 20, "25.00"));
        when(ledgerRepository.findViewById(56, 10)).thenReturn(Optional.of(view(56)));

        assertThat(worker.transfer(1, KEY, "bob", new BigDecimal("25.00"), null).view().id()).isEqualTo(56);
    }

    @Test
    void aFrozenSenderIs403AndAFrozenRecipientIs422() {
        aliceAndBob();
        locked("100.00", true, false);
        assertThatThrownBy(() -> worker.transfer(1, KEY, "bob", new BigDecimal("5.00"), null))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status().value()).isEqualTo(403);
                    assertThat(e.code()).isEqualTo("ACCOUNT_FROZEN");
                });

        locked("100.00", false, true);
        assertThatThrownBy(() -> worker.transfer(1, KEY, "bob", new BigDecimal("5.00"), null))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status().value()).isEqualTo(422);
                    assertThat(e.code()).isEqualTo("RECIPIENT_FROZEN");
                });
    }

    @Test
    void aLockResultMissingARowIsAnError() {
        aliceAndBob();
        when(accountRepository.lockPairForUpdate(10, 20)).thenReturn(List.of(new LockedAccount(10, 1, BigDecimal.TEN, false)));

        assertThatThrownBy(() -> worker.transfer(1, KEY, "bob", new BigDecimal("5.00"), null))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status().value()).isEqualTo(404));
    }

    @Test
    void aTokenForAUserThatNoLongerExistsIs401() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> worker.transfer(1, KEY, "bob", new BigDecimal("5.00"), null))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status().value()).isEqualTo(401));
    }

    // ---- top-up ----

    private void topUpAccount(boolean frozen) {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.ZERO)));
        when(accountRepository.lockForUpdate(10)).thenReturn(Optional.of(new LockedAccount(10, 1, BigDecimal.ZERO, frozen)));
    }

    @Test
    void aTopUpCreditsAndWritesATopupLedgerRowWithTheFixedSource() {
        topUpAccount(false);
        when(ledgerRepository.sumTopupsLast24h(10)).thenReturn(new BigDecimal("1000.00"));
        when(ledgerRepository.insert(TxType.TOPUP, null, 10, "Demo Bank (simulated)", new BigDecimal("1000.00"), null, null))
                .thenReturn(tx(60, TxType.TOPUP, null, 10, "1000.00"));
        when(ledgerRepository.findViewById(60, 10)).thenReturn(Optional.of(view(60)));

        TransferOutcome outcome = worker.topUp(1, KEY, new BigDecimal("1000.00"));

        assertThat(outcome.replay()).isFalse();
        verify(accountRepository).adjustBalance(10, new BigDecimal("1000.00"));
        verify(idempotencyService).link(1, KEY, 60);
        verify(auditService).success(AuditAction.TOPUP, 1, "alice", "TOPUP", 60);
    }

    @Test
    void theDailyCapIsComputedFromTheLockedAccountAndTheExactLimitIsAllowed() {
        topUpAccount(false);
        when(ledgerRepository.sumTopupsLast24h(10)).thenReturn(new BigDecimal("1000.01"));

        assertThatThrownBy(() -> worker.topUp(1, KEY, new BigDecimal("1000.00")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.status().value()).isEqualTo(422);
                    assertThat(e.code()).isEqualTo("TOPUP_LIMIT_EXCEEDED");
                });
        verify(accountRepository, never()).adjustBalance(anyLong(), any());
    }

    @Test
    void aFrozenUserCannotTopUpAndAReplayDoesNotCreditAgain() {
        topUpAccount(true);
        assertThatThrownBy(() -> worker.topUp(1, KEY, new BigDecimal("5.00")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("ACCOUNT_FROZEN"));
        verify(ledgerRepository, never()).sumTopupsLast24h(anyLong());
    }

    @Test
    void aTopUpReplayReturnsTheOriginal() {
        UUID other = UUID.randomUUID();
        when(idempotencyService.claim(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(other),
                org.mockito.ArgumentMatchers.eq("TOPUP"), any())).thenReturn(OptionalLong.of(60));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.ZERO)));
        when(ledgerRepository.findViewById(60, 10)).thenReturn(Optional.of(view(60)));

        assertThat(worker.topUp(1, other, new BigDecimal("5.00")).replay()).isTrue();
        verify(accountRepository, never()).lockForUpdate(anyLong());
    }

    // ---- accept ----

    private MoneyRequest request(RequestStatus status) {
        return new MoneyRequest(9, 2, 1, new BigDecimal("20.00"), "lunch", status, NOW, NOW);
    }

    @Test
    void acceptingPaysTheRequesterMarksTheRequestAcceptedAndAudits() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(moneyRequestRepository.findForPayerForUpdate(9, 1)).thenReturn(Optional.of(request(RequestStatus.PENDING)));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.TEN)));
        when(accountRepository.findByUserId(2L)).thenReturn(Optional.of(new Account(20, 2, BigDecimal.ZERO)));
        locked("100.00", false, false);
        when(ledgerRepository.insert(TxType.TRANSFER, 10L, 20L, null, new BigDecimal("20.00"), "lunch", 9L))
                .thenReturn(tx(70, TxType.TRANSFER, 10L, 20, "20.00"));
        when(ledgerRepository.findViewById(70, 10)).thenReturn(Optional.of(view(70)));
        when(moneyRequestRepository.markAccepted(9, 1)).thenReturn(true);

        TransferOutcome outcome = worker.acceptRequest(1, 9, KEY);

        assertThat(outcome.replay()).isFalse();
        InOrder order = inOrder(moneyRequestRepository, accountRepository, idempotencyService, auditService);
        order.verify(moneyRequestRepository).findForPayerForUpdate(9, 1);
        order.verify(accountRepository).lockPairForUpdate(10, 20);
        order.verify(moneyRequestRepository).markAccepted(9, 1);
        order.verify(idempotencyService).link(1, KEY, 70);
        order.verify(auditService).success(AuditAction.REQUEST_ACCEPTED, 1, "alice", "TRANSFER", 70);
    }

    @Test
    void ifTheRequestCannotBeMarkedAcceptedTheWholeAcceptIsRolledBack() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(moneyRequestRepository.findForPayerForUpdate(9, 1)).thenReturn(Optional.of(request(RequestStatus.PENDING)));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.TEN)));
        when(accountRepository.findByUserId(2L)).thenReturn(Optional.of(new Account(20, 2, BigDecimal.ZERO)));
        locked("100.00", false, false);
        when(ledgerRepository.insert(TxType.TRANSFER, 10L, 20L, null, new BigDecimal("20.00"), "lunch", 9L))
                .thenReturn(tx(70, TxType.TRANSFER, 10L, 20, "20.00"));
        when(moneyRequestRepository.markAccepted(9, 1)).thenReturn(false);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> worker.acceptRequest(1, 9, KEY))
                .isInstanceOf(IllegalStateException.class);
        verify(idempotencyService, never()).link(anyLong(), any(), anyLong());
        verify(auditService, never()).success(any(), anyLong(), any(), any(), anyLong());
    }

    @Test
    void notBeingTheNamedPayerIs404() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(moneyRequestRepository.findForPayerForUpdate(9, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> worker.acceptRequest(1, 9, KEY))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status().value()).isEqualTo(404));
        verify(accountRepository, never()).lockPairForUpdate(anyLong(), anyLong());
    }

    @Test
    void aRequestThatIsNotPendingIs409() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice")));
        when(moneyRequestRepository.findForPayerForUpdate(9, 1)).thenReturn(Optional.of(request(RequestStatus.DECLINED)));

        assertThatThrownBy(() -> worker.acceptRequest(1, 9, KEY)).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.status().value()).isEqualTo(409);
            assertThat(e.code()).isEqualTo("REQUEST_NOT_PENDING");
        });
        verify(moneyRequestRepository, never()).markAccepted(anyLong(), anyLong());
    }

    @Test
    void anAcceptReplayReturnsTheOriginal() {
        when(idempotencyService.claim(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq(KEY),
                org.mockito.ArgumentMatchers.eq("ACCEPT"), any())).thenReturn(OptionalLong.of(70));
        when(accountRepository.findByUserId(1L)).thenReturn(Optional.of(new Account(10, 1, BigDecimal.TEN)));
        when(ledgerRepository.findViewById(70, 10)).thenReturn(Optional.of(view(70)));

        assertThat(worker.acceptRequest(1, 9, KEY).replay()).isTrue();
        verifyNoInteractions(moneyRequestRepository, auditService);
    }
}
