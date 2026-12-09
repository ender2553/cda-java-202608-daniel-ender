package com.harborft.tvs.rules;

import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.persistence.Account;
import com.harborft.tvs.persistence.Merchant;

import java.util.Optional;

/**
 * Carries the transaction under evaluation plus the config resolved from persistence.
 * Config lookups are done once by the engine and shared with every rule so each rule
 * is a pure function of (transaction, context).
 *
 * <p>SECURITY: account/merchant are resolved server-side from the trusted datastore,
 * never from client-supplied values beyond the lookup key — the backend is the
 * authority on limits, hold status, and currency allow-lists.</p>
 */
public final class RuleContext {

    private final Transaction transaction;
    private final Account account;
    private final Merchant merchant;

    public RuleContext(Transaction transaction, Account account, Merchant merchant) {
        this.transaction = transaction;
        this.account = account;
        this.merchant = merchant;
    }

    public Transaction getTransaction() {
        return transaction;
    }

    public Optional<Account> getAccount() {
        return Optional.ofNullable(account);
    }

    public Optional<Merchant> getMerchant() {
        return Optional.ofNullable(merchant);
    }
}
