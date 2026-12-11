package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.Account;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.LedgerRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock AccountRepository accountRepository;
    @Mock LedgerRepository ledgerRepository;
    @InjectMocks AccountService service;

    @Test
    void theAccountIsLookedUpByTheGivenUserIdOnly() {
        Account account = new Account(3, 7, new BigDecimal("0.00"));
        when(accountRepository.findByUserId(7)).thenReturn(Optional.of(account));

        assertThat(service.ownAccount(7)).isSameAs(account);

        verify(accountRepository).findByUserId(7);
        verifyNoMoreInteractions(accountRepository);
    }

    @Test
    void noAccountIs404WithTheSameTextWhateverTheReason() {
        when(accountRepository.findByUserId(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ownAccount(1)).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.status().value()).isEqualTo(404);
            assertThat(e.code()).isEqualTo("NOT_FOUND");
            assertThat(e.getMessage()).isEqualTo("Not found.");
        });
    }
}
