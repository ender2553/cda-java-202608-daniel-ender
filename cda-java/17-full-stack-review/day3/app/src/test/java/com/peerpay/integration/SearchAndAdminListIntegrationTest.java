package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerpay.testsupport.TestJwt;
import com.peerpay.testsupport.TestKeys;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Handle search and the admin list against real PostgreSQL: LIKE escaping, USER rows only, result size, and
 * exactly which fields leave the server (FR-17, FR-18, T5, T24, T37). Every test uses its own random tag, so
 * rows left by earlier runs (the app role cannot delete) never interfere.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class SearchAndAdminListIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired NamedParameterJdbcTemplate jdbc;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64);
    }

    private static String tag() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8); // letters and digits only
    }

    private void insertUser(String handle, String email, String role) {
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role)
                VALUES (:h, 'Test', 'User', :e, :hash, :role)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", email)
                .addValue("hash", TestData.BCRYPT_SHAPED_HASH).addValue("role", role));
    }

    /** The backslash, spelled so no editor or shell can swallow it. */
    private static final String BACKSLASH = String.valueOf((char) 92);

    /** .param(...) sends the value exactly as given (no URL-template re-encoding), so "%", "_" and NUL arrive intact. */
    private MvcResult search(String q) throws Exception {
        return mvc.perform(get("/api/users/search").param("q", q)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TestJwt.valid(1, "USER"))).andReturn();
    }

    private MvcResult asUser(String path) throws Exception {
        return mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + TestJwt.valid(1, "USER"))).andReturn();
    }

    private MvcResult adminList(String q) throws Exception {
        return mvc.perform(get("/api/admin/users").param("q", q)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TestJwt.valid(1, "ADMIN"))).andReturn();
    }

    private MvcResult adminList(String q, int page) throws Exception {
        return mvc.perform(get("/api/admin/users").param("q", q).param("page", String.valueOf(page))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TestJwt.valid(1, "ADMIN"))).andReturn();
    }

    private MvcResult asAdmin(String path) throws Exception {
        return mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + TestJwt.valid(1, "ADMIN"))).andReturn();
    }

    private List<String> handles(MvcResult result) throws Exception {
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        List<String> handles = new ArrayList<>();
        mapper.readTree(result.getResponse().getContentAsString()).forEach(node -> handles.add(node.get("handle").asText()));
        return handles;
    }

    private List<String> adminHandles(MvcResult result) throws Exception {
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        List<String> handles = new ArrayList<>();
        mapper.readTree(result.getResponse().getContentAsString()).get("items").forEach(n -> handles.add(n.get("handle").asText()));
        return handles;
    }

    // ---- handle search (FR-17) ----

    @Test
    void underscoreAndPercentInTheSearchTextAreLiteralNotWildcards() throws Exception {
        String t = tag();
        insertUser(t + "x_1", TestData.emailFor(t + "x_1"), "USER");
        insertUser(t + "xz1", TestData.emailFor(t + "xz1"), "USER");

        assertThat(handles(search(t + "x_"))).containsExactly(t + "x_1"); // "_" matched only a real "_"
        assertThat(handles(search(t + "x%"))).isEmpty();               // "%" matches nothing
        assertThat(handles(search("%%"))).isEmpty();
        assertThat(handles(search(t + "x"))).containsExactlyInAnyOrder(t + "x_1", t + "xz1");
    }

    @Test
    void aBackslashInTheSearchTextIsAlsoLiteral() throws Exception {
        String t = tag();
        insertUser(t + "ab", TestData.emailFor(t + "ab"), "USER");

        assertThat(handles(search(t + BACKSLASH))).isEmpty();      // t + backslash
        assertThat(handles(search(BACKSLASH + BACKSLASH))).isEmpty();
    }

    @Test
    void searchIsAPrefixMatchIgnoringCase() throws Exception {
        String t = tag();
        insertUser(t + "Zed", TestData.emailFor(t + "Zed"), "USER");

        assertThat(handles(search(t.toUpperCase() + "ZE"))).containsExactly(t + "Zed");
        assertThat(handles(search(t.substring(1)))).isEmpty(); // a middle part is not a prefix
    }

    @Test
    void onlyUserRowsAreReturnedNeverAnAdmin() throws Exception {
        String t = tag();
        insertUser(t + "adm", TestData.emailFor(t + "adm"), "ADMIN");
        insertUser(t + "usr", TestData.emailFor(t + "usr"), "USER");

        assertThat(handles(search(t))).containsExactly(t + "usr");
    }

    @Test
    void atMostTenResultsAreReturned() throws Exception {
        String t = tag();
        IntStream.range(0, 12).forEach(i -> insertUser(t + "m" + (char) ('a' + i), TestData.emailFor(t + "m" + (char) ('a' + i)), "USER"));

        assertThat(handles(search(t + "m"))).hasSize(10);
    }

    @Test
    void aResultHasExactlyHandleFirstNameAndLastInitial() throws Exception {
        String t = tag();
        insertUser(t + "who", t + "who@example.test", "USER");

        MvcResult result = search(t);

        JsonNode only = mapper.readTree(result.getResponse().getContentAsString()).get(0);
        assertThat(only.fieldNames()).toIterable().containsExactlyInAnyOrder("handle", "firstName", "lastInitial");
        assertThat(only.get("firstName").asText()).isEqualTo("Test");
        assertThat(only.get("lastInitial").asText()).isEqualTo("U"); // "User" -> "U"
        assertThat(result.getResponse().getContentAsString()).doesNotContain("@example.test").doesNotContain("\"id\"").doesNotContain("User\"");
    }

    @Test
    void searchTextOutsideTwoToTwentyCharactersOrWithNulIsA400() throws Exception {
        for (String q : List.of("a", "", "a".repeat(21), "ab" + (char) 0, (char) 0 + "ab")) {
            MvcResult result = search(q);
            assertThat(result.getResponse().getStatus()).as("q=[%s]", q.length()).isEqualTo(400);
            assertThat(result.getResponse().getContentAsString()).contains("VALIDATION_FAILED");
        }
        assertThat(asUser("/api/users/search").getResponse().getStatus()).isEqualTo(400); // no q at all
    }

    // ---- admin list (FR-18) ----

    @Test
    void theAdminListNeverContainsAHashOrAPasswordField() throws Exception {
        String t = tag();
        insertUser(t + "lst", t + "lst@example.test", "USER");

        MvcResult result = adminList(t);

        String json = result.getResponse().getContentAsString();
        assertThat(json).doesNotContain("$2a$").doesNotContainIgnoringCase("password").doesNotContainIgnoringCase("hash");
        JsonNode item = mapper.readTree(json).get("items").get(0);
        assertThat(item.fieldNames()).toIterable().containsExactlyInAnyOrder(
                "id", "handle", "firstName", "lastName", "email", "role", "frozen", "createdAt");
        assertThat(item.get("email").asText()).isEqualTo(t + "lst@example.test");
        assertThat(item.get("role").asText()).isEqualTo("USER");
        assertThat(item.get("frozen").asBoolean()).isFalse();
        assertThat(item.get("createdAt").asText()).matches("\\d{4}-\\d{2}-\\d{2}T.*Z"); // ISO-8601 UTC
    }

    @Test
    void adminSearchEscapesPercentAndUnderscoreInHandleNameAndEmail() throws Exception {
        String t = tag();
        insertUser(t + "ua", "q_" + t + "@example.test", "USER");
        insertUser(t + "ub", "qz" + t + "@example.test", "USER");
        insertUser(t + "uc", "c%" + t + "@example.test", "USER");
        insertUser(t + "ud", "cc" + t + "@example.test", "USER");

        assertThat(adminHandles(adminList("q_" + t))).containsExactly(t + "ua");
        assertThat(adminHandles(adminList("c%" + t))).containsExactly(t + "uc");
    }

    @Test
    void adminSearchIsASubstringMatchOnHandleNameAndEmailIgnoringCase() throws Exception {
        String t = tag();
        insertUser(t + "ab", "mid" + t + "@example.test", "USER");

        assertThat(adminHandles(adminList(t.toUpperCase()))).containsExactly(t + "ab"); // inside handle and email
        assertThat(adminHandles(adminList("MID" + t))).containsExactly(t + "ab");             // inside email only
    }

    @Test
    void theAdminListIsPagedByTwentyWithHasNext() throws Exception {
        String t = tag();
        IntStream.range(0, 25).forEach(i -> insertUser(t + "p" + String.format("%02d", i), TestData.emailFor(t + "p" + String.format("%02d", i)), "USER"));

        JsonNode first = mapper.readTree(adminList(t, 0).getResponse().getContentAsString());
        JsonNode second = mapper.readTree(adminList(t, 1).getResponse().getContentAsString());

        assertThat(first.get("items")).hasSize(20);
        assertThat(first.get("hasNext").asBoolean()).isTrue();
        assertThat(first.get("page").asInt()).isZero();
        assertThat(second.get("items")).hasSize(5);
        assertThat(second.get("hasNext").asBoolean()).isFalse();
        assertThat(second.get("page").asInt()).isEqualTo(1);
    }

    @Test
    void aNegativePageIsClampedAndANonNumericPageOrAbsurdSearchIsA400() throws Exception {
        MvcResult clamped = adminList("", -4);
        assertThat(mapper.readTree(clamped.getResponse().getContentAsString()).get("page").asInt()).isZero();

        assertThat(asAdmin("/api/admin/users?page=abc").getResponse().getStatus()).isEqualTo(400);
        assertThat(adminList("x".repeat(101)).getResponse().getStatus()).isEqualTo(400);
        assertThat(adminList("a" + (char) 0 + "b").getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void aUserTokenCannotListUsersAndSearchNeedsAToken() throws Exception {
        assertThat(asUser("/api/admin/users").getResponse().getStatus()).isEqualTo(403);
        assertThat(mvc.perform(get("/api/users/search?q=ab")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }
}
