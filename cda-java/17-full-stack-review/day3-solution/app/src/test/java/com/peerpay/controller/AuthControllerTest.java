package com.peerpay.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerpay.config.JacksonConfig;
import com.peerpay.domain.AppUser;
import com.peerpay.domain.Role;
import com.peerpay.dto.RegisterRequest;
import com.peerpay.error.ApiException;
import com.peerpay.error.CorrelationIdFilter;
import com.peerpay.service.AuthService;
import com.peerpay.service.RegistrationService;
import com.peerpay.testsupport.TestKeys;
import com.peerpay.testsupport.TestOpenSecurity;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(value = AuthController.class, properties = "peerpay.db-password=unit-test-value")
// TestOpenSecurity: this test is about validation and error shapes, not security, so the filter chain
// is a permit-all stand-in (the real chain is tested in SecurityWebMvcTest).
@Import({JacksonConfig.class, TestOpenSecurity.class})
@ExtendWith(OutputCaptureExtension.class)
class AuthControllerTest {

    private static final String PASSWORD = "correct-horse-battery";
    private static final AppUser SAVED =
            new AppUser(7, "alice_01", "Alice", "Smith", "alice@example.test", Role.USER, false, Instant.EPOCH);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockBean RegistrationService registrationService;
    @MockBean AuthService authService; // AuthController now also serves login (Day 2)

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64); // random per run, nothing committed
    }

    private static String json(String handle, String first, String last, String email, String password) {
        return """
                {"handle":"%s","firstName":"%s","lastName":"%s","email":"%s","password":"%s"}
                """.formatted(handle, first, last, email, password);
    }

    private static String valid() {
        return json("alice_01", "Alice", "Smith", "alice@example.test", PASSWORD);
    }

    private MvcResult register(String body) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    // ---- success ----

    @Test
    void registrationReturns201WithIdAndHandleOnly() throws Exception {
        when(registrationService.register(any())).thenReturn(SAVED);

        MvcResult result = register(valid());

        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        String body = result.getResponse().getContentAsString();
        assertThat(body).isEqualTo("{\"id\":7,\"handle\":\"alice_01\"}");
        assertThat(body).doesNotContain(PASSWORD).doesNotContainIgnoringCase("password").doesNotContain("hash");
    }

    @Test
    void everyResponseCarriesACorrelationIdHeader() throws Exception {
        when(registrationService.register(any())).thenReturn(SAVED);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(valid()))
                .andExpect(header().exists(CorrelationIdFilter.HEADER));
    }

    @Test
    void passwordsOf12And72CharactersAreAccepted() throws Exception {
        when(registrationService.register(any())).thenReturn(SAVED);

        assertThat(register(json("alice_01", "Alice", "Smith", "alice@example.test", "p".repeat(12))).getResponse().getStatus()).isEqualTo(201);
        assertThat(register(json("alice_01", "Alice", "Smith", "alice@example.test", "p".repeat(72))).getResponse().getStatus()).isEqualTo(201);
    }

    // ---- validation (FR-05, FR-06, FR-07) ----

    @Test
    void anElevenCharacterPasswordIs400WithAFieldMessageAndNoServiceCall() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("alice_01", "Alice", "Smith", "alice@example.test", "p".repeat(11))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.password").value("Use at least 12 characters."))
                .andExpect(jsonPath("$.correlationId").isNotEmpty());

        verifyNoInteractions(registrationService);
    }

    @Test
    void aSeventyThreeCharacterPasswordIs400() throws Exception {
        MvcResult result = register(json("alice_01", "Alice", "Smith", "alice@example.test", "p".repeat(73)));

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("\"password\"").doesNotContain("ppppppppppppp");
        verifyNoInteractions(registrationService);
    }

    @Test
    void theRejectedValueIsNeverEchoedBack() throws Exception {
        MvcResult result = register(json("bad handle!", "Alice", "Smith", "alice@example.test", PASSWORD));

        assertThat(result.getResponse().getContentAsString()).doesNotContain("bad handle!").doesNotContain(PASSWORD);
    }

    @Test
    void aRoleFieldInTheBodyIsIgnored() throws Exception {
        when(registrationService.register(any())).thenReturn(SAVED);
        String body = """
                {"handle":"alice_01","firstName":"Alice","lastName":"Smith","email":"alice@example.test",
                 "password":"%s","role":"ADMIN","frozen":false,"id":1}
                """.formatted(PASSWORD);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").doesNotExist());

        ArgumentCaptor<RegisterRequest> captured = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(registrationService).register(captured.capture());
        assertThat(captured.getValue().handle()).isEqualTo("alice_01");
    }

    @Test
    void aNameContainingMarkupIs400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("alice_01", "<img src=x onerror=alert(1)>", "Smith", "alice@example.test", PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").isNotEmpty());

        verifyNoInteractions(registrationService);
    }

    @Test
    void aNulCharacterInANameIs400NotA500() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("alice_01", "Al\\u0000ice", "Smith", "alice@example.test", PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(registrationService);
    }

    @Test
    void aNulCharacterInTheEmailIs400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("alice_01", "Alice", "Smith", "al\\u0000ice@example.test", PASSWORD)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aMissingBodyAndMalformedJsonAre400WithTheSameShape() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.detail").value("The request could not be read."));
    }

    // ---- error shape (FR-09) ----

    @Test
    void aDuplicateIsAGeneric409() throws Exception {
        when(registrationService.register(any()))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "CONFLICT", "That handle or email is already registered."));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(valid()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.detail").value("That handle or email is already registered."))
                .andExpect(jsonPath("$.correlationId").isNotEmpty());
    }

    @Test
    void aStubbedFeatureAnswers501NotImplemented() throws Exception {
        when(registrationService.register(any())).thenThrow(new UnsupportedOperationException("TODO D1-L09"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(valid()))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.code").value("NOT_IMPLEMENTED"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("TODO"))));
    }

    @Test
    void anUnexpectedErrorIsAGeneric500WithNoInternals() throws Exception {
        when(registrationService.register(any()))
                .thenThrow(new IllegalStateException("SELECT * FROM app_user failed at com.peerpay.Secret"));

        MvcResult result = register(valid());

        assertThat(result.getResponse().getStatus()).isEqualTo(500);
        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("INTERNAL_ERROR").contains("Something went wrong on our side.");
        assertThat(body).doesNotContain("SELECT").doesNotContain("com.peerpay").doesNotContain("IllegalState")
                .doesNotContain("at ").doesNotContain("trace");
    }

    @Test
    void springsOwnErrorsUseTheSameShape() throws Exception {
        mvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/api/auth/register"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));
    }

    // ---- bytes, not characters (FR-06: BCrypt reads only the first 72 bytes) ----

    /** Builds the body with Jackson, so any character (accents, emoji, quotes, spaces) is escaped correctly. */
    private String bodyWith(String field, String value) throws Exception {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("handle", "alice_01");
        fields.put("firstName", "Alice");
        fields.put("lastName", "Smith");
        fields.put("email", "alice@example.test");
        fields.put("password", PASSWORD);
        fields.put(field, value);
        return mapper.writeValueAsString(fields);
    }

    private MvcResult registerUtf8(String body) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .characterEncoding("UTF-8").content(body.getBytes(StandardCharsets.UTF_8))).andReturn();
    }

    private static final String BYTE_MESSAGE =
            "Use at most 72 bytes. Accented or non-Latin characters take more than one byte.";

    @Test
    void thirtySixAccentedLettersAre72BytesAndAccepted() throws Exception {
        when(registrationService.register(any())).thenReturn(SAVED);

        assertThat(registerUtf8(bodyWith("password", "\u00e9".repeat(36))).getResponse().getStatus()).isEqualTo(201);
    }

    @Test
    void thirtySevenAccentedLettersAre74BytesAndRejectedWithTheByteMessage() throws Exception {
        MvcResult result = registerUtf8(bodyWith("password", "\u00e9".repeat(37)));

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).contains(BYTE_MESSAGE);
        verifyNoInteractions(registrationService);
    }

    @Test
    void fourByteEmojiCountFourEach() throws Exception {
        when(registrationService.register(any())).thenReturn(SAVED);
        String emoji = new String(Character.toChars(0x1F600)); // 1 code point, 2 chars, 4 bytes

        assertThat(registerUtf8(bodyWith("password", emoji.repeat(18))).getResponse().getStatus()).isEqualTo(201); // 72 bytes
        MvcResult tooLong = registerUtf8(bodyWith("password", emoji.repeat(19))); // 76 bytes
        assertThat(tooLong.getResponse().getStatus()).isEqualTo(400);
        assertThat(tooLong.getResponse().getContentAsString(StandardCharsets.UTF_8)).contains(BYTE_MESSAGE);
    }

    // ---- every rule that mirrors a database CHECK is enforced here, so the CHECK never turns into a 500 ----

    static Stream<Arguments> checkMirroringRules() {
        return Stream.of(
                Arguments.of("handle", "ab"),                      // ck_user_handle_format: too short
                Arguments.of("handle", "a".repeat(21)),            // too long
                Arguments.of("handle", "bad handle"),              // space
                Arguments.of("handle", "robert'; DROP"),           // SQL meta characters
                Arguments.of("firstName", ""),                     // ck_user_first_name_nonempty
                Arguments.of("lastName", ""),                      // ck_user_last_name_nonempty
                Arguments.of("firstName", "A".repeat(51)),         // column length
                Arguments.of("email", "no-at-sign"),               // ck_user_email_shape: no @
                Arguments.of("email", "a b@example.test"),         // space
                Arguments.of("email", "\"a b\"@example.test"),     // quoted space, accepted by @Email, refused by the CHECK
                Arguments.of("email", "a@b@example.test"),         // two @
                Arguments.of("email", "@example.test"),            // empty local part
                Arguments.of("email", "alice@"),                   // empty domain
                Arguments.of("email", "a\u00a0b@example.test"));   // non-breaking space
    }

    @ParameterizedTest(name = "{0} = [{1}] is a 400, not a 500")
    @MethodSource("checkMirroringRules")
    void aValueTheDatabaseCheckWouldRefuseIsA400FromValidation(String field, String badValue) throws Exception {
        MvcResult result = registerUtf8(bodyWith(field, badValue));

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("VALIDATION_FAILED").contains("\"" + field + "\"");
        verifyNoInteractions(registrationService);
    }

    @Test
    void anEmailWithQuotedSpaceGivesTheFriendlyMessage() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith("email", "\"a b\"@x.test")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").value("Enter a valid email address."));
    }

    @Test
    void missingFieldsUseTheSameRequiredMessage() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.handle").value("This field is required."))
                .andExpect(jsonPath("$.errors.firstName").value("This field is required."))
                .andExpect(jsonPath("$.errors.lastName").value("This field is required."))
                .andExpect(jsonPath("$.errors.email").value("This field is required."))
                .andExpect(jsonPath("$.errors.password").value("This field is required."));
    }

    // ---- logging ----

    @Test
    void aMalformedBodyContainingAPasswordNeverReachesTheLog(CapturedOutput output) throws Exception {
        String secret = "unmistakable-secret-9f3a";
        String broken = "{\"handle\":\"alice_01\",\"password\":\"" + secret + "\",\"email\":";

        MvcResult result = register(broken);

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).doesNotContain(secret);
        assertThat(output.getAll()).doesNotContain(secret);
    }

    @Test
    void aFrameworkErrorWritesExactlyOneLogLine(CapturedOutput output) throws Exception {
        mvc.perform(get("/api/does-not-exist")).andExpect(status().isNotFound());

        long lines = output.getAll().lines().filter(line -> line.contains("ApiExceptionHandler")).count();
        assertThat(lines).isEqualTo(1);
    }
}
