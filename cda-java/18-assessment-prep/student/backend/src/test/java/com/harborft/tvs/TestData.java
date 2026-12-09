package com.harborft.tvs;

import com.harborft.tvs.domain.PaymentMethod;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.persistence.Account;
import com.harborft.tvs.persistence.Merchant;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

/**
 * Shared fixtures for tests.
 */
public final class TestData {

    private TestData() {
    }

    public static Transaction validTransaction() {
        return new Transaction(
                UUID.randomUUID().toString(),
                "acct-001",
                new BigDecimal("100.00"),
                "USD",
                "merch-001",
                PaymentMethod.CARD,
                OffsetDateTime.parse("2026-01-01T12:00:00Z"),
                "invoice 12345"
        );
    }

    public static Account account() {
        return new Account("acct-001", new BigDecimal("10000.00"), true, false);
    }

    public static Account lowLimitAccount() {
        return new Account("acct-low", new BigDecimal("100.00"), true, false);
    }

    public static Account heldAccount() {
        return new Account("acct-hold", new BigDecimal("10000.00"), true, true);
    }

    public static Account closedAccount() {
        return new Account("acct-closed", new BigDecimal("10000.00"), false, false);
    }

    public static Merchant merchant() {
        return new Merchant("merch-001", Set.of("USD", "EUR", "GBP"));
    }
}
