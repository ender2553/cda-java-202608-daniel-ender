package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.AuditEvent;
import com.peerpay.domain.Outcome;
import com.peerpay.repository.AuditRepository;
import com.peerpay.testsupport.TestJwt;
import com.peerpay.testsupport.TestKeys;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Login, lockout, tokens and audit over HTTP against real PostgreSQL (peerpay_test) as peerpay_app:
 * FR-11 to FR-15 and threats T17, T18, T20, T21, T41. Users are created with unique handles because the
 * app role cannot delete anything.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class LoginFlowIntegrationTest {

    private static final String PASSWORD = "correct-horse-battery";
    private static final String WRONG = "definitely-the-wrong-one";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired AuditRepository auditRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64); // so the test can forge tokens for the running app
    }

    // ---- helpers ----

    private String newUser(String role) {
        String handle = TestData.uniqueHandle();
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role)
                VALUES (:h, 'Test', 'User', :e, :hash, :role)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", passwordEncoder.encode(PASSWORD)).addValue("role", role));
        if ("USER".equals(role)) {
            jdbc.update("INSERT INTO account (user_id) SELECT id FROM app_user WHERE handle = :h", new MapSqlParameterSource("h", handle));
        }
        return handle;
    }

    private long idOf(String handle) {
        return jdbc.queryForObject("SELECT id FROM app_user WHERE handle = :h", new MapSqlParameterSource("h", handle), Long.class);
    }

    private MvcResult login(String handle, String password) throws Exception {
        String body = mapper.writeValueAsString(Map.of("handle", handle, "password", password));
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    private String tokenFor(String handle) throws Exception {
        MvcResult result = login(handle, PASSWORD);
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        return mapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private MvcResult getWith(String path, String token) throws Exception {
        return mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andReturn();
    }

    private Map<String, Object> failureBody(MvcResult result) throws Exception {
        Map<String, Object> body = mapper.readValue(result.getResponse().getContentAsString(), new TypeReference<>() { });
        body.remove("correlationId");
        return body;
    }

    private Map<String, Object> userRow(String handle) {
        return jdbc.queryForMap("SELECT failed_login_count, locked_until FROM app_user WHERE handle = :h", new MapSqlParameterSource("h", handle));
    }

    private List<AuditEvent> auditOf(MvcResult result) {
        return auditRepository.findByCorrelationId(UUID.fromString(result.getResponse().getHeader("X-Correlation-Id")));
    }

    // ---- FR-11: token claims ----

    @Test
    void loginReturnsAFifteenMinuteHs256TokenWithTheExpectedClaims() throws Exception {
        String handle = newUser("USER");

        MvcResult result = login(handle, PASSWORD);

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        JsonNode body = mapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(body.get("expiresIn").asLong()).isEqualTo(900);
        String[] parts = body.get("accessToken").asText().split("[.]");
        JsonNode header = mapper.readTree(Base64.getUrlDecoder().decode(parts[0]));
        JsonNode claims = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
        assertThat(header.get("alg").asText()).isEqualTo("HS256");
        assertThat(claims.get("iss").asText()).isEqualTo("peerpay");
        assertThat(claims.get("sub").asText()).isEqualTo(String.valueOf(idOf(handle)));
        assertThat(claims.get("roles")).hasSize(1);
        assertThat(claims.get("roles").get(0).asText()).isEqualTo("USER");
        assertThat(claims.get("exp").asLong() - claims.get("iat").asLong()).isEqualTo(900);
        assertThat(new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)).doesNotContain("password").doesNotContain("$2");
    }

    @Test
    void theIssuedTokenIsAcceptedByTheAppAndIdentifiesTheCallerFromTheToken() throws Exception {
        String handle = newUser("USER");
        String token = tokenFor(handle);

        MvcResult me = getWith("/api/me", token);
        MvcResult account = getWith("/api/me/account", token);
        MvcResult transactions = getWith("/api/me/transactions", token);

        assertThat(me.getResponse().getStatus()).isEqualTo(200);
        JsonNode meBody = mapper.readTree(me.getResponse().getContentAsString());
        assertThat(meBody.get("handle").asText()).isEqualTo(handle);
        assertThat(meBody.get("role").asText()).isEqualTo("USER");
        assertThat(meBody.has("email")).isFalse();
        assertThat(account.getResponse().getContentAsString()).isEqualTo("{\"balance\":\"0.00\"}");
        assertThat(mapper.readTree(transactions.getResponse().getContentAsString()).get("items")).isEmpty();
    }

    @Test
    void aTokenForgedWithTheRightKeyForARealUserIsAcceptedAndOtherForgeriesAreNot() throws Exception {
        long id = idOf(newUser("USER"));

        assertThat(getWith("/api/me", TestJwt.valid(id, "USER")).getResponse().getStatus()).isEqualTo(200);
        for (String forged : List.of(TestJwt.signedByAnotherKey(id, "USER"), TestJwt.algNone(id, "USER"),
                TestJwt.expiredSecondsAgo(id, "USER", 5), TestJwt.wrongIssuer(id, "USER"), TestJwt.payloadSwappedToAdmin(id))) {
            assertThat(getWith("/api/me", forged).getResponse().getStatus()).isEqualTo(401);
        }
    }

    // ---- FR-13: generic failure (T20) ----

    @Test
    void unknownHandleWrongPasswordAndLockedAccountAnswerIdentically() throws Exception {
        String known = newUser("USER");
        String locked = newUser("USER");
        for (int i = 0; i < 5; i++) {
            login(locked, WRONG);
        }

        MvcResult unknown = login(TestData.uniqueHandle(), PASSWORD);
        MvcResult wrong = login(known, WRONG);
        MvcResult lockedCorrect = login(locked, PASSWORD);
        MvcResult notAHandle = login("correct horse battery staple", PASSWORD);

        for (MvcResult result : List.of(unknown, wrong, lockedCorrect, notAHandle)) {
            assertThat(result.getResponse().getStatus()).isEqualTo(401);
            assertThat(result.getResponse().getContentType()).startsWith("application/problem+json");
            assertThat(failureBody(result)).isEqualTo(failureBody(unknown));
        }
        assertThat(failureBody(unknown)).containsEntry("code", "INVALID_CREDENTIALS").containsEntry("detail", "Invalid credentials.");
    }

    // ---- FR-13: lockout (T21) ----

    @Test
    void theFifthFailureLocksTheSixthWithTheRightPasswordStillFailsAndSuccessLaterResets() throws Exception {
        String handle = newUser("USER");
        String earlyToken = tokenFor(handle); // issued before the lock

        for (int attempt = 1; attempt <= 4; attempt++) {
            assertThat(login(handle, WRONG).getResponse().getStatus()).isEqualTo(401);
            assertThat(userRow(handle).get("failed_login_count")).isEqualTo(attempt);
            assertThat(userRow(handle).get("locked_until")).isNull();
        }
        MvcResult fifth = login(handle, WRONG);
        assertThat(fifth.getResponse().getStatus()).isEqualTo(401);
        assertThat(userRow(handle).get("failed_login_count")).isEqualTo(0); // reset at lock time
        assertThat(userRow(handle).get("locked_until")).isNotNull();

        MvcResult sixth = login(handle, PASSWORD); // the CORRECT password, inside the lock window
        assertThat(sixth.getResponse().getStatus()).isEqualTo(401);
        assertThat(failureBody(sixth)).isEqualTo(failureBody(fifth));
        assertThat(userRow(handle).get("failed_login_count")).isEqualTo(0); // the counter does not move while locked

        // A token issued before the lock keeps working: tokens cannot be revoked (Architecture 1.2, known limit).
        assertThat(getWith("/api/me", earlyToken).getResponse().getStatus()).isEqualTo(200);

        // Shorten the wait: the app role may update this column (the owner is not needed).
        jdbc.update("UPDATE app_user SET locked_until = now() - interval '1 second' WHERE handle = :h", new MapSqlParameterSource("h", handle));
        assertThat(login(handle, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(userRow(handle).get("locked_until")).isNull();
        assertThat(userRow(handle).get("failed_login_count")).isEqualTo(0);
    }

    @Test
    void aSuccessfulLoginResetsTheFailureCounterSoTheNextFourFailuresDoNotLock() throws Exception {
        String handle = newUser("USER");
        for (int i = 0; i < 3; i++) {
            login(handle, WRONG);
        }
        assertThat(userRow(handle).get("failed_login_count")).isEqualTo(3);

        assertThat(login(handle, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(userRow(handle).get("failed_login_count")).isEqualTo(0);

        for (int i = 0; i < 4; i++) {
            login(handle, WRONG);
        }
        assertThat(userRow(handle).get("failed_login_count")).isEqualTo(4);
        assertThat(userRow(handle).get("locked_until")).isNull();
        assertThat(login(handle, PASSWORD).getResponse().getStatus()).isEqualTo(200);
    }

    // ---- audit (FR-28, T41) ----

    @Test
    void everyLoginOutcomeIsAuditedOnceWithAReasonCodeAndNoSecrets() throws Exception {
        String handle = newUser("USER");
        long id = idOf(handle);
        String unknownHandle = TestData.uniqueHandle();

        MvcResult unknown = login(unknownHandle, PASSWORD);
        MvcResult notAHandle = login("pasted password here " + PASSWORD, PASSWORD);
        MvcResult[] failures = new MvcResult[5];
        for (int i = 0; i < 5; i++) {
            failures[i] = login(handle, WRONG);
        }
        MvcResult locked = login(handle, PASSWORD);
        jdbc.update("UPDATE app_user SET locked_until = NULL WHERE handle = :h", new MapSqlParameterSource("h", handle));
        MvcResult success = login(handle, PASSWORD);

        AuditEvent unknownEvent = single(auditOf(unknown));
        assertThat(unknownEvent.action()).isEqualTo(AuditAction.LOGIN_FAILURE);
        assertThat(unknownEvent.outcome()).isEqualTo(Outcome.FAILURE);
        assertThat(unknownEvent.reasonCode()).isEqualTo("UNKNOWN_HANDLE");
        assertThat(unknownEvent.actorHandle()).isNull(); // typed text is stored only when it matched a real user
        assertThat(unknownEvent.actorUserId()).isNull();

        AuditEvent shapeless = single(auditOf(notAHandle));
        assertThat(shapeless.reasonCode()).isEqualTo("BAD_HANDLE_FORMAT");
        assertThat(shapeless.actorHandle()).isNull(); // a pasted password must not land in the log

        for (int i = 0; i < 4; i++) {
            AuditEvent bad = single(auditOf(failures[i]));
            assertThat(bad.action()).isEqualTo(AuditAction.LOGIN_FAILURE);
            assertThat(bad.reasonCode()).isEqualTo("BAD_PASSWORD");
            assertThat(bad.actorUserId()).isEqualTo(id);
            assertThat(bad.actorHandle()).isEqualTo(handle);
        }
        List<AuditEvent> fifth = auditOf(failures[4]); // the 5th failure writes two events
        assertThat(fifth).extracting(AuditEvent::action).containsExactly(AuditAction.LOGIN_FAILURE, AuditAction.LOCKOUT);
        assertThat(fifth.get(1).reasonCode()).isEqualTo("TOO_MANY_FAILURES");
        assertThat(fifth.get(1).actorUserId()).isEqualTo(id);

        AuditEvent lockedEvent = single(auditOf(locked));
        assertThat(lockedEvent.reasonCode()).isEqualTo("LOCKED");
        assertThat(lockedEvent.action()).isEqualTo(AuditAction.LOGIN_FAILURE);

        AuditEvent ok = single(auditOf(success));
        assertThat(ok.action()).isEqualTo(AuditAction.LOGIN_SUCCESS);
        assertThat(ok.outcome()).isEqualTo(Outcome.SUCCESS);
        assertThat(ok.actorUserId()).isEqualTo(id);

        for (MvcResult result : List.of(unknown, notAHandle, failures[0], failures[4], locked, success)) {
            for (AuditEvent event : auditOf(result)) {
                assertThat(event.toString()).doesNotContain(PASSWORD).doesNotContain(WRONG).doesNotContain("$2a$");
            }
        }
    }

    @Test
    void aPasswordTypedIntoTheHandleBoxIsNeverStoredEvenWhenItLooksLikeAHandle() throws Exception {
        MvcResult result = login("Tiger_2024", WRONG); // well-formed, no such user: could be somebody's password

        AuditEvent event = single(auditOf(result));
        assertThat(event.reasonCode()).isEqualTo("UNKNOWN_HANDLE");
        assertThat(event.actorHandle()).isNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE actor_handle = 'Tiger_2024'",
                new MapSqlParameterSource(), Long.class)).isZero();
    }

    @Test
    void aKnownUserTypedInAnotherLetterCaseIsAuditedWithTheStoredHandle() throws Exception {
        String handle = newUser("USER");
        String typed = handle.toUpperCase(); // handle is lowercase "t_...", so this differs

        MvcResult result = login(typed, WRONG);

        AuditEvent event = single(auditOf(result));
        assertThat(event.actorHandle()).isEqualTo(handle);
        assertThat(event.actorUserId()).isEqualTo(idOf(handle));
    }

    @Test
    void noAuditRowEverContainsAPasswordUsedInThisClass() {
        // Runs against the whole table: every login above (and in the other tests of this class) has been audited.
        for (String secret : List.of(PASSWORD, WRONG, "pasted password here")) {
            assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE position(:s in audit_event::text) > 0",
                    new MapSqlParameterSource("s", secret), Long.class)).as("rows containing a password").isZero();
        }
    }

    private static AuditEvent single(List<AuditEvent> events) {
        assertThat(events).hasSize(1);
        return events.get(0);
    }

    // ---- roles over the real stack (FR-14) ----

    @Test
    void aUserTokenIs403OnAdminRoutesAndAnAdminTokenIs403OnAccountRoutes() throws Exception {
        String user = newUser("USER");
        String admin = newUser("ADMIN");
        String userToken = tokenFor(user);
        String adminToken = tokenFor(admin);

        assertThat(getWith("/api/admin/users", userToken).getResponse().getStatus()).isEqualTo(403);
        assertThat(getWith("/api/admin/users", adminToken).getResponse().getStatus()).isEqualTo(200);
        assertThat(getWith("/api/me/account", adminToken).getResponse().getStatus()).isEqualTo(403);
        assertThat(getWith("/api/me/transactions", adminToken).getResponse().getStatus()).isEqualTo(403);
        assertThat(getWith("/api/users/search?q=ab", adminToken).getResponse().getStatus()).isEqualTo(403);
        assertThat(getWith("/api/me", adminToken).getResponse().getStatus()).isEqualTo(200);
        assertThat(getWith("/api/does-not-exist", adminToken).getResponse().getStatus()).isEqualTo(403);
        assertThat(mvc.perform(get("/api/does-not-exist")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void aFrozenUserCanStillLogIn() throws Exception {
        String handle = newUser("USER");
        // The app role has no UPDATE on frozen (Day 3 adds it), so set it the way an INSERT would have: a new frozen user.
        String frozenHandle = TestData.uniqueHandle();
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash, frozen)
                VALUES (:h, 'Test', 'User', :e, :hash, true)
                """, new MapSqlParameterSource().addValue("h", frozenHandle).addValue("e", TestData.emailFor(frozenHandle))
                .addValue("hash", passwordEncoder.encode(PASSWORD)));

        assertThat(login(frozenHandle, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(handle, PASSWORD).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void aPasswordLongerThan72BytesIsAWrongPasswordNotA500() throws Exception {
        String handle = newUser("USER");
        String emoji72chars = new String(Character.toChars(0x1F600)).repeat(36); // 72 UTF-16 chars, 144 bytes

        MvcResult result = login(handle, emoji72chars);

        assertThat(result.getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void aNulCharacterInTheHandleOrPasswordIsA401NotA500() throws Exception {
        String handle = newUser("USER");

        assertThat(login("nul\u0000handle", PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(handle, "nul\u0000password").getResponse().getStatus()).isEqualTo(401);
    }
}
