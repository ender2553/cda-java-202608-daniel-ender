package com.peerpay.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerpay.config.AppProperties;
import com.peerpay.config.JacksonConfig;
import com.peerpay.controller.AdminController;
import com.peerpay.controller.AuthController;
import com.peerpay.controller.MeController;
import com.peerpay.controller.UserSearchController;
import com.peerpay.domain.Account;
import com.peerpay.domain.Role;
import com.peerpay.dto.MeResponse;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.TokenResponse;
import com.peerpay.service.AccountService;
import com.peerpay.service.AdminService;
import com.peerpay.service.AuthService;
import com.peerpay.service.RegistrationService;
import com.peerpay.service.UserQueryService;
import com.peerpay.testsupport.TestJwt;
import com.peerpay.testsupport.TestKeys;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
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
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * The REAL filter chain, decoder and role mapping in front of the real controllers (services mocked).
 * Tokens are forged with a key generated for this test run (TestJwt, TestKeys). Covers FR-12, FR-14,
 * FR-15 and threats T17 to T19, T22, T23, T25, T42.
 */
@WebMvcTest(controllers = {AuthController.class, MeController.class, UserSearchController.class, AdminController.class},
        properties = "peerpay.db-password=unit-test-value")
@EnableConfigurationProperties(AppProperties.class) // the slice does not scan it; JwtConfig needs the JWT settings
@Import({SecurityConfig.class, JwtConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        CurrentUser.class, JacksonConfig.class})
class SecurityWebMvcTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AdminController adminController;
    @Autowired MeController meController;
    @MockBean UserQueryService userQueryService;
    @MockBean AdminService adminService;
    @MockBean AccountService accountService;
    @MockBean AuthService authService;
    @MockBean RegistrationService registrationService;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64);
    }

    private static MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private Map<String, Object> bodyWithoutCorrelationId(MvcResult result) throws Exception {
        Map<String, Object> body = mapper.readValue(result.getResponse().getContentAsString(), new TypeReference<>() { });
        body.remove("correlationId"); // differs per request by design; everything else must be identical
        return body;
    }

    // ---- 401: no token, and every kind of bad token, give the SAME answer (FR-12, T17, T18) ----

    static Stream<String> protectedGetRoutes() {
        return Stream.of("/api/me", "/api/me/account", "/api/me/transactions", "/api/users/search?q=ab", "/api/admin/users");
    }

    @ParameterizedTest
    @MethodSource("protectedGetRoutes")
    void noTokenIs401OnEveryProtectedRoute(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        verifyNoInteractions(userQueryService, accountService);
    }

    static Stream<Arguments> badTokens() {
        return Stream.of(
                Arguments.of("signed by another key", TestJwt.signedByAnotherKey(7, "USER")),
                Arguments.of("tampered: payload edited to ADMIN, old signature", TestJwt.payloadSwappedToAdmin(7)),
                Arguments.of("alg none", TestJwt.algNone(7, "ADMIN")),
                Arguments.of("HS512", TestJwt.hs512(7, "USER")),
                Arguments.of("wrong issuer", TestJwt.wrongIssuer(7, "USER")),
                Arguments.of("expired long ago", TestJwt.expiredSecondsAgo(7, "USER", 7200)),
                Arguments.of("expired 5 seconds ago (zero skew)", TestJwt.expiredSecondsAgo(7, "USER", 5)),
                Arguments.of("no exp", TestJwt.withoutExpiry(7, "USER")),
                Arguments.of("no sub", TestJwt.withoutSubject("USER")),
                Arguments.of("no roles", TestJwt.withoutRoles(7)),
                Arguments.of("garbage", "this.is.garbage"));
    }

    @ParameterizedTest(name = "{0} gives the same 401 as no token")
    @MethodSource("badTokens")
    void everyBadTokenGetsAnIdenticalBodyToNoToken(String label, String token) throws Exception {
        MvcResult noToken = mvc.perform(get("/api/me")).andReturn();

        MvcResult bad = mvc.perform(bearer(get("/api/me"), token))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer")) // no error="invalid_token" hint
                .andReturn();

        assertThat(bodyWithoutCorrelationId(bad)).isEqualTo(bodyWithoutCorrelationId(noToken));
        assertThat(bad.getResponse().getContentAsString()).doesNotContain(token);
        verifyNoInteractions(userQueryService);
    }

    @Test
    void aMalformedAuthorizationHeaderIsTheSame401() throws Exception {
        MvcResult noToken = mvc.perform(get("/api/me")).andReturn();

        for (String header : List.of("Bearer ", "Bearer", "Basic dXNlcjpwYXNz", "bearer-without-space", "Bearer a b")) {
            MvcResult result = mvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, header)).andReturn();
            assertThat(result.getResponse().getStatus()).as(header).isEqualTo(401);
            if (!header.startsWith("Basic") && !header.startsWith("bearer-")) {
                assertThat(bodyWithoutCorrelationId(result)).as(header).isEqualTo(bodyWithoutCorrelationId(noToken));
            }
        }
    }

    // ---- identity comes from the token only (FR-15, T23) ----

    @Test
    void theCallerIsTheTokenSubjectNeverARequestParameterOrHeader() throws Exception {
        when(userQueryService.me(7)).thenReturn(new MeResponse(7, "alice_01", "Alice", Role.USER, false));

        mvc.perform(bearer(get("/api/me").param("id", "99").param("userId", "99").header("X-User-Id", "99"),
                        TestJwt.valid(7, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.handle").value("alice_01"))
                .andExpect(jsonPath("$.email").doesNotExist());

        verify(userQueryService).me(7);
    }

    @Test
    void theBalanceIsLookedUpForTheTokenSubjectAndSentAsAString() throws Exception {
        when(accountService.ownAccount(7)).thenReturn(new Account(1, 7, new BigDecimal("12.50")));

        mvc.perform(bearer(get("/api/me/account").param("userId", "99").param("accountId", "1"), TestJwt.valid(7, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value("12.50"));

        verify(accountService).ownAccount(7);
    }

    @Test
    void anEmptyTransactionPageIsReturnedForAUser() throws Exception {
        when(accountService.ownTransactions(7, 0)).thenReturn(new PageResponse<>(List.of(), 0, false));

        mvc.perform(bearer(get("/api/me/transactions"), TestJwt.valid(7, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    // ---- 403: roles (FR-14, FR-19, T22, T25) ----

    @ParameterizedTest
    @ValueSource(strings = {"/api/admin/users", "/api/admin/users?q=x&page=1", "/api/admin/anything-else"})
    void aUserOnAnyAdminRouteIs403(String path) throws Exception {
        mvc.perform(bearer(get(path), TestJwt.valid(7, "USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.detail").value("You don't have permission to do that."))
                .andExpect(header().exists("X-Correlation-Id"));
        verifyNoInteractions(userQueryService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/me/account", "/api/me/transactions", "/api/users/search?q=ab"})
    void anAdminOnAccountAndSearchRoutesIs403(String path) throws Exception {
        mvc.perform(bearer(get(path), TestJwt.valid(1, "ADMIN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        verifyNoInteractions(accountService, userQueryService);
    }

    @Test
    void anAdminOnTheMoneyRoutesThatArriveOnDay3IsAlready403() throws Exception {
        String admin = TestJwt.valid(1, "ADMIN");

        mvc.perform(bearer(post("/api/transfers"), admin)).andExpect(status().isForbidden());
        mvc.perform(bearer(post("/api/topups"), admin)).andExpect(status().isForbidden());
        mvc.perform(bearer(get("/api/requests"), admin)).andExpect(status().isForbidden());
        mvc.perform(bearer(post("/api/requests/5/accept"), admin)).andExpect(status().isForbidden());
    }

    @Test
    void anAdminMayAskWhoTheyAreAndMayUseTheAdminList() throws Exception {
        when(userQueryService.me(1)).thenReturn(new MeResponse(1, "demo_admin", "Demo", Role.ADMIN, false));
        when(userQueryService.listUsers("", 0)).thenReturn(new PageResponse<>(List.of(), 0, false));

        mvc.perform(bearer(get("/api/me"), TestJwt.valid(1, "ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(bearer(get("/api/admin/users"), TestJwt.valid(1, "ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void searchReachesTheServiceForAUserWithTheRawQuery() throws Exception {
        when(userQueryService.searchHandles("50%_")).thenReturn(List.of());

        mvc.perform(bearer(get("/api/users/search").param("q", "50%_"), TestJwt.valid(7, "USER")))
                .andExpect(status().isOk());

        verify(userQueryService).searchHandles("50%_");
    }

    // ---- deny by default (T22) ----

    @ParameterizedTest
    @ValueSource(strings = {"/api/does-not-exist", "/api/admin2/users", "/api/me2", "/api/users", "/api"})
    void anUnlistedApiRouteIsDeniedForEveryone(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(bearer(get(path), TestJwt.valid(7, "USER"))).andExpect(status().isForbidden());
        mvc.perform(bearer(get(path), TestJwt.valid(1, "ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(bearer(post(path), TestJwt.valid(1, "ADMIN"))).andExpect(status().isForbidden());
    }

    @Test
    void aNonApiPathThatIsNotAStaticPageIsDeniedToo() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mvc.perform(post("/index.html")).andExpect(status().isUnauthorized());
    }

    // ---- open routes ----

    @ParameterizedTest
    @ValueSource(strings = {"/index.html", "/register.html", "/app.html", "/admin.html", "/js/api.js", "/css/app.css"})
    void staticPagesAndScriptsAreOpenToAnonymousVisitors(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());
    }

    @Test
    void loginAndRegisterAreOpenAndNeedNoCsrfToken() throws Exception {
        when(authService.login("alice_01", "correct-horse-battery")).thenReturn(new TokenResponse("tok", "Bearer", 900));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handle\":\"alice_01\",\"password\":\"correct-horse-battery\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("tok"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
        // Register is open too: the answer is a validation error from the controller, not a 401/403 from the chain.
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aStaleTokenSentToAnOpenRouteIsStill401WhichIsWhyApiJsNeverSendsOne() throws Exception {
        mvc.perform(bearer(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"handle\":\"a\",\"password\":\"b\"}"), TestJwt.expiredSecondsAgo(7, "USER", 3600)))
                .andExpect(status().isUnauthorized());
    }

    // ---- stateless, no CORS, headers (T19, T42) ----

    @Test
    void noSessionAndNoCookieIsEverCreated() throws Exception {
        MvcResult result = mvc.perform(bearer(get("/api/me"), TestJwt.valid(7, "USER"))).andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
        assertThat(result.getResponse().getCookies()).isEmpty();
    }

    @Test
    void thereIsNoCorsConfigurationAtAll() throws Exception {
        MvcResult preflight = mvc.perform(options("/api/me")
                .header(HttpHeaders.ORIGIN, "https://evil.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization")).andReturn();
        MvcResult cross = mvc.perform(bearer(get("/api/me").header(HttpHeaders.ORIGIN, "https://evil.example"),
                TestJwt.valid(7, "USER"))).andReturn();

        for (MvcResult result : List.of(preflight, cross)) {
            assertThat(result.getResponse().getHeaderNames())
                    .noneMatch(name -> name.toLowerCase().startsWith("access-control-"));
        }
        assertThat(preflight.getResponse().getStatus()).isGreaterThanOrEqualTo(400); // the browser would block the real call
    }

    @Test
    void springSecurityDefaultHeadersAreSent() throws Exception {
        mvc.perform(bearer(get("/api/me"), TestJwt.valid(7, "USER")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
    }

    // ---- the second lock: @PreAuthorize (T22) ----

    @Test
    @WithMockUser(roles = "USER")
    void preAuthorizeRefusesAUserEvenIfTheUrlRuleWereMissing() {
        assertThatThrownBy(() -> adminController.listUsers("", 0)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void preAuthorizeLetsAnAdminThroughAndRefusesAnAdminOnTheAccountRoute() {
        when(userQueryService.listUsers("", 0)).thenReturn(new PageResponse<>(List.of(), 0, false));

        assertThat(adminController.listUsers("", 0).items()).isEmpty();
        assertThatThrownBy(() -> meController.account()).isInstanceOf(AccessDeniedException.class);
        verify(userQueryService).listUsers(any(), org.mockito.ArgumentMatchers.anyInt());
    }
}
