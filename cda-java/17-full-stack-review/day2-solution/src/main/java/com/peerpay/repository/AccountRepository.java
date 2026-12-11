package com.peerpay.repository;

import com.peerpay.domain.Account;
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
}
