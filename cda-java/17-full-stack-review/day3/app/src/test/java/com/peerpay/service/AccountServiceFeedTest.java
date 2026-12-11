package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.peerpay.domain.Account;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.TransactionView;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.LedgerRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** The feed is scoped to the caller's own account (T23): the account id comes from the token's user id. */
@ExtendWith(MockitoExtension.class)
class AccountServiceFeedTest {

    @Mock AccountRepository accountRepository;
    @Mock LedgerRepository ledgerRepository;
    @InjectMocks AccountService service;

    private static TransactionView row(long id) {
        return new TransactionView(id, "TOPUP", "IN", null, "Demo Bank (simulated)", new BigDecimal("5.00"), null, Instant.EPOCH, "COMPLETED");
    }

    @Test
    void theFeedAsksForTheCallersAccountOnlyWithOneExtraRowAndTrimsIt() {
        when(accountRepository.findByUserId(7)).thenReturn(Optional.of(new Account(3, 7, BigDecimal.ZERO)));
        List<TransactionView> rows = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            rows.add(row(i));
        }
        when(ledgerRepository.findPageForAccount(3, 21, 40)).thenReturn(rows);

        PageResponse<TransactionView> page = service.ownTransactions(7, 2);

        assertThat(page.items()).hasSize(20);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.page()).isEqualTo(2);
    }

    @Test
    void theFeedPageIsClampedAndAShortPageHasNoNext() {
        when(accountRepository.findByUserId(7)).thenReturn(Optional.of(new Account(3, 7, BigDecimal.ZERO)));
        when(ledgerRepository.findPageForAccount(3, 21, 0)).thenReturn(List.of(row(1)));

        PageResponse<TransactionView> page = service.ownTransactions(7, -3);

        assertThat(page.page()).isZero();
        assertThat(page.hasNext()).isFalse();
        assertThat(page.items()).hasSize(1);
    }

    @Test
    void aUserWithoutAnAccountGets404AndNoLedgerQuery() {
        when(accountRepository.findByUserId(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ownTransactions(1, 0)).isInstanceOf(ApiException.class);
        verify(ledgerRepository, never()).findPageForAccount(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyLong());
    }
}
