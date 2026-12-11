package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.peerpay.testsupport.TestJwt;
import com.peerpay.testsupport.TestKeys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** IDOR (T23) on a real database: two users with different balances each see only their own. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class AccountIdorIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired Environment environment;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64);
    }

    private long newUserWithBalance(String role, String balance) {
        String handle = TestData.uniqueHandle();
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role)
                VALUES (:h, 'Test', 'User', :e, :hash, :role)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", TestData.BCRYPT_SHAPED_HASH).addValue("role", role));
        long id = jdbc.queryForObject("SELECT id FROM app_user WHERE handle = :h", new MapSqlParameterSource("h", handle), Long.class);
        if ("USER".equals(role)) {
            jdbc.update("INSERT INTO account (user_id) VALUES (:id)", new MapSqlParameterSource("id", id));
            // The app role has no UPDATE on balance (Day 3 adds ledger code), so the OWNER sets it for this test.
            OwnerAccess.jdbc(environment).update("UPDATE account SET balance = :b::numeric WHERE user_id = :id",
                    new MapSqlParameterSource().addValue("b", balance).addValue("id", id));
        }
        return id;
    }

    private MvcResult getAccount(String token, String query) throws Exception {
        return mvc.perform(get("/api/me/account" + query).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andReturn();
    }

    @Test
    void eachUserSeesOnlyTheirOwnBalanceWhateverTheRequestSays() throws Exception {
        long alice = newUserWithBalance("USER", "12.34");
        long bob = newUserWithBalance("USER", "98.76");

        MvcResult aliceView = getAccount(TestJwt.valid(alice, "USER"), "");
        MvcResult bobView = getAccount(TestJwt.valid(bob, "USER"), "");
        // Asking for someone else's account by id: there is no such parameter, so it is ignored.
        MvcResult aliceAsksForBob = getAccount(TestJwt.valid(alice, "USER"), "?userId=" + bob + "&id=" + bob);

        assertThat(aliceView.getResponse().getContentAsString()).isEqualTo("{\"balance\":\"12.34\"}");
        assertThat(bobView.getResponse().getContentAsString()).isEqualTo("{\"balance\":\"98.76\"}");
        assertThat(aliceAsksForBob.getResponse().getContentAsString()).isEqualTo("{\"balance\":\"12.34\"}");
    }

    @Test
    void anAdminTokenIsRefusedOnTheAccountRoute() throws Exception {
        long admin = newUserWithBalance("ADMIN", null);

        assertThat(getAccount(TestJwt.valid(admin, "ADMIN"), "").getResponse().getStatus()).isEqualTo(403);
    }
}
