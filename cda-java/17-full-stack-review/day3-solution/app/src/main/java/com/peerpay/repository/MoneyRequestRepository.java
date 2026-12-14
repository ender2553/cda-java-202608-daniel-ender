package com.peerpay.repository;

import com.peerpay.domain.MoneyRequest;
import com.peerpay.domain.RequestStatus;
import com.peerpay.dto.MoneyRequestView;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * SQL for money_request. The app role may INSERT and UPDATE (status, updated_at) only (3.4). Every query that
 * reaches one request names the acting user in its WHERE clause, so someone else's request is simply "not found" (T23, T35).
 */
@Repository
public class MoneyRequestRepository {

    private static final RowMapper<MoneyRequest> REQUEST_MAPPER = (rs, rowNum) -> new MoneyRequest(
            rs.getLong("id"),
            rs.getLong("requester_id"),
            rs.getLong("payer_id"),
            rs.getBigDecimal("amount"),
            rs.getString("memo"),
            RequestStatus.valueOf(rs.getString("status")),
            rs.getObject("created_at", OffsetDateTime.class).toInstant(),
            rs.getObject("updated_at", OffsetDateTime.class).toInstant());

    private static final RowMapper<MoneyRequestView> VIEW_MAPPER = (rs, rowNum) -> new MoneyRequestView(
            rs.getLong("id"),
            rs.getString("direction"),
            rs.getString("counterparty_handle"),
            rs.getBigDecimal("amount"),
            rs.getString("memo"),
            rs.getString("status"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final NamedParameterJdbcTemplate jdbc;

    public MoneyRequestRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** New request, always PENDING (the column default). The requester is the token's user. */
    public MoneyRequest insert(long requesterId, long payerId, BigDecimal amount, String memo) {
        String sql = """
                INSERT INTO money_request (requester_id, payer_id, amount, memo)
                VALUES (:requesterId, :payerId, :amount, :memo)
                RETURNING id, requester_id, payer_id, amount, memo, status, created_at, updated_at
                """;
        var params = new MapSqlParameterSource()
                .addValue("requesterId", requesterId).addValue("payerId", payerId)
                .addValue("amount", amount).addValue("memo", memo);
        return jdbc.queryForObject(sql, params, REQUEST_MAPPER);
    }

    /**
     * The request, locked, but only if the caller is its NAMED PAYER. The requester, a third user and a
     * missing id all give the same empty result, so accept cannot be used to probe other people's requests (T35).
     */
    public Optional<MoneyRequest> findForPayerForUpdate(long id, long payerId) {
        String sql = """
                SELECT id, requester_id, payer_id, amount, memo, status, created_at, updated_at
                FROM money_request
                WHERE id = :id AND payer_id = :payerId
                FOR UPDATE
                """;
        var params = new MapSqlParameterSource().addValue("id", id).addValue("payerId", payerId);
        return jdbc.query(sql, params, REQUEST_MAPPER).stream().findFirst();
    }

    /** PENDING to ACCEPTED, inside the accept transaction. The status guard makes a second change impossible. */
    public boolean markAccepted(long id, long payerId) {
        String sql = """
                UPDATE money_request SET status = 'ACCEPTED', updated_at = now()
                WHERE id = :id AND payer_id = :payerId AND status = 'PENDING'
                """;
        var params = new MapSqlParameterSource().addValue("id", id).addValue("payerId", payerId);
        return jdbc.update(sql, params) == 1;
    }

    /** Payer declines: one scoped statement. False means "not yours, missing, or no longer pending". */
    public boolean decline(long id, long payerId) {
        String sql = """
                UPDATE money_request SET status = 'DECLINED', updated_at = now()
                WHERE id = :id AND payer_id = :actorId AND status = 'PENDING'
                """;
        var params = new MapSqlParameterSource().addValue("id", id).addValue("actorId", payerId);
        return jdbc.update(sql, params) == 1;
    }

    /** Requester cancels: one scoped statement, same shape as decline. */
    public boolean cancel(long id, long requesterId) {
        String sql = """
                UPDATE money_request SET status = 'CANCELLED', updated_at = now()
                WHERE id = :id AND requester_id = :actorId AND status = 'PENDING'
                """;
        var params = new MapSqlParameterSource().addValue("id", id).addValue("actorId", requesterId);
        return jdbc.update(sql, params) == 1;
    }

    /** After a zero-row decline: does the caller own this request as payer (then it just is not pending)? */
    public boolean existsForPayer(long id, long payerId) {
        String sql = "SELECT count(*) FROM money_request WHERE id = :id AND payer_id = :actorId";
        var params = new MapSqlParameterSource().addValue("id", id).addValue("actorId", payerId);
        Integer count = jdbc.queryForObject(sql, params, Integer.class);
        return count != null && count > 0;
    }

    /** After a zero-row cancel: does the caller own this request as requester? */
    public boolean existsForRequester(long id, long requesterId) {
        String sql = "SELECT count(*) FROM money_request WHERE id = :id AND requester_id = :actorId";
        var params = new MapSqlParameterSource().addValue("id", id).addValue("actorId", requesterId);
        Integer count = jdbc.queryForObject(sql, params, Integer.class);
        return count != null && count > 0;
    }

    /** One request as the viewer sees it; empty when the viewer is neither requester nor payer. */
    public Optional<MoneyRequestView> findViewById(long id, long viewerId) {
        String sql = """
                SELECT r.id, r.amount, r.memo, r.status, r.created_at,
                       CASE WHEN r.payer_id = :userId THEN 'INCOMING' ELSE 'OUTGOING' END AS direction,
                       CASE WHEN r.payer_id = :userId THEN rq.handle ELSE py.handle END AS counterparty_handle
                FROM money_request r
                JOIN app_user rq ON rq.id = r.requester_id
                JOIN app_user py ON py.id = r.payer_id
                WHERE r.id = :id AND (r.payer_id = :userId OR r.requester_id = :userId)
                """;
        var params = new MapSqlParameterSource().addValue("id", id).addValue("userId", viewerId);
        return jdbc.query(sql, params, VIEW_MAPPER).stream().findFirst();
    }

    /** The user's own requests, newest first. Only rows where the user is requester or payer can match (T23). */
    public List<MoneyRequestView> findPage(long userId, boolean incoming, boolean outgoing, int limit, long offset) {
        String sql = """
                SELECT r.id, r.amount, r.memo, r.status, r.created_at,
                       CASE WHEN r.payer_id = :userId THEN 'INCOMING' ELSE 'OUTGOING' END AS direction,
                       CASE WHEN r.payer_id = :userId THEN rq.handle ELSE py.handle END AS counterparty_handle
                FROM money_request r
                JOIN app_user rq ON rq.id = r.requester_id
                JOIN app_user py ON py.id = r.payer_id
                WHERE (:incoming AND r.payer_id = :userId) OR (:outgoing AND r.requester_id = :userId)
                ORDER BY r.created_at DESC, r.id DESC
                LIMIT :limit OFFSET :offset
                """;
        var params = new MapSqlParameterSource()
                .addValue("userId", userId).addValue("incoming", incoming).addValue("outgoing", outgoing)
                .addValue("limit", limit).addValue("offset", offset);
        return jdbc.query(sql, params, VIEW_MAPPER);
    }
}
