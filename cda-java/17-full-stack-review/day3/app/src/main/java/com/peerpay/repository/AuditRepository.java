package com.peerpay.repository;

import com.peerpay.domain.AuditAction;
import com.peerpay.domain.AuditEvent;
import com.peerpay.domain.Outcome;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * SQL for audit_event. The app role may only INSERT and SELECT here (FR-02), so
 * there is deliberately no update or delete method, and the database would refuse one.
 */
@Repository
public class AuditRepository {

    private static final RowMapper<AuditEvent> AUDIT_MAPPER = (rs, rowNum) -> new AuditEvent(
            rs.getLong("id"),
            rs.getObject("occurred_at", OffsetDateTime.class).toInstant(),
            rs.getObject("actor_user_id", Long.class),
            rs.getString("actor_handle"),
            AuditAction.valueOf(rs.getString("action")),
            rs.getString("target_type"),
            rs.getObject("target_id", Long.class),
            Outcome.valueOf(rs.getString("outcome")),
            rs.getString("reason_code"),
            rs.getObject("correlation_id", UUID.class));

    private final NamedParameterJdbcTemplate jdbc;

    public AuditRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Appends one audit row. Typed arguments only: callers pass short codes, never a
     * request body, token or password (FR-28, T41).
     */
    public void insert(Long actorUserId, String actorHandle, AuditAction action, String targetType,
                       Long targetId, Outcome outcome, String reasonCode, UUID correlationId) {
        String sql = """
                INSERT INTO audit_event (actor_user_id, actor_handle, action, target_type, target_id,
                                         outcome, reason_code, correlation_id)
                VALUES (:actorUserId, :actorHandle, :action, :targetType, :targetId,
                        :outcome, :reasonCode, :correlationId)
                """;
        var params = new MapSqlParameterSource()
                .addValue("actorUserId", actorUserId)
                .addValue("actorHandle", actorHandle)
                .addValue("action", action.name())
                .addValue("targetType", targetType)
                .addValue("targetId", targetId)
                .addValue("outcome", outcome.name())
                .addValue("reasonCode", reasonCode)
                .addValue("correlationId", correlationId);
        jdbc.update(sql, params);
    }

    /** Reads back the rows written during one request. Used by tests and later by the admin audit view. */
    public List<AuditEvent> findByCorrelationId(UUID correlationId) {
        String sql = """
                SELECT id, occurred_at, actor_user_id, actor_handle, action, target_type, target_id,
                       outcome, reason_code, correlation_id
                FROM audit_event
                WHERE correlation_id = :correlationId
                ORDER BY id
                """;
        return jdbc.query(sql, new MapSqlParameterSource("correlationId", correlationId), AUDIT_MAPPER);
    }

    /**
     * Admin audit view (FR-29): optional exact action and optional exact actor handle (any case), newest first.
     * A null filter means "no filter" (the CAST tells PostgreSQL the type of a null parameter).
     */
    public List<AuditEvent> search(String action, String actorHandle, int limit, long offset) {
        String sql = """
                SELECT id, occurred_at, actor_user_id, actor_handle, action, target_type, target_id,
                       outcome, reason_code, correlation_id
                FROM audit_event
                WHERE (CAST(:action AS varchar) IS NULL OR action = CAST(:action AS varchar))
                  AND (CAST(:actor AS varchar) IS NULL OR lower(actor_handle) = lower(CAST(:actor AS varchar)))
                ORDER BY occurred_at DESC, id DESC
                LIMIT :limit OFFSET :offset
                """;
        var params = new MapSqlParameterSource()
                .addValue("action", action)
                .addValue("actor", actorHandle)
                .addValue("limit", limit)
                .addValue("offset", offset);
        return jdbc.query(sql, params, AUDIT_MAPPER);
    }
}
