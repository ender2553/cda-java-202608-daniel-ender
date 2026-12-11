package com.peerpay.service;

import com.peerpay.domain.Account;
import com.peerpay.dto.PageResponse;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AccountRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The caller's own money view (FR-15, FR-16). Every method takes the user id as an argument; it comes from the token. */
@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    /** The caller's own account. No account (an admin, or a bad id) is 404, never a hint about anyone else's (T23). */
    @Transactional(readOnly = true)
    public Account ownAccount(long userId) {
        return accountRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));
    }

    /** Own transaction list. Empty until Day 3 creates the ledger (FR-16); Day 3 replaces Object with TransactionView. */
    @Transactional(readOnly = true)
    public PageResponse<Object> ownTransactions(long userId, int page) {
        return new PageResponse<>(List.of(), Math.max(0, page), false);
    }
}
