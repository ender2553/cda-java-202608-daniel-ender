package com.peerpay.controller;

import com.peerpay.domain.Account;
import com.peerpay.dto.AccountResponse;
import com.peerpay.dto.MeResponse;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.TransactionView;
import com.peerpay.security.CurrentUser;
import com.peerpay.service.AccountService;
import com.peerpay.service.UserQueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * "My own stuff". None of these methods takes an id from the request: the caller is always the
 * token's subject (CurrentUser), so there is no parameter an attacker could change to read
 * someone else's data (FR-15, T23).
 */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final CurrentUser currentUser;
    private final UserQueryService userQueryService;
    private final AccountService accountService;

    public MeController(CurrentUser currentUser, UserQueryService userQueryService, AccountService accountService) {
        this.currentUser = currentUser;
        this.userQueryService = userQueryService;
        this.accountService = accountService;
    }

    /** Either role may ask who they are (the front end uses it to pick the right page). */
    @GetMapping
    public MeResponse me() {
        return userQueryService.me(currentUser.id());
    }

    /** USER only (admins have no account): the URL rule and this annotation both say so. */
    @GetMapping("/account")
    @PreAuthorize("hasRole('USER')")
    public AccountResponse account() {
        Account account = accountService.ownAccount(currentUser.id());
        return new AccountResponse(account.balance());
    }

    /** The caller's own feed (FR-26). Same owner rule as the balance. */
    @GetMapping("/transactions")
    @PreAuthorize("hasRole('USER')")
    public PageResponse<TransactionView> transactions(@RequestParam(defaultValue = "0") int page) {
        return accountService.ownTransactions(currentUser.id(), page);
    }
}
