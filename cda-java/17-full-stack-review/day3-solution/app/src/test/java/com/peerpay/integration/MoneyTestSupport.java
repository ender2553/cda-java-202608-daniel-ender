package com.peerpay.integration;

import java.math.BigDecimal;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/** Creates users and accounts for the Day 3 integration tests (as the app role: it may INSERT both). Unique handles, no cleanup. */
final class MoneyTestSupport {

    private MoneyTestSupport() {
    }

    record TestUser(long id, String handle) {
    }

    static TestUser newUser(NamedParameterJdbcTemplate jdbc, String role) {
        String handle = TestData.uniqueHandle();
        Long id = jdbc.queryForObject("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role)
                VALUES (:h, 'Test', 'User', :e, :hash, :role)
                RETURNING id
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", TestData.BCRYPT_SHAPED_HASH).addValue("role", role), Long.class);
        if ("USER".equals(role)) {
            jdbc.update("INSERT INTO account (user_id) VALUES (:id)", new MapSqlParameterSource("id", id));
        }
        return new TestUser(id, handle);
    }

    static BigDecimal balanceOf(NamedParameterJdbcTemplate jdbc, long userId) {
        return jdbc.queryForObject("SELECT balance FROM account WHERE user_id = :id",
                new MapSqlParameterSource("id", userId), BigDecimal.class);
    }

    /** Balance as the ledger says it: credits minus debits for this user's account. Must equal the stored balance. */
    static BigDecimal ledgerBalanceOf(NamedParameterJdbcTemplate jdbc, long userId) {
        return jdbc.queryForObject("""
                SELECT COALESCE((SELECT SUM(t.amount) FROM ledger_transaction t JOIN account a ON a.id = t.recipient_account_id
                                 WHERE a.user_id = :id), 0)
                     - COALESCE((SELECT SUM(t.amount) FROM ledger_transaction t JOIN account a ON a.id = t.sender_account_id
                                 WHERE a.user_id = :id), 0)
                """, new MapSqlParameterSource("id", userId), BigDecimal.class);
    }
}
