package com.peerpay.repository;

import com.peerpay.domain.Account;
import com.peerpay.domain.LockedAccount;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL for account. Named parameters only (FR-04). */
@Repository
public class AccountRepository {

    private static final RowMapper<Account> ACCOUNT_MAPPER = (rs, rowNum) -> new Account(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getBigDecimal("balance"));

    private static final RowMapper<LockedAccount> LOCKED_MAPPER = (rs, rowNum) -> new LockedAccount(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getBigDecimal("balance"),
            rs.getBoolean("frozen"));

    private final NamedParameterJdbcTemplate jdbc;

    public AccountRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Creates the user's account with a zero balance. Called in the same transaction as the user insert. */
    public Account insertForUser(long userId) {
        String sql = """
                INSERT INTO account (user_id, balance)
                VALUES (:userId, 0.00)
                RETURNING id, user_id, balance
                """;
        return jdbc.queryForObject(sql, new MapSqlParameterSource("userId", userId), ACCOUNT_MAPPER);
    }

    /**
     * The caller's own account. The owner is in the WHERE clause, and the id that fills it comes from the
     * token (CurrentUser), never from the request, so there is no way to ask for someone else's (T23).
     */
    public Optional<Account> findByUserId(long userId) {
        String sql = """
                SELECT id, user_id, balance
                FROM account
                WHERE user_id = :userId
                """;
        return jdbc.query(sql, new MapSqlParameterSource("userId", userId), ACCOUNT_MAPPER).stream().findFirst();
    }

    /**
     * Locks BOTH accounts of a transfer in one statement, lowest id first, and reads the owners' frozen flags in
     * the same statement. In practice, with this plan shape, PostgreSQL locks rows in the order the ORDER BY returns them,
     * so two transfers going in opposite directions queue up behind each other instead of deadlocking (T30). The
     * order is not a documented guarantee: check the plan with EXPLAIN. The result is sorted by id.
     * FOR UPDATE OF a locks only the account rows, not the user rows.
     */
    public List<LockedAccount> lockPairForUpdate(long accountIdA, long accountIdB) {
        String sql = """
                SELECT a.id, a.user_id, a.balance, u.frozen
                FROM account a
                JOIN app_user u ON u.id = a.user_id
                WHERE a.id IN (:a, :b)
                ORDER BY a.id
                FOR UPDATE OF a
                """;
        var params = new MapSqlParameterSource().addValue("a", accountIdA).addValue("b", accountIdB);
        return jdbc.query(sql, params, LOCKED_MAPPER);
    }

    /** Locks one account (top-up) and reads its owner's frozen flag in the same statement. */
    public Optional<LockedAccount> lockForUpdate(long accountId) {
        String sql = """
                SELECT a.id, a.user_id, a.balance, u.frozen
                FROM account a
                JOIN app_user u ON u.id = a.user_id
                WHERE a.id = :id
                FOR UPDATE OF a
                """;
        return jdbc.query(sql, new MapSqlParameterSource("id", accountId), LOCKED_MAPPER).stream().findFirst();
    }

    /**
     * The ONLY place a balance changes (T27): add a signed amount. Callers hold the row lock. The CHECK
     * (balance >= 0) is the last line of defence if a caller ever skipped its own re-check.
     */
    public void adjustBalance(long accountId, BigDecimal delta) {
        String sql = """
                UPDATE account SET balance = balance + :delta
                WHERE id = :id
                """;
        jdbc.update(sql, new MapSqlParameterSource().addValue("delta", delta).addValue("id", accountId));
    }
}
