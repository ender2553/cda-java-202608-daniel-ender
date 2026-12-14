package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import com.peerpay.domain.AuditAction;
import com.peerpay.domain.Outcome;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.AuditRepository;
import com.peerpay.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Early self-check for D1-L01 to D1-L03 (the three repositories).
 *
 * The name ends in "Check", not "Test", so "mvn package" and "mvn test" skip it and the starter still builds.
 * Students run it on purpose, against their own peerpay_demo database, with their own .env:
 *
 *     mvn -q test "-Dtest=RepositoryCheck"
 *
 * The class is @Transactional: Spring rolls every check back when it ends, so NO row is left in peerpay_demo
 * (a few identity numbers are used up, which is harmless). Each check writes one uniquely named row and reads it
 * back with its own query, on columns the app role may read.
 */
@SpringBootTest
@Transactional
class RepositoryCheck {

    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired UserRepository userRepository;
    @Autowired AccountRepository accountRepository;
    @Autowired AuditRepository auditRepository;

    /**
     * Runs one repository call and turns the two likely problems into a plain message. In the starter, a block that
     * is not typed yet is a stub that throws UnsupportedOperationException: report it as "Not done yet". A SQL
     * mistake reaches the database and is refused: report the cause and what to check.
     */
    private <T> T call(String where, Supplier<T> action) {
        try {
            return action.get();
        } catch (UnsupportedOperationException stub) {
            return fail("Not done yet: " + stub.getMessage() + ". Type that block into " + where + ", save, and run this check again.");
        } catch (DataAccessException e) {
            return fail(where + " reached the database but the SQL was refused: " + e.getMostSpecificCause().getMessage()
                    + ". Check the table and column names in the INSERT and the :named parameters.");
        }
    }

    @Test
    void userInsertRoundTrips() {
        String handle = TestData.uniqueHandle();
        String email = TestData.emailFor(handle);

        var user = call("UserRepository.insert (D1-L01)",
                () -> userRepository.insert(handle, "Check", "Student", email, TestData.BCRYPT_SHAPED_HASH));

        assertThat(user).as("insert must return the new row (add RETURNING ... to the SQL): check UserRepository.insert (D1-L01)")
                .isNotNull();
        assertThat(user.handle()).as("returned handle: check the column names in UserRepository.insert (D1-L01)").isEqualTo(handle);

        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT handle, email, role FROM app_user WHERE handle = :h", new MapSqlParameterSource("h", handle));
        assertThat(rows).as("one app_user row should exist for handle " + handle + ": check UserRepository.insert (D1-L01)")
                .hasSize(1);
        assertThat(rows.get(0).get("email")).as("email column: check the :email parameter in UserRepository.insert (D1-L01)")
                .isEqualTo(email);
        assertThat(rows.get(0).get("role")).as("role must be the constant USER (FR-07): check UserRepository.insert (D1-L01)")
                .isEqualTo("USER");
    }

    @Test
    void accountInsertRoundTrips() {
        // A user row written by this test itself (granted INSERT), so this check does not depend on L01.
        String handle = TestData.uniqueHandle();
        Long userId = jdbc.queryForObject(
                "INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role) "
                        + "VALUES (:h, 'Check', 'Student', :e, :p, 'USER') RETURNING id",
                new MapSqlParameterSource("h", handle).addValue("e", TestData.emailFor(handle))
                        .addValue("p", TestData.BCRYPT_SHAPED_HASH),
                Long.class);

        var account = call("AccountRepository.insertForUser (D1-L02)", () -> accountRepository.insertForUser(userId));

        assertThat(account).as("insertForUser must return the new row (RETURNING id, user_id, balance): check AccountRepository.insertForUser (D1-L02)")
                .isNotNull();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT user_id, balance FROM account WHERE user_id = :u", new MapSqlParameterSource("u", userId));
        assertThat(rows).as("one account row should exist for the new user: check the column names in AccountRepository.insertForUser (D1-L02)")
                .hasSize(1);
        assertThat(rows.get(0).get("balance").toString())
                .as("a new account starts at 0.00 (an exact decimal, not a float): check AccountRepository.insertForUser (D1-L02)")
                .isEqualTo("0.00");
    }

    @Test
    void auditInsertRoundTrips() {
        UUID correlationId = UUID.randomUUID();

        call("AuditRepository.insert (D1-L03)", () -> {
            auditRepository.insert(null, "check_student", AuditAction.REGISTER, null, null,
                    Outcome.FAILURE, "CHECK", correlationId);
            return Boolean.TRUE;
        });

        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT actor_handle, action, outcome, reason_code FROM audit_event WHERE correlation_id = :c",
                new MapSqlParameterSource("c", correlationId));
        assertThat(rows).as("one audit_event row should exist for this correlation id: check the column names in AuditRepository.insert (D1-L03)")
                .hasSize(1);
        assertThat(rows.get(0).get("action")).as("action column: use action.name() in AuditRepository.insert (D1-L03)")
                .isEqualTo("REGISTER");
        assertThat(rows.get(0).get("outcome")).as("outcome column: use outcome.name() in AuditRepository.insert (D1-L03)")
                .isEqualTo("FAILURE");
        assertThat(rows.get(0).get("reason_code")).as("reason_code column: check the :reasonCode parameter in AuditRepository.insert (D1-L03)")
                .isEqualTo("CHECK");
    }
}
