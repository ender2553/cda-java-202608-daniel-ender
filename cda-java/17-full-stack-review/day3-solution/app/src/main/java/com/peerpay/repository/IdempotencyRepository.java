package com.peerpay.repository;

import com.peerpay.domain.IdempotencyRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL for idempotency_key. The app role may SELECT, INSERT and UPDATE (transaction_id) only. Keys are never deleted. */
@Repository
public class IdempotencyRepository {

    private static final RowMapper<IdempotencyRecord> RECORD_MAPPER = (rs, rowNum) -> new IdempotencyRecord(
            rs.getLong("user_id"),
            rs.getObject("idem_key", UUID.class),
            rs.getString("operation"),
            rs.getString("fingerprint"),
            rs.getObject("transaction_id", Long.class));

    private final NamedParameterJdbcTemplate jdbc;

    public IdempotencyRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Tries to take the key. True means "ours". False means the (user, key) row already exists. If another
     * transaction holds an uncommitted claim, this statement WAITS for it: when it commits we get false (replay),
     * when it rolls back we get true (Architecture 4.3).
     */
    public boolean tryInsert(long userId, UUID key, String operation, String fingerprint) {
        String sql = """
                INSERT INTO idempotency_key (user_id, idem_key, operation, fingerprint)
                VALUES (:userId, :key, :operation, :fingerprint)
                ON CONFLICT DO NOTHING
                RETURNING idem_key
                """;
        var params = new MapSqlParameterSource()
                .addValue("userId", userId).addValue("key", key)
                .addValue("operation", operation).addValue("fingerprint", fingerprint);
        List<UUID> inserted = jdbc.queryForList(sql, params, UUID.class);
        return !inserted.isEmpty();
    }

    /** The existing claim of this user for this key (the key is scoped by user_id, so nobody sees another user's). */
    public Optional<IdempotencyRecord> find(long userId, UUID key) {
        String sql = """
                SELECT user_id, idem_key, operation, fingerprint, transaction_id
                FROM idempotency_key
                WHERE user_id = :userId AND idem_key = :key
                """;
        var params = new MapSqlParameterSource().addValue("userId", userId).addValue("key", key);
        return jdbc.query(sql, params, RECORD_MAPPER).stream().findFirst();
    }

    /** Ties the claim to its ledger row, in the same transaction that wrote the row. */
    public void linkTransaction(long userId, UUID key, long transactionId) {
        String sql = """
                UPDATE idempotency_key SET transaction_id = :transactionId
                WHERE user_id = :userId AND idem_key = :key
                """;
        var params = new MapSqlParameterSource()
                .addValue("transactionId", transactionId).addValue("userId", userId).addValue("key", key);
        jdbc.update(sql, params);
    }
}
