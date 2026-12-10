package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.peerpay.domain.AuditAction;
import com.peerpay.domain.AuditEvent;
import com.peerpay.domain.Outcome;
import com.peerpay.repository.AuditRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * The app connects as peerpay_app, the least-privilege role (FR-02, NFR-01).
 * Every "permission denied" here is the database doing its job: a compromised or buggy
 * app still cannot tamper with the log, promote a user, edit the ledger, or change the schema.
 *
 * The database is built once with the FINAL grants for all three days (02-grants.sql), so these
 * tests describe those final grants. "WHERE false" statements change no row, but PostgreSQL still
 * checks the column privileges first, so they prove what is allowed without touching data.
 */
@SpringBootTest
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class LeastPrivilegeIntegrationTest {

    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired AuditRepository auditRepository;

    private void assertDenied(String sql, String expectedText) {
        assertThatThrownBy(() -> jdbc.update(sql, new MapSqlParameterSource()))
                .isInstanceOf(DataAccessException.class).rootCause().hasMessageContaining(expectedText);
    }

    private void assertSelectDenied(String sql) {
        assertThatThrownBy(() -> jdbc.queryForList(sql, new MapSqlParameterSource()))
                .isInstanceOf(DataAccessException.class).rootCause().hasMessageContaining("permission denied");
    }

    @Test
    void auditLogIsAppendOnlyUpdateAndDeleteAreDenied() {
        UUID correlationId = UUID.randomUUID();
        auditRepository.insert(null, "someone", AuditAction.REGISTER, null, null, Outcome.FAILURE, "TEST", correlationId);

        assertDenied("UPDATE audit_event SET outcome = 'SUCCESS'", "permission denied");
        assertDenied("UPDATE audit_event SET actor_handle = 'forged' WHERE false", "permission denied");
        assertDenied("DELETE FROM audit_event", "permission denied");
        assertDenied("TRUNCATE audit_event", "permission denied");
        assertThat(auditRepository.findByCorrelationId(correlationId)).hasSize(1);
    }

    @Test
    void theAppRoleCannotPromoteAUserOrDeleteUsersAndAccounts() {
        assertDenied("UPDATE app_user SET role = 'ADMIN'", "permission denied");
        assertDenied("UPDATE app_user SET password_hash = 'x'", "permission denied");
        assertDenied("DELETE FROM app_user", "permission denied");
        assertDenied("DELETE FROM account", "permission denied");
        // Only the balance of an account may ever change (Day 3 ledger code), never whose account it is.
        assertDenied("UPDATE account SET user_id = 1 WHERE false", "permission denied");
    }

    @Test
    void theAppRoleCannotEditTheLedgerRequestsOrIdempotencyKeysBeyondTheirStateColumns() {
        assertDenied("UPDATE ledger_transaction SET amount = 1000", "permission denied");
        assertDenied("DELETE FROM ledger_transaction", "permission denied");
        assertDenied("TRUNCATE ledger_transaction", "permission denied");
        assertDenied("UPDATE money_request SET amount = 1.00 WHERE false", "permission denied");
        assertDenied("UPDATE money_request SET payer_id = 1 WHERE false", "permission denied");
        assertDenied("DELETE FROM money_request", "permission denied");
        assertDenied("UPDATE idempotency_key SET fingerprint = 'x' WHERE false", "permission denied");
        assertDenied("DELETE FROM idempotency_key", "permission denied");
        // The columns Day 3 does change are allowed (no row matches, so no data changes).
        assertThat(jdbc.update("UPDATE account SET balance = balance WHERE false", new MapSqlParameterSource())).isZero();
        assertThat(jdbc.update("UPDATE money_request SET status = status, updated_at = now() WHERE false",
                new MapSqlParameterSource())).isZero();
        assertThat(jdbc.update("UPDATE idempotency_key SET transaction_id = transaction_id WHERE false",
                new MapSqlParameterSource())).isZero();
    }

    @Test
    void theAppRoleCannotChangeTheSchema() {
        assertDenied("DROP TABLE app_user", "must be owner");
        assertDenied("DROP TABLE audit_event", "must be owner");
        assertDenied("ALTER TABLE app_user ADD COLUMN evil text", "must be owner");
        assertDenied("CREATE TABLE evil (id int)", "permission denied");
    }

    @Test
    void insertsWorkWithoutAnySequenceGrantBecauseIdentityColumnsNeedNone() {
        UUID correlationId = UUID.randomUUID();

        auditRepository.insert(null, "someone", AuditAction.LOGIN_FAILURE, null, null, Outcome.FAILURE, "TEST", correlationId);

        AuditEvent saved = auditRepository.findByCorrelationId(correlationId).get(0);
        assertThat(saved.id()).isPositive();
        assertThat(saved.occurredAt()).isNotNull();
        assertThat(saved.action()).isEqualTo(AuditAction.LOGIN_FAILURE);
        assertThat(saved.outcome()).isEqualTo(Outcome.FAILURE);
        assertThat(saved.reasonCode()).isEqualTo("TEST");
        assertThat(saved.actorUserId()).isNull();
    }

    @Test
    void theAppRoleCanReadTheHashFromDay1BecauseLoginComparesItButStillCannotWriteIt() {
        // The final grants (02-grants.sql) include SELECT (password_hash, failed_login_count, locked_until): login needs them.
        assertThat(jdbc.queryForList("SELECT password_hash FROM app_user LIMIT 1", new MapSqlParameterSource())).isNotNull();
        // SELECT * would include last_failed_at, which the app can write but not read (nothing needs it): denied.
        assertSelectDenied("SELECT * FROM app_user LIMIT 1");
        assertSelectDenied("SELECT last_failed_at FROM app_user LIMIT 1");
        assertThat(jdbc.queryForList("SELECT failed_login_count, locked_until FROM app_user LIMIT 1", new MapSqlParameterSource())).isNotNull();
        assertDenied("UPDATE app_user SET password_hash = 'x'", "permission denied");
        assertDenied("UPDATE app_user SET password_hash = 'x' WHERE false", "permission denied"); // checked even when no row matches
    }

    @Test
    void onlyTheLockoutColumnsAndFrozenOfAppUserCanBeUpdated() {
        // WHERE false: no row changes, but PostgreSQL still checks the column privileges first.
        for (String column : new String[] {"failed_login_count = 0", "locked_until = NULL", "last_failed_at = now()", "frozen = false"}) {
            assertThat(jdbc.update("UPDATE app_user SET " + column + " WHERE false", new MapSqlParameterSource())).isZero();
        }
        for (String column : new String[] {"role = 'ADMIN'", "handle = 'x'", "email = 'x@y.z'",
                "created_at = now()", "first_name = 'x'", "last_name = 'x'", "password_hash = 'x'"}) {
            assertDenied("UPDATE app_user SET " + column + " WHERE false", "permission denied");
        }
    }

    @Test
    void theLockoutCounterCheckRefusesFiveOrNegative() {
        String handle = TestData.uniqueHandle();
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash)
                VALUES (:h, 'Test', 'User', :e, :hash)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", TestData.BCRYPT_SHAPED_HASH));

        for (int bad : new int[] {5, -1, 100}) {
            assertThatThrownBy(() -> jdbc.update("UPDATE app_user SET failed_login_count = :n WHERE handle = :h",
                    new MapSqlParameterSource().addValue("n", bad).addValue("h", handle)))
                    .hasMessageContaining("ck_user_failed_login_range");
        }
        assertThat(jdbc.update("UPDATE app_user SET failed_login_count = 4 WHERE handle = :h",
                new MapSqlParameterSource("h", handle))).isEqualTo(1);
    }
}
