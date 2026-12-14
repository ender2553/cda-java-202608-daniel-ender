package com.peerpay.repository;

import com.peerpay.domain.LedgerTransaction;
import com.peerpay.domain.TxType;
import com.peerpay.dto.TransactionView;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * SQL for ledger_transaction. The app role has SELECT and INSERT only (3.4): a ledger row is never edited.
 * The feed queries are owner-scoped: they take the VIEWER's account id (from the token's user), so a row that
 * does not involve that account can never be returned (T23).
 */
@Repository
public class LedgerRepository {

    private static final RowMapper<LedgerTransaction> LEDGER_MAPPER = (rs, rowNum) -> new LedgerTransaction(
            rs.getLong("id"),
            TxType.valueOf(rs.getString("type")),
            rs.getObject("sender_account_id", Long.class),
            rs.getLong("recipient_account_id"),
            rs.getString("source_label"),
            rs.getBigDecimal("amount"),
            rs.getString("memo"),
            rs.getObject("request_id", Long.class),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private static final RowMapper<TransactionView> VIEW_MAPPER = (rs, rowNum) -> new TransactionView(
            rs.getLong("id"),
            rs.getString("type"),
            rs.getString("direction"),
            rs.getString("counterparty_handle"),
            rs.getString("source_label"),
            rs.getBigDecimal("amount"),
            rs.getString("memo"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant(),
            TransactionView.COMPLETED);

    /** One transaction as the viewer (:accountId) sees it; empty when the viewer is not part of it (T23). */
    private static final String VIEW_BY_ID_SQL = """
            SELECT t.id, t.type, t.source_label, t.amount, t.memo, t.created_at,
                   CASE WHEN t.sender_account_id = :accountId THEN 'OUT' ELSE 'IN' END AS direction,
                   CASE WHEN t.sender_account_id = :accountId THEN ru.handle ELSE su.handle END AS counterparty_handle
            FROM ledger_transaction t
            LEFT JOIN account sa ON sa.id = t.sender_account_id
            LEFT JOIN app_user su ON su.id = sa.user_id
            JOIN account ra ON ra.id = t.recipient_account_id
            JOIN app_user ru ON ru.id = ra.user_id
            WHERE t.id = :id AND (t.sender_account_id = :accountId OR t.recipient_account_id = :accountId)
            """;

    /** The viewer's own feed: only rows where the viewer's account is sender or recipient. */
    private static final String FEED_SQL = """
            SELECT t.id, t.type, t.source_label, t.amount, t.memo, t.created_at,
                   CASE WHEN t.sender_account_id = :accountId THEN 'OUT' ELSE 'IN' END AS direction,
                   CASE WHEN t.sender_account_id = :accountId THEN ru.handle ELSE su.handle END AS counterparty_handle
            FROM ledger_transaction t
            LEFT JOIN account sa ON sa.id = t.sender_account_id
            LEFT JOIN app_user su ON su.id = sa.user_id
            JOIN account ra ON ra.id = t.recipient_account_id
            JOIN app_user ru ON ru.id = ra.user_id
            WHERE t.sender_account_id = :accountId OR t.recipient_account_id = :accountId
            ORDER BY t.created_at DESC, t.id DESC
            LIMIT :limit OFFSET :offset
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public LedgerRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Appends one ledger row. The CHECK constraints (shape, range, not-self) are the last line of defence. */
    public LedgerTransaction insert(TxType type, Long senderAccountId, long recipientAccountId, String sourceLabel,
                                    BigDecimal amount, String memo, Long requestId) {
        String sql = """
                INSERT INTO ledger_transaction (type, sender_account_id, recipient_account_id, source_label,
                                                amount, memo, request_id)
                VALUES (:type, :senderAccountId, :recipientAccountId, :sourceLabel, :amount, :memo, :requestId)
                RETURNING id, type, sender_account_id, recipient_account_id, source_label, amount, memo,
                          request_id, created_at
                """;
        var params = new MapSqlParameterSource()
                .addValue("type", type.name())
                .addValue("senderAccountId", senderAccountId)
                .addValue("recipientAccountId", recipientAccountId)
                .addValue("sourceLabel", sourceLabel)
                .addValue("amount", amount)
                .addValue("memo", memo)
                .addValue("requestId", requestId);
        return jdbc.queryForObject(sql, params, LEDGER_MAPPER);
    }

    /** One transaction as the given account sees it, or empty when that account is not part of it (T23). */
    public Optional<TransactionView> findViewById(long transactionId, long viewerAccountId) {
        var params = new MapSqlParameterSource().addValue("id", transactionId).addValue("accountId", viewerAccountId);
        return jdbc.query(VIEW_BY_ID_SQL, params, VIEW_MAPPER).stream().findFirst();
    }

    /** The account's own feed, newest first. The caller asks for one extra row to learn whether a next page exists. */
    public List<TransactionView> findPageForAccount(long accountId, int limit, long offset) {
        var params = new MapSqlParameterSource()
                .addValue("accountId", accountId).addValue("limit", limit).addValue("offset", offset);
        return jdbc.query(FEED_SQL, params, VIEW_MAPPER);
    }

    /**
     * Top-ups of this account in the last rolling 24 hours. Called while the account row is locked, so two
     * simultaneous top-ups see each other's committed result (T28).
     */
    public BigDecimal sumTopupsLast24h(long accountId) {
        String sql = """
                SELECT COALESCE(SUM(amount), 0)
                FROM ledger_transaction
                WHERE recipient_account_id = :accountId AND type = 'TOPUP'
                  AND created_at > now() - interval '24 hours'
                """;
        return jdbc.queryForObject(sql, new MapSqlParameterSource("accountId", accountId), BigDecimal.class);
    }
}
