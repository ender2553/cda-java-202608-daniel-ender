package com.harborft.tvs.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Account configuration used by validation rules. Seeded for tests/dev.
 * Mutable config entity (admin-managed) — distinct from the immutable audit record.
 */
@Entity
@Table(name = "account")
public class Account {

    @Id
    @Column(name = "account_id", nullable = false, length = 64)
    private String accountId;

    @Column(name = "per_transaction_limit", nullable = false, precision = 17, scale = 2)
    private BigDecimal perTransactionLimit;

    /** Active and not on hold. Either false means the account cannot transact. */
    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "on_hold", nullable = false)
    private boolean onHold;

    protected Account() {
    }

    public Account(String accountId, BigDecimal perTransactionLimit, boolean active, boolean onHold) {
        this.accountId = accountId;
        this.perTransactionLimit = perTransactionLimit;
        this.active = active;
        this.onHold = onHold;
    }

    public String getAccountId() {
        return accountId;
    }

    public BigDecimal getPerTransactionLimit() {
        return perTransactionLimit;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isOnHold() {
        return onHold;
    }
}
