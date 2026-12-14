package com.peerpay.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.peerpay.config.AppProperties;
import com.peerpay.config.JacksonConfig;
import com.peerpay.dto.AuditView;
import com.peerpay.dto.MoneyRequestView;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.TransactionView;
import com.peerpay.error.ApiException;
import com.peerpay.security.CurrentUser;
import com.peerpay.security.JwtConfig;
import com.peerpay.security.RestAccessDeniedHandler;
import com.peerpay.security.RestAuthenticationEntryPoint;
import com.peerpay.security.SecurityConfig;
import com.peerpay.service.AccountService;
import com.peerpay.service.AdminService;
import com.peerpay.service.MoneyRequestService;
import com.peerpay.service.TransferOutcome;
import com.peerpay.service.TransferService;
import com.peerpay.service.UserQueryService;
import com.peerpay.testsupport.TestJwt;
import com.peerpay.testsupport.TestKeys;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Day 3 web layer with the REAL filter chain in front (services mocked): who may call which money route, what the
 * DTOs refuse, the Idempotency-Key header, replay status, IDOR answers passed through, and the response headers
 * (FR-31). Covers FR-20 to FR-25, FR-27, FR-29, FR-31 and threats T22, T23, T31, T35, T38, T39.
 */
@WebMvcTest(controllers = {TransferController.class, TopUpController.class, MoneyRequestController.class,
        AdminController.class, MeController.class}, properties = "peerpay.db-password=unit-test-value")
@EnableConfigurationProperties(AppProperties.class)
@Import({SecurityConfig.class, JwtConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        CurrentUser.class, JacksonConfig.class})
class MoneyControllersWebMvcTest {

    /** Architecture 1.8, character for character. */
    private static final String EXPECTED_CSP = "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; "
            + "object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'";
    private static final String KEY = "44444444-4444-4444-4444-444444444444";
    private static final TransactionView VIEW = new TransactionView(5, "TRANSFER", "OUT", "bob", null,
            new BigDecimal("25.00"), "<img src=x onerror=alert(1)>", Instant.parse("2026-12-08T12:00:00Z"), "COMPLETED");

    @Autowired MockMvc mvc;
    @MockBean TransferService transferService;
    @MockBean MoneyRequestService moneyRequestService;
    @MockBean AdminService adminService;
    @MockBean UserQueryService userQueryService;
    @MockBean AccountService accountService;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64);
    }

    private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, long id, String role) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + TestJwt.valid(id, role));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static final String SEND = "{\"recipientHandle\":\"bob\",\"amount\":\"25.00\",\"memo\":\"hi\"}";

    // ---- who may call (T22) ----

    static Stream<Arguments> moneyPosts() {
        return Stream.of(
                Arguments.of("/api/transfers", SEND),
                Arguments.of("/api/topups", "{\"amount\":\"10.00\"}"),
                Arguments.of("/api/requests", "{\"payerHandle\":\"bob\",\"amount\":\"5.00\"}"),
                Arguments.of("/api/requests/9/accept", ""),
                Arguments.of("/api/requests/9/decline", ""),
                Arguments.of("/api/requests/9/cancel", ""));
    }

    @ParameterizedTest
    @MethodSource("moneyPosts")
    void noTokenIs401AndAnAdminTokenIs403OnEveryMoneyRoute(String path, String body) throws Exception {
        mvc.perform(json(post(path).header("Idempotency-Key", KEY), body)).andExpect(status().isUnauthorized());
        mvc.perform(as(json(post(path).header("Idempotency-Key", KEY), body), 99, "ADMIN")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        verifyNoInteractions(transferService, moneyRequestService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/requests", "/api/me/transactions"})
    void listRoutesAreUserOnly(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(as(get(path), 99, "ADMIN")).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/admin/users/5/freeze", "/api/admin/users/5/unfreeze"})
    void aUserCannotFreezeAnyone(String path) throws Exception {
        mvc.perform(as(post(path), 7, "USER")).andExpect(status().isForbidden());
        mvc.perform(post(path)).andExpect(status().isUnauthorized());
        verifyNoInteractions(adminService);
    }

    @Test
    void aUserCannotReadTheAuditLog() throws Exception {
        mvc.perform(as(get("/api/admin/audit"), 7, "USER")).andExpect(status().isForbidden());
        verifyNoInteractions(adminService);
    }

    // ---- send ----

    @Test
    void aSendUsesTheTokenUserTheKeyAndTheBodyAndAnswers201WithMoneyAsAString() throws Exception {
        when(transferService.transfer(eq(7L), eq(UUID.fromString(KEY)), eq("bob"), eq(new BigDecimal("25.00")), eq("hi")))
                .thenReturn(new TransferOutcome(VIEW, false));

        mvc.perform(as(json(post("/api/transfers").header("Idempotency-Key", KEY), SEND), 7, "USER"))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Idempotent-Replay"))
                .andExpect(jsonPath("$.amount").value("25.00"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.memo").value("<img src=x onerror=alert(1)>")); // data, not markup: the API only returns text
    }

    @Test
    void aReplayIs200WithTheReplayHeader() throws Exception {
        when(transferService.transfer(anyLong(), any(), anyString(), any(), any())).thenReturn(new TransferOutcome(VIEW, true));

        mvc.perform(as(json(post("/api/transfers").header("Idempotency-Key", KEY), SEND), 7, "USER"))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replay", "true"))
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void theSenderAndABalanceInTheBodyAreIgnored() throws Exception {
        when(transferService.transfer(anyLong(), any(), anyString(), any(), any())).thenReturn(new TransferOutcome(VIEW, false));

        mvc.perform(as(json(post("/api/transfers").header("Idempotency-Key", KEY),
                "{\"recipientHandle\":\"bob\",\"amount\":\"25.00\",\"senderId\":1,\"balance\":\"999999.00\",\"userId\":1}"), 7, "USER"))
                .andExpect(status().isCreated());

        verify(transferService).transfer(eq(7L), any(), eq("bob"), eq(new BigDecimal("25.00")), eq(null)); // 7 = the token's user
    }

    @Test
    void theIdempotencyKeyHeaderIsRequiredAndMustBeAUuid() throws Exception {
        mvc.perform(as(json(post("/api/transfers"), SEND), 7, "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(as(json(post("/api/transfers").header("Idempotency-Key", "not-a-uuid"), SEND), 7, "USER"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(as(json(post("/api/topups"), "{\"amount\":\"10.00\"}"), 7, "USER")).andExpect(status().isBadRequest());
        mvc.perform(as(post("/api/requests/9/accept"), 7, "USER")).andExpect(status().isBadRequest());
        verifyNoInteractions(transferService);
    }

    static Stream<String> badSendBodies() {
        return Stream.of(
                "{\"recipientHandle\":\"bob\",\"amount\":\"0\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"0.00\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"-5.00\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"0.001\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"5000.01\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"12345678.00\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"abc\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":1e999999999}",
                "{\"recipientHandle\":\"bob\"}",
                "{\"amount\":\"5.00\"}",
                "{\"recipientHandle\":\"b\",\"amount\":\"5.00\"}",
                "{\"recipientHandle\":\"bob smith\",\"amount\":\"5.00\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"5.00\",\"memo\":\"nul\\u0000here\"}",
                "{\"recipientHandle\":\"bob\",\"amount\":\"5.00\",\"memo\":\"" + "x".repeat(281) + "\"}");
    }

    @ParameterizedTest
    @MethodSource("badSendBodies")
    void invalidSendBodiesAre400AndNeverReachTheService(String body) throws Exception {
        mvc.perform(as(json(post("/api/transfers").header("Idempotency-Key", KEY), body), 7, "USER"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        verifyNoInteractions(transferService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"recipientHandle\":\"bob\",\"amount\":\"0.01\"}", "{\"recipientHandle\":\"bob\",\"amount\":\"5000.00\"}",
            "{\"recipientHandle\":\"bob\",\"amount\":25}", "{\"recipientHandle\":\"bob\",\"amount\":\"25.5\"}"})
    void boundaryAndNumberFormsOfAValidAmountPass(String body) throws Exception {
        when(transferService.transfer(anyLong(), any(), anyString(), any(), any())).thenReturn(new TransferOutcome(VIEW, false));

        mvc.perform(as(json(post("/api/transfers").header("Idempotency-Key", KEY), body), 7, "USER")).andExpect(status().isCreated());
    }

    @Test
    void aMemoOf280CharactersPassesAndBusinessErrorsKeepTheirStatusAndCode() throws Exception {
        when(transferService.transfer(anyLong(), any(), anyString(), any(), any()))
                .thenThrow(new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_FUNDS", "You don't have enough balance for this payment."));

        mvc.perform(as(json(post("/api/transfers").header("Idempotency-Key", KEY),
                "{\"recipientHandle\":\"bob\",\"amount\":\"5.00\",\"memo\":\"" + "x".repeat(280) + "\"}"), 7, "USER"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"))
                .andExpect(jsonPath("$.correlationId").exists());
    }

    // ---- top-up ----

    @ParameterizedTest
    @ValueSource(strings = {"1000.01", "0.99", "0", "-1.00", "1.001", "abc"})
    void aTopUpOutsideTheRangeIs400(String amount) throws Exception {
        mvc.perform(as(json(post("/api/topups").header("Idempotency-Key", KEY), "{\"amount\":\"" + amount + "\"}"), 7, "USER"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(transferService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.00", "1000.00"})
    void aTopUpAtTheRangeEdgesIs201AndAClientBalanceFieldIsIgnored(String amount) throws Exception {
        when(transferService.topUp(eq(7L), eq(UUID.fromString(KEY)), eq(new BigDecimal(amount)))).thenReturn(new TransferOutcome(VIEW, false));

        mvc.perform(as(json(post("/api/topups").header("Idempotency-Key", KEY),
                "{\"amount\":\"" + amount + "\",\"balance\":\"1000000.00\"}"), 7, "USER")).andExpect(status().isCreated());
    }

    // ---- requests ----

    @Test
    void createRequestUsesTheTokenUserAndAnswers201() throws Exception {
        MoneyRequestView created = new MoneyRequestView(9, "OUTGOING", "bob", new BigDecimal("20.00"), "lunch", "PENDING", Instant.EPOCH);
        when(moneyRequestService.create(eq(7L), eq("bob"), eq(new BigDecimal("20.00")), eq("lunch"))).thenReturn(created);

        mvc.perform(as(json(post("/api/requests"), "{\"payerHandle\":\"bob\",\"amount\":\"20.00\",\"memo\":\"lunch\",\"requesterId\":1}"), 7, "USER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amount").value("20.00"));
    }

    @Test
    void createRequestValidatesLikeSend() throws Exception {
        mvc.perform(as(json(post("/api/requests"), "{\"payerHandle\":\"bob\",\"amount\":\"0.00\"}"), 7, "USER")).andExpect(status().isBadRequest());
        mvc.perform(as(json(post("/api/requests"), "{\"amount\":\"1.00\"}"), 7, "USER")).andExpect(status().isBadRequest());
        verifyNoInteractions(moneyRequestService);
    }

    @Test
    void listPassesTheBoxAndPageAndDefaultsToAll() throws Exception {
        when(moneyRequestService.list(eq(7L), anyString(), anyInt())).thenReturn(new PageResponse<>(List.of(), 0, false));

        mvc.perform(as(get("/api/requests"), 7, "USER")).andExpect(status().isOk());
        mvc.perform(as(get("/api/requests?box=incoming&page=2"), 7, "USER")).andExpect(status().isOk());

        verify(moneyRequestService).list(7, "all", 0);
        verify(moneyRequestService).list(7, "incoming", 2);
    }

    @Test
    void acceptNeedsAKeyAndAnotherUsersRequestIs404() throws Exception {
        when(transferService.acceptRequest(eq(7L), eq(9L), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));

        mvc.perform(as(post("/api/requests/9/accept").header("Idempotency-Key", KEY), 7, "USER"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void acceptSuccessIs201AndReplayIs200() throws Exception {
        when(transferService.acceptRequest(eq(7L), eq(9L), any())).thenReturn(new TransferOutcome(VIEW, false), new TransferOutcome(VIEW, true));

        mvc.perform(as(post("/api/requests/9/accept").header("Idempotency-Key", KEY), 7, "USER")).andExpect(status().isCreated());
        mvc.perform(as(post("/api/requests/9/accept").header("Idempotency-Key", KEY), 7, "USER"))
                .andExpect(status().isOk()).andExpect(header().string("Idempotent-Replay", "true"));
    }

    @Test
    void declineAndCancelUseThePathIdAndTheTokenUser() throws Exception {
        MoneyRequestView done = new MoneyRequestView(9, "INCOMING", "bob", new BigDecimal("20.00"), null, "DECLINED", Instant.EPOCH);
        when(moneyRequestService.decline(7, 9)).thenReturn(done);
        when(moneyRequestService.cancel(7, 9)).thenReturn(done);

        mvc.perform(as(post("/api/requests/9/decline"), 7, "USER")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DECLINED"));
        mvc.perform(as(post("/api/requests/9/cancel"), 7, "USER")).andExpect(status().isOk());
    }

    @Test
    void aNonNumericRequestIdIs400() throws Exception {
        mvc.perform(as(post("/api/requests/abc/decline"), 7, "USER")).andExpect(status().isBadRequest());
        verifyNoInteractions(moneyRequestService);
    }

    // ---- feed ----

    @Test
    void theFeedIsTheTokenUsersOwn() throws Exception {
        when(accountService.ownTransactions(7, 0)).thenReturn(new PageResponse<>(List.of(VIEW), 0, false));

        mvc.perform(as(get("/api/me/transactions"), 7, "USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].amount").value("25.00"))
                .andExpect(jsonPath("$.items[0].direction").value("OUT"));
    }

    // ---- admin ----

    @Test
    void anAdminFreezesAndUnfreezesWith204AndTheTargetFromThePath() throws Exception {
        mvc.perform(as(post("/api/admin/users/5/freeze"), 99, "ADMIN")).andExpect(status().isNoContent());
        mvc.perform(as(post("/api/admin/users/5/unfreeze"), 99, "ADMIN")).andExpect(status().isNoContent());

        verify(adminService).setFrozen(99, 5, true);
        verify(adminService).setFrozen(99, 5, false);
    }

    @Test
    void freezingAnAdminIs422() throws Exception {
        org.mockito.Mockito.doThrow(new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "TARGET_NOT_FREEZABLE", "That account can't be frozen."))
                .when(adminService).setFrozen(99, 99, true);

        mvc.perform(as(post("/api/admin/users/99/freeze"), 99, "ADMIN"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("TARGET_NOT_FREEZABLE"));
    }

    @Test
    void anAdminReadsTheAuditLogWithFilters() throws Exception {
        when(adminService.auditPage("FREEZE", "demo_admin", 1)).thenReturn(new PageResponse<>(
                List.of(new AuditView(1, Instant.EPOCH, "demo_admin", "FREEZE", "USER", 5L, "SUCCESS", null)), 1, false));

        mvc.perform(as(get("/api/admin/audit?action=FREEZE&actor=demo_admin&page=1"), 99, "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].action").value("FREEZE"))
                .andExpect(jsonPath("$.items[0].correlationId").doesNotExist());
    }

    // ---- headers (FR-31, T38, T39) ----

    @Test
    void everyResponseCarriesTheSecurityHeadersExactlyAsSpecified() throws Exception {
        for (var response : List.of(
                mvc.perform(get("/index.html")).andReturn().getResponse(),                    // a page
                mvc.perform(get("/api/me")).andReturn().getResponse(),                        // 401 from the filter chain
                mvc.perform(as(get("/api/admin/audit"), 7, "USER")).andReturn().getResponse(), // 403
                mvc.perform(as(get("/api/me/transactions"), 7, "USER")).andReturn().getResponse(), // 200 or controller answer
                mvc.perform(get("/api/unknown")).andReturn().getResponse())) {                 // deny-by-default
            assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(EXPECTED_CSP);
            assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
            assertThat(response.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
            assertThat(response.getHeader("X-Frame-Options")).isEqualTo("DENY");
            assertThat(response.getHeader("Cache-Control")).contains("no-store");
            assertThat(response.getHeader("Strict-Transport-Security")).isNull(); // plain HTTP: no HSTS
        }
    }

    @Test
    void thePolicyHasNoUnsafeInlineOrEval() {
        assertThat(EXPECTED_CSP).doesNotContain("unsafe-inline").doesNotContain("unsafe-eval");
    }

    @Test
    void theHomePageIsServedWithoutAToken() throws Exception {
        mvc.perform(get("/app.html")).andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }
}
