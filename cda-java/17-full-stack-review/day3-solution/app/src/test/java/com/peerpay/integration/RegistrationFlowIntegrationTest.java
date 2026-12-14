package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.peerpay.domain.AuditAction;
import com.peerpay.domain.AuditEvent;
import com.peerpay.domain.Outcome;
import com.peerpay.error.CorrelationIdFilter;
import com.peerpay.repository.AuditRepository;
import com.peerpay.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** The whole stack: HTTP, validation, services, transaction, real PostgreSQL (peerpay_test). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class RegistrationFlowIntegrationTest {

    private static final String PASSWORD = "correct-horse-battery";

    @Autowired MockMvc mvc;
    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired AuditRepository auditRepository;
    @Autowired PasswordEncoder passwordEncoder;
    // No application query reads password_hash back (only login does, Day 2), so the test watches the hash on its way into the repository.
    @SpyBean UserRepository userRepository;

    private static String body(String handle, String email, String extra) {
        return """
                {"handle":"%s","firstName":"Ana","lastName":"Smith","email":"%s","password":"%s"%s}
                """.formatted(handle, email, PASSWORD, extra);
    }

    private MvcResult register(String json) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
    }

    private Map<String, Object> userRow(String handle) {
        return jdbc.queryForMap("SELECT id, role, frozen FROM app_user WHERE lower(handle) = lower(:h)",
                new MapSqlParameterSource("h", handle));
    }

    private int countUsers(String handle) {
        return jdbc.queryForObject("SELECT count(*)::int FROM app_user WHERE lower(handle) = lower(:h)",
                new MapSqlParameterSource("h", handle), Integer.class);
    }

    /** The hash the repository was asked to store for this handle (the only way to see it as the app role). */
    private String storedHash(String handle) {
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userRepository).insert(eq(handle), any(), any(), any(), hash.capture());
        return hash.getValue();
    }

    private static UUID correlationIdOf(MvcResult result) {
        return UUID.fromString(result.getResponse().getHeader(CorrelationIdFilter.HEADER));
    }

    @Test
    void registrationCreatesUserWithBcryptHashZeroAccountAndOneSuccessAuditRow() throws Exception {
        String handle = TestData.uniqueHandle();

        MvcResult result = register(body(handle, TestData.emailFor(handle), ""));

        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        String response = result.getResponse().getContentAsString();
        assertThat(response).contains("\"handle\":\"" + handle + "\"").doesNotContain(PASSWORD).doesNotContain("$2a$");

        Map<String, Object> user = userRow(handle);
        assertThat(user.get("role")).isEqualTo("USER");
        assertThat(user.get("frozen")).isEqualTo(false);
        assertThat(storedHash(handle)).startsWith("$2a$10$").isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, storedHash(handle))).isTrue();

        String balance = jdbc.queryForObject("SELECT balance::text FROM account WHERE user_id = :id",
                new MapSqlParameterSource("id", user.get("id")), String.class);
        assertThat(balance).isEqualTo("0.00");

        List<AuditEvent> audit = auditRepository.findByCorrelationId(correlationIdOf(result));
        assertThat(audit).hasSize(1);
        assertThat(audit.get(0).action()).isEqualTo(AuditAction.REGISTER);
        assertThat(audit.get(0).outcome()).isEqualTo(Outcome.SUCCESS);
        assertThat(audit.get(0).actorHandle()).isEqualTo(handle);
        assertThat(audit.get(0).actorUserId()).isEqualTo(((Number) user.get("id")).longValue());
    }

    @Test
    void aRoleFieldInTheBodyDoesNotMakeAnAdmin() throws Exception {
        String handle = TestData.uniqueHandle();

        MvcResult result = register(body(handle, TestData.emailFor(handle), ",\"role\":\"ADMIN\""));

        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        assertThat(userRow(handle).get("role")).isEqualTo("USER");
    }

    @Test
    void aDuplicateHandleInAnotherCaseIsA409AndAuditedAsAFailureAfterTheRollback() throws Exception {
        String handle = "Dup" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        register(body(handle, TestData.emailFor(handle), ""));
        String otherEmail = TestData.emailFor(TestData.uniqueHandle());

        MvcResult result = register(body(handle.toUpperCase(), otherEmail, ""));

        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        String response = result.getResponse().getContentAsString();
        assertThat(response).contains("CONFLICT").contains("That handle or email is already registered.")
                .doesNotContainIgnoringCase("constraint").doesNotContainIgnoringCase("ux_user")
                .doesNotContainIgnoringCase("sql");
        assertThat(countUsers(handle)).isEqualTo(1);

        List<AuditEvent> audit = auditRepository.findByCorrelationId(correlationIdOf(result));
        assertThat(audit).hasSize(1);
        assertThat(audit.get(0).action()).isEqualTo(AuditAction.REGISTER);
        assertThat(audit.get(0).outcome()).isEqualTo(Outcome.FAILURE);
        assertThat(audit.get(0).reasonCode()).isEqualTo("DUPLICATE");
        assertThat(audit.get(0).actorUserId()).isNull();
    }

    @Test
    void aDuplicateEmailIsTheSameGeneric409AndLeavesNoHalfCreatedUser() throws Exception {
        String first = TestData.uniqueHandle();
        String email = "Shared." + first + "@Example.Test";
        register(body(first, email, ""));
        String second = TestData.uniqueHandle();

        MvcResult result = register(body(second, email.toLowerCase(), ""));

        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        assertThat(result.getResponse().getContentAsString()).contains("That handle or email is already registered.");
        assertThat(countUsers(second)).isZero(); // the whole transaction rolled back

        List<AuditEvent> audit = auditRepository.findByCorrelationId(correlationIdOf(result));
        assertThat(audit).hasSize(1);
        assertThat(audit.get(0).action()).isEqualTo(AuditAction.REGISTER);
        assertThat(audit.get(0).outcome()).isEqualTo(Outcome.FAILURE);
        assertThat(audit.get(0).reasonCode()).isEqualTo("DUPLICATE");
        assertThat(audit.get(0).actorHandle()).isEqualTo(second);
        assertThat(audit.get(0).actorUserId()).isNull();
    }

    @Test
    void aNulCharacterInANameIs400AndNeverReachesTheDatabase() throws Exception {
        String handle = TestData.uniqueHandle();

        MvcResult result = register(body(handle, TestData.emailFor(handle), "").replace("\"Ana\"", "\"A\\u0000na\""));

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(countUsers(handle)).isZero();
    }

    @Test
    void aNameWithMarkupIs400AndNothingIsStored() throws Exception {
        String handle = TestData.uniqueHandle();

        MvcResult result = register(body(handle, TestData.emailFor(handle), "")
                .replace("\"Ana\"", "\"<img src=x onerror=alert(1)>\""));

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(countUsers(handle)).isZero();
    }

    @Test
    void thePasswordNeverAppearsInTheLogOrAnyResponse(CapturedOutput output) throws Exception {
        String handle = TestData.uniqueHandle();
        String secret = "unmistakable-secret-" + UUID.randomUUID();
        String json = body(handle, TestData.emailFor(handle), "").replace(PASSWORD, secret);

        MvcResult created = register(json);
        MvcResult duplicate = register(json);
        MvcResult tooShort = register(body(TestData.uniqueHandle(), "x@example.test", "").replace(PASSWORD, "short"));

        assertThat(created.getResponse().getStatus()).isEqualTo(201);
        assertThat(duplicate.getResponse().getStatus()).isEqualTo(409);
        assertThat(tooShort.getResponse().getStatus()).isEqualTo(400);
        assertThat(created.getResponse().getContentAsString()).doesNotContain(secret);
        assertThat(duplicate.getResponse().getContentAsString()).doesNotContain(secret);
        assertThat(output.getAll()).doesNotContain(secret);
    }

    // ---- email shape and bytes, through the whole stack ----

    @Test
    void anEmailTheDatabaseCheckWouldRefuseIs400FromValidationAndNothingIsStored() throws Exception {
        String handle = TestData.uniqueHandle();

        MvcResult result = register(body(handle, "\\\"a b\\\"@x.test", ""));

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("Enter a valid email address.");
        assertThat(countUsers(handle)).isZero();
    }

    @Test
    void aPasswordOf36AccentedLettersIs72BytesAndRegistersWithAHashThatMatchesIt() throws Exception {
        String handle = TestData.uniqueHandle();
        String password = "\u00e9".repeat(36);

        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(body(handle, TestData.emailFor(handle), "").replace(PASSWORD, password).getBytes(StandardCharsets.UTF_8)))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        assertThat(passwordEncoder.matches(password, storedHash(handle))).isTrue();
    }

    @Test
    void aPasswordOf37AccentedLettersIs74BytesAnd400AndNothingIsStored() throws Exception {
        String handle = TestData.uniqueHandle();

        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(body(handle, TestData.emailFor(handle), "").replace(PASSWORD, "\u00e9".repeat(37)).getBytes(StandardCharsets.UTF_8)))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).contains("Use at most 72 bytes.");
        assertThat(countUsers(handle)).isZero();
    }
}
