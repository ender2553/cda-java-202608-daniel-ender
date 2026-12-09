package com.peerpay.repository;

import com.peerpay.domain.Account;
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
        // TODO D1-L02: AccountRepository.insertForUser
        throw new UnsupportedOperationException("TODO D1-L02");
    }
}
