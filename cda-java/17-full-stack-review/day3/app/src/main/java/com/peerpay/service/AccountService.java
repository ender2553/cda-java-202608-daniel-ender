package com.peerpay.service;

import com.peerpay.domain.Account;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.TransactionView;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.LedgerRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The caller's own money view (FR-15, FR-16). Every method takes the user id as an argument; it comes from the token. */
@Service
public class AccountService {

    static final int PAGE_SIZE = 20;
    private static final int MAX_PAGE = 100_000; // keeps page * size far from overflow

    private final AccountRepository accountRepository;
    private final LedgerRepository ledgerRepository;

    public AccountService(AccountRepository accountRepository, LedgerRepository ledgerRepository) {
        this.accountRepository = accountRepository;
        this.ledgerRepository = ledgerRepository;
    }

    /** The caller's own account. No account (an admin, or a bad id) is 404, never a hint about anyone else's (T23). */
    @Transactional(readOnly = true)
    public Account ownAccount(long userId) {
        return accountRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));
    }

    /**
     * The caller's own feed, newest first, 20 per page (FR-26). The account is found from the token's user id, and the
     * query only matches rows where that account is sender or recipient, so nobody else's rows can appear (T23).
     */
    @Transactional(readOnly = true)
    public PageResponse<TransactionView> ownTransactions(long userId, int page) {
        Account account = ownAccount(userId);
        int safePage = Math.max(0, Math.min(page, MAX_PAGE));
        List<TransactionView> rows = ledgerRepository.findPageForAccount(account.id(), PAGE_SIZE + 1, (long) safePage * PAGE_SIZE);
        boolean hasNext = rows.size() > PAGE_SIZE; // one extra row tells us whether a next page exists
        return new PageResponse<>(rows.stream().limit(PAGE_SIZE).toList(), safePage, hasNext);
    }
}
