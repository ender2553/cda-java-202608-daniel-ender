package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerpay.integration.MoneyTestSupport.TestUser;
import com.peerpay.testsupport.TestJwt;
import com.peerpay.testsupport.TestKeys;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * The whole money feature over HTTP against real PostgreSQL (peerpay_test) as peerpay_app. Users start at 0.00 (as the
 * seed does), so every test funds them through the top-up endpoint first. FR-20 to FR-29, threats T27 to T40.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class MoneyFlowIntegrationTest {

    private static final String MEMO = "<img src=x onerror=alert(1)>";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired NamedParameterJdbcTemplate jdbc;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64);
    }

    // ---- helpers ----

    private TestUser user() {
        return MoneyTestSupport.newUser(jdbc, "USER");
    }

    private MockHttpServletResponse call(MockHttpServletRequestBuilder request, TestUser who, String role, String body, UUID key) throws Exception {
        MockHttpServletRequestBuilder built = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + TestJwt.valid(who.id(), role));
        if (key != null) {
            built.header("Idempotency-Key", key.toString());
        }
        if (body != null) {
            built.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(built).andReturn().getResponse();
    }

    private JsonNode json(MockHttpServletResponse response) throws Exception {
        return mapper.readTree(response.getContentAsString());
    }

    private MockHttpServletResponse topUp(TestUser who, String amount, UUID key) throws Exception {
        return call(post("/api/topups"), who, "USER", "{\"amount\":\"" + amount + "\"}", key);
    }

    private MockHttpServletResponse send(TestUser from, String to, String amount, String memo, UUID key) throws Exception {
        String body = mapper.writeValueAsString(memo == null
                ? Map.of("recipientHandle", to, "amount", amount)
                : Map.of("recipientHandle", to, "amount", amount, "memo", memo));
        return call(post("/api/transfers"), from, "USER", body, key);
    }

    private TestUser funded(String amount) throws Exception {
        TestUser user = user();
        assertThat(topUp(user, amount, UUID.randomUUID()).getStatus()).isEqualTo(201);
        return user;
    }

    private long count(String sql, MapSqlParameterSource params) {
        return jdbc.queryForObject(sql, params, Long.class);
    }

    private long auditCount(long actorId, String action, String outcome) {
        return count("SELECT count(*) FROM audit_event WHERE actor_user_id = :id AND action = :a AND outcome = :o",
                new MapSqlParameterSource().addValue("id", actorId).addValue("a", action).addValue("o", outcome));
    }

    private void assertLedgerMatchesBalance(TestUser... users) {
        for (TestUser u : users) {
            assertThat(MoneyTestSupport.balanceOf(jdbc, u.id())).isEqualByComparingTo(MoneyTestSupport.ledgerBalanceOf(jdbc, u.id()));
        }
    }

    // ---- top-up (FR-20) ----

    @Test
    void aNewUserStartsAtZeroAndATopUpCreditsOnlyThroughTheLedger() throws Exception {
        TestUser alice = user();
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("0.00");

        MockHttpServletResponse response = topUp(alice, "50.00", UUID.randomUUID());

        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(json(response).get("type").asText()).isEqualTo("TOPUP");
        assertThat(json(response).get("sourceLabel").asText()).isEqualTo("Demo Bank (simulated)");
        assertThat(json(response).get("amount").asText()).isEqualTo("50.00");
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("50.00");
        assertThat(auditCount(alice.id(), "TOPUP", "SUCCESS")).isEqualTo(1);
        assertLedgerMatchesBalance(alice);
    }

    @Test
    void aClientSentBalanceIsIgnoredAndTheRangeAndDailyCapAreEnforced() throws Exception {
        TestUser alice = user();
        MockHttpServletResponse tampered = call(post("/api/topups"), alice, "USER", "{\"amount\":\"10.00\",\"balance\":\"999999.00\"}", UUID.randomUUID());
        assertThat(tampered.getStatus()).isEqualTo(201);
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("10.00");

        assertThat(topUp(alice, "1000.01", UUID.randomUUID()).getStatus()).isEqualTo(400);
        assertThat(topUp(alice, "0.99", UUID.randomUUID()).getStatus()).isEqualTo(400);

        assertThat(topUp(alice, "1000.00", UUID.randomUUID()).getStatus()).isEqualTo(201);   // 1010 in 24h
        assertThat(topUp(alice, "990.00", UUID.randomUUID()).getStatus()).isEqualTo(201);    // 2000.00: exactly the cap
        MockHttpServletResponse over = topUp(alice, "1.00", UUID.randomUUID());               // 2001.00
        assertThat(over.getStatus()).isEqualTo(422);
        assertThat(json(over).get("code").asText()).isEqualTo("TOPUP_LIMIT_EXCEEDED");
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("2000.00");
        assertThat(auditCount(alice.id(), "TOPUP", "FAILURE")).isEqualTo(1);
        assertLedgerMatchesBalance(alice);
    }

    // ---- send, feed, memo as text (FR-21, FR-26, T38) ----

    @Test
    void aSendMovesMoneyOnceAndTheFeedReturnsTheMemoAsPlainTextForBothSides() throws Exception {
        TestUser alice = funded("500.00");
        TestUser bob = user();

        MockHttpServletResponse sent = send(alice, bob.handle(), "25.00", MEMO, UUID.randomUUID());

        assertThat(sent.getStatus()).isEqualTo(201);
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("475.00");
        assertThat(MoneyTestSupport.balanceOf(jdbc, bob.id())).isEqualByComparingTo("25.00");
        JsonNode aliceFeed = json(call(get("/api/me/transactions"), alice, "USER", null, null)).get("items");
        JsonNode bobFeed = json(call(get("/api/me/transactions"), bob, "USER", null, null)).get("items");
        assertThat(aliceFeed.get(0).get("direction").asText()).isEqualTo("OUT");
        assertThat(aliceFeed.get(0).get("counterpartyHandle").asText()).isEqualTo(bob.handle());
        assertThat(aliceFeed.get(0).get("memo").asText()).isEqualTo(MEMO);
        assertThat(bobFeed.get(0).get("direction").asText()).isEqualTo("IN");
        assertThat(bobFeed.get(0).get("counterpartyHandle").asText()).isEqualTo(alice.handle());
        assertThat(bobFeed).hasSize(1);
        assertThat(auditCount(alice.id(), "TRANSFER", "SUCCESS")).isEqualTo(1);
        assertLedgerMatchesBalance(alice, bob);
    }

    @Test
    void theFeedShowsOnlyTheCallersOwnRowsNewestFirstAndPages() throws Exception {
        TestUser alice = funded("900.00");
        TestUser bob = user();
        TestUser carol = funded("10.00");
        for (int i = 0; i < 21; i++) {
            assertThat(send(alice, bob.handle(), "1.00", "n" + i, UUID.randomUUID()).getStatus()).isEqualTo(201);
        }

        JsonNode page0 = json(call(get("/api/me/transactions?page=0"), bob, "USER", null, null));
        JsonNode page1 = json(call(get("/api/me/transactions?page=1"), bob, "USER", null, null));

        assertThat(page0.get("items")).hasSize(20);
        assertThat(page0.get("hasNext").asBoolean()).isTrue();
        assertThat(page0.get("items").get(0).get("memo").asText()).isEqualTo("n20");
        assertThat(page1.get("items")).hasSize(1);
        assertThat(page1.get("hasNext").asBoolean()).isFalse();
        JsonNode carolFeed = json(call(get("/api/me/transactions"), carol, "USER", null, null)).get("items");
        assertThat(carolFeed).hasSize(1); // only her own top-up: nothing of alice and bob leaks
    }

    @Test
    void rejectedSendsChangeNothingAndAreAuditedAsFailures() throws Exception {
        TestUser alice = funded("100.00");
        TestUser bob = user();

        assertThat(send(alice, bob.handle(), "100.01", null, UUID.randomUUID()).getStatus()).isEqualTo(422);        // over balance
        assertThat(send(alice, alice.handle(), "5.00", null, UUID.randomUUID()).getStatus()).isEqualTo(422);        // self
        assertThat(send(alice, "nobody_" + UUID.randomUUID().toString().substring(0, 8), "5.00", null, UUID.randomUUID()).getStatus()).isEqualTo(404);
        for (String bad : new String[] {"0", "-5.00", "0.001", "5000.01"}) {
            assertThat(send(alice, bob.handle(), bad, null, UUID.randomUUID()).getStatus()).isEqualTo(400);
        }

        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("100.00");
        assertThat(MoneyTestSupport.balanceOf(jdbc, bob.id())).isEqualByComparingTo("0.00");
        assertThat(auditCount(alice.id(), "TRANSFER", "FAILURE")).isEqualTo(3);
        assertThat(count("SELECT count(*) FROM audit_event WHERE actor_user_id = :id AND reason_code IN ('INSUFFICIENT_FUNDS','SELF_TRANSFER','NOT_FOUND')",
                new MapSqlParameterSource("id", alice.id()))).isEqualTo(3);
        assertLedgerMatchesBalance(alice, bob);
    }

    @Test
    void anAdminHasNoAccountAndCannotMoveMoney() throws Exception {
        TestUser admin = MoneyTestSupport.newUser(jdbc, "ADMIN");
        TestUser bob = user();

        assertThat(call(post("/api/topups"), admin, "ADMIN", "{\"amount\":\"5.00\"}", UUID.randomUUID()).getStatus()).isEqualTo(403);
        assertThat(call(post("/api/transfers"), admin, "ADMIN",
                "{\"recipientHandle\":\"" + bob.handle() + "\",\"amount\":\"5.00\"}", UUID.randomUUID()).getStatus()).isEqualTo(403);
        assertThat(send(bob, admin.handle(), "5.00", null, UUID.randomUUID()).getStatus()).isEqualTo(404); // an admin is never a recipient
    }

    // ---- idempotency (FR-22) ----

    @Test
    void theSameKeyReplaysTheOriginalWithNoNewMoneyOrAudit() throws Exception {
        TestUser alice = funded("100.00");
        TestUser bob = user();
        UUID key = UUID.randomUUID();
        MockHttpServletResponse first = send(alice, bob.handle(), "30.00", "once", key);

        MockHttpServletResponse second = send(alice, bob.handle(), "30.00", "once", key);

        assertThat(first.getStatus()).isEqualTo(201);
        assertThat(second.getStatus()).isEqualTo(200);
        assertThat(second.getHeader("Idempotent-Replay")).isEqualTo("true");
        assertThat(json(second)).isEqualTo(json(first));
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("70.00");
        assertThat(auditCount(alice.id(), "TRANSFER", "SUCCESS")).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM ledger_transaction WHERE sender_account_id = (SELECT id FROM account WHERE user_id = :id)",
                new MapSqlParameterSource("id", alice.id()))).isEqualTo(1);
    }

    @Test
    void aReplayStillWorksAfterTheRecipientWasFrozenBecauseTheKeyIsClaimedFirst() throws Exception {
        TestUser admin = MoneyTestSupport.newUser(jdbc, "ADMIN");
        TestUser alice = funded("100.00");
        TestUser bob = user();
        UUID key = UUID.randomUUID();
        assertThat(send(alice, bob.handle(), "10.00", null, key).getStatus()).isEqualTo(201);
        assertThat(call(post("/api/admin/users/" + bob.id() + "/freeze"), admin, "ADMIN", null, null).getStatus()).isEqualTo(204);

        assertThat(send(alice, bob.handle(), "10.00", null, key).getStatus()).isEqualTo(200);                 // replay, not 422
        assertThat(send(alice, bob.handle(), "10.00", null, UUID.randomUUID()).getStatus()).isEqualTo(422);   // a new send is refused
    }

    @Test
    void theSameKeyWithADifferentBodyIs409AndMovesNothing() throws Exception {
        TestUser alice = funded("100.00");
        TestUser bob = user();
        UUID key = UUID.randomUUID();
        assertThat(send(alice, bob.handle(), "10.00", null, key).getStatus()).isEqualTo(201);

        MockHttpServletResponse reused = send(alice, bob.handle(), "11.00", null, key);

        assertThat(reused.getStatus()).isEqualTo(409);
        assertThat(json(reused).get("code").asText()).isEqualTo("IDEMPOTENCY_KEY_REUSED");
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("90.00");
        assertThat(topUp(alice, "10.00", key).getStatus()).isEqualTo(409); // the same key for another operation is also a reuse
    }

    @Test
    void aFailedAttemptDoesNotBurnTheKey() throws Exception {
        TestUser alice = funded("20.00");
        TestUser bob = user();
        UUID key = UUID.randomUUID();
        assertThat(send(alice, bob.handle(), "50.00", null, key).getStatus()).isEqualTo(422);
        assertThat(count("SELECT count(*) FROM idempotency_key WHERE user_id = :id AND idem_key = CAST(:k AS uuid)",
                new MapSqlParameterSource().addValue("id", alice.id()).addValue("k", key.toString()))).isZero(); // rolled back with the work

        assertThat(topUp(alice, "100.00", UUID.randomUUID()).getStatus()).isEqualTo(201);
        MockHttpServletResponse retry = send(alice, bob.handle(), "50.00", null, key); // same key, same body

        assertThat(retry.getStatus()).isEqualTo(201); // a real payment, not a replay of the failure
        assertThat(MoneyTestSupport.balanceOf(jdbc, bob.id())).isEqualByComparingTo("50.00");
    }

    @Test
    void oneUsersKeyDoesNotCollideWithAnotherUsersKey() throws Exception {
        TestUser alice = funded("100.00");
        TestUser carol = funded("100.00");
        TestUser bob = user();
        UUID shared = UUID.randomUUID();

        assertThat(send(alice, bob.handle(), "5.00", null, shared).getStatus()).isEqualTo(201);
        assertThat(send(carol, bob.handle(), "7.00", null, shared).getStatus()).isEqualTo(201); // the key is scoped to the user
        assertThat(MoneyTestSupport.balanceOf(jdbc, bob.id())).isEqualByComparingTo("12.00");
    }

    // ---- requests (FR-23 to FR-25, T35) ----

    private long createRequest(TestUser requester, String payerHandle, String amount) throws Exception {
        MockHttpServletResponse response = call(post("/api/requests"), requester, "USER",
                "{\"payerHandle\":\"" + payerHandle + "\",\"amount\":\"" + amount + "\",\"memo\":\"lunch\"}", null);
        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(json(response).get("status").asText()).isEqualTo("PENDING");
        return json(response).get("id").asLong();
    }

    @Test
    void onlyTheNamedPayerCanAcceptAndAcceptingTwiceMovesMoneyOnce() throws Exception {
        TestUser requester = user();
        TestUser payer = funded("100.00");
        TestUser outsider = funded("100.00");
        long id = createRequest(requester, payer.handle(), "20.00");

        // requester and a third user: 404, nothing moves (T35)
        assertThat(call(post("/api/requests/" + id + "/accept"), requester, "USER", null, UUID.randomUUID()).getStatus()).isEqualTo(404);
        assertThat(call(post("/api/requests/" + id + "/accept"), outsider, "USER", null, UUID.randomUUID()).getStatus()).isEqualTo(404);
        assertThat(call(post("/api/requests/" + id + "/decline"), outsider, "USER", null, null).getStatus()).isEqualTo(404);
        assertThat(call(post("/api/requests/" + id + "/cancel"), outsider, "USER", null, null).getStatus()).isEqualTo(404);
        assertThat(MoneyTestSupport.balanceOf(jdbc, payer.id())).isEqualByComparingTo("100.00");

        UUID key = UUID.randomUUID();
        MockHttpServletResponse accepted = call(post("/api/requests/" + id + "/accept"), payer, "USER", null, key);
        assertThat(accepted.getStatus()).isEqualTo(201);
        assertThat(json(accepted).get("direction").asText()).isEqualTo("OUT");
        assertThat(json(accepted).get("memo").asText()).isEqualTo("lunch");
        MockHttpServletResponse replay = call(post("/api/requests/" + id + "/accept"), payer, "USER", null, key);
        assertThat(replay.getStatus()).isEqualTo(200);
        assertThat(replay.getHeader("Idempotent-Replay")).isEqualTo("true");
        assertThat(call(post("/api/requests/" + id + "/accept"), payer, "USER", null, UUID.randomUUID()).getStatus()).isEqualTo(409); // new key: status guard

        assertThat(MoneyTestSupport.balanceOf(jdbc, payer.id())).isEqualByComparingTo("80.00");
        assertThat(MoneyTestSupport.balanceOf(jdbc, requester.id())).isEqualByComparingTo("20.00");
        assertThat(count("SELECT count(*) FROM ledger_transaction WHERE request_id = :id", new MapSqlParameterSource("id", id))).isEqualTo(1);
        assertThat(auditCount(payer.id(), "REQUEST_ACCEPTED", "SUCCESS")).isEqualTo(1);
        assertThat(call(post("/api/requests/" + id + "/decline"), payer, "USER", null, null).getStatus()).isEqualTo(409);
        assertLedgerMatchesBalance(payer, requester);
    }

    @Test
    void declineCancelAndTheStateMachineAreSingleUse() throws Exception {
        TestUser requester = user();
        TestUser payer = user();
        long declined = createRequest(requester, payer.handle(), "5.00");
        long cancelled = createRequest(requester, payer.handle(), "6.00");

        assertThat(json(call(post("/api/requests/" + declined + "/decline"), payer, "USER", null, null)).get("status").asText()).isEqualTo("DECLINED");
        assertThat(call(post("/api/requests/" + declined + "/decline"), payer, "USER", null, null).getStatus()).isEqualTo(409);
        assertThat(call(post("/api/requests/" + cancelled + "/decline"), requester, "USER", null, null).getStatus()).isEqualTo(404); // requester is not the payer
        assertThat(json(call(post("/api/requests/" + cancelled + "/cancel"), requester, "USER", null, null)).get("status").asText()).isEqualTo("CANCELLED");
        assertThat(call(post("/api/requests/" + cancelled + "/cancel"), requester, "USER", null, null).getStatus()).isEqualTo(409);
        assertThat(call(post("/api/requests/" + cancelled + "/accept"), payer, "USER", null, UUID.randomUUID()).getStatus()).isEqualTo(409);
        assertThat(auditCount(payer.id(), "REQUEST_DECLINED", "SUCCESS")).isEqualTo(1);
        assertThat(auditCount(requester.id(), "REQUEST_CANCELLED", "SUCCESS")).isEqualTo(1);
        assertThat(auditCount(requester.id(), "REQUEST_CREATED", "SUCCESS")).isEqualTo(2);
    }

    @Test
    void requestListsShowOnlyYourOwnRequestsAndRulesAreEnforced() throws Exception {
        TestUser a = user();
        TestUser b = user();
        TestUser c = user();
        long id = createRequest(a, b.handle(), "5.00");

        assertThat(json(call(get("/api/requests?box=incoming"), b, "USER", null, null)).get("items")).hasSize(1);
        assertThat(json(call(get("/api/requests?box=incoming"), a, "USER", null, null)).get("items")).isEmpty();
        assertThat(json(call(get("/api/requests?box=outgoing"), a, "USER", null, null)).get("items").get(0).get("id").asLong()).isEqualTo(id);
        assertThat(json(call(get("/api/requests?box=all"), c, "USER", null, null)).get("items")).isEmpty(); // a third user sees nothing
        assertThat(call(get("/api/requests?box=everything"), a, "USER", null, null).getStatus()).isEqualTo(400);

        assertThat(call(post("/api/requests"), a, "USER", "{\"payerHandle\":\"" + a.handle() + "\",\"amount\":\"5.00\"}", null).getStatus()).isEqualTo(422);
        assertThat(call(post("/api/requests"), a, "USER", "{\"payerHandle\":\"nobody_zz\",\"amount\":\"5.00\"}", null).getStatus()).isEqualTo(404);
    }

    // ---- freeze (FR-27, T36, T37) ----

    @Test
    void aFreezeBlocksMoneyActionsImmediatelyEvenWithALiveTokenAndViewingStillWorks() throws Exception {
        TestUser admin = MoneyTestSupport.newUser(jdbc, "ADMIN");
        TestUser alice = funded("100.00");
        TestUser bob = funded("100.00");
        long pending = createRequest(bob, alice.handle(), "5.00");

        assertThat(call(post("/api/admin/users/" + alice.id() + "/freeze"), admin, "ADMIN", null, null).getStatus()).isEqualTo(204);

        MockHttpServletResponse[] blockedCalls = {
                send(alice, bob.handle(), "5.00", null, UUID.randomUUID()),
                topUp(alice, "5.00", UUID.randomUUID()),
                call(post("/api/requests"), alice, "USER", "{\"payerHandle\":\"" + bob.handle() + "\",\"amount\":\"5.00\"}", null),
                call(post("/api/requests/" + pending + "/accept"), alice, "USER", null, UUID.randomUUID())};
        for (MockHttpServletResponse blocked : blockedCalls) {
            assertThat(blocked.getStatus()).isEqualTo(403);
            assertThat(json(blocked).get("code").asText()).isEqualTo("ACCOUNT_FROZEN");
        }
        MockHttpServletResponse toFrozen = send(bob, alice.handle(), "5.00", null, UUID.randomUUID());
        assertThat(toFrozen.getStatus()).isEqualTo(422);
        assertThat(json(toFrozen).get("code").asText()).isEqualTo("RECIPIENT_FROZEN");
        assertThat(call(post("/api/requests"), bob, "USER", "{\"payerHandle\":\"" + alice.handle() + "\",\"amount\":\"5.00\"}", null).getStatus()).isEqualTo(422);
        assertThat(call(get("/api/me/transactions"), alice, "USER", null, null).getStatus()).isEqualTo(200);
        assertThat(call(get("/api/me/account"), alice, "USER", null, null).getStatus()).isEqualTo(200);
        assertThat(call(post("/api/requests/" + pending + "/decline"), alice, "USER", null, null).getStatus()).isEqualTo(200); // decline stays allowed
        assertThat(MoneyTestSupport.balanceOf(jdbc, alice.id())).isEqualByComparingTo("100.00");

        assertThat(call(post("/api/admin/users/" + alice.id() + "/unfreeze"), admin, "ADMIN", null, null).getStatus()).isEqualTo(204);
        assertThat(send(alice, bob.handle(), "5.00", null, UUID.randomUUID()).getStatus()).isEqualTo(201);
        assertThat(auditCount(admin.id(), "FREEZE", "SUCCESS")).isEqualTo(1);
        assertThat(auditCount(admin.id(), "UNFREEZE", "SUCCESS")).isEqualTo(1);
    }

    @Test
    void anAdminCannotBeFrozenAndAMissingUserIs404() throws Exception {
        TestUser admin = MoneyTestSupport.newUser(jdbc, "ADMIN");

        MockHttpServletResponse self = call(post("/api/admin/users/" + admin.id() + "/freeze"), admin, "ADMIN", null, null);
        assertThat(self.getStatus()).isEqualTo(422);
        assertThat(json(self).get("code").asText()).isEqualTo("TARGET_NOT_FREEZABLE");
        assertThat(call(post("/api/admin/users/9223372036854775000/freeze"), admin, "ADMIN", null, null).getStatus()).isEqualTo(404);
    }

    // ---- audit view (FR-29) ----

    @Test
    void theAuditViewFiltersByActionAndActorAndHoldsNoSecrets() throws Exception {
        TestUser admin = MoneyTestSupport.newUser(jdbc, "ADMIN");
        TestUser alice = funded("100.00");
        TestUser bob = user();
        send(alice, bob.handle(), "5.00", "audit me", UUID.randomUUID());
        send(alice, bob.handle(), "5000.00", null, UUID.randomUUID()); // fails: insufficient funds

        JsonNode byActor = json(call(get("/api/admin/audit?actor=" + alice.handle().toUpperCase()), admin, "ADMIN", null, null));
        assertThat(byActor.get("items")).hasSize(3); // top-up, transfer success, transfer failure (the handle match ignores case)
        JsonNode transfers = json(call(get("/api/admin/audit?action=TRANSFER&actor=" + alice.handle()), admin, "ADMIN", null, null)).get("items");
        assertThat(transfers).hasSize(2);
        assertThat(transfers.get(0).get("outcome").asText()).isEqualTo("FAILURE"); // newest first
        assertThat(transfers.get(0).get("reasonCode").asText()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(transfers.toString()).doesNotContain("audit me").doesNotContain("correlation").doesNotContain("password");

        assertThat(call(get("/api/admin/audit?action=NOPE"), admin, "ADMIN", null, null).getStatus()).isEqualTo(400);
        assertThat(call(get("/api/admin/audit"), alice, "USER", null, null).getStatus()).isEqualTo(403);
    }

    // ---- the database is the last line of defence (T27, T31) ----

    @Test
    void theDatabaseRefusesWhatTheApplicationShouldAlreadyHaveRefused() throws Exception {
        TestUser alice = funded("10.00");
        TestUser bob = user();
        Long a = jdbc.queryForObject("SELECT id FROM account WHERE user_id = :id", new MapSqlParameterSource("id", alice.id()), Long.class);
        Long b = jdbc.queryForObject("SELECT id FROM account WHERE user_id = :id", new MapSqlParameterSource("id", bob.id()), Long.class);
        String insert = "INSERT INTO ledger_transaction (type, sender_account_id, recipient_account_id, amount) VALUES ('TRANSFER', :s, :r, :amt)";

        assertThatThrownBy(() -> jdbc.update(insert, new MapSqlParameterSource().addValue("s", a).addValue("r", a).addValue("amt", new BigDecimal("1.00"))))
                .isInstanceOf(DataAccessException.class); // pay yourself
        assertThatThrownBy(() -> jdbc.update(insert, new MapSqlParameterSource().addValue("s", a).addValue("r", b).addValue("amt", new BigDecimal("5000.01"))))
                .isInstanceOf(DataAccessException.class); // too large
        assertThatThrownBy(() -> jdbc.update(insert, new MapSqlParameterSource().addValue("s", a).addValue("r", b).addValue("amt", new BigDecimal("-1.00"))))
                .isInstanceOf(DataAccessException.class); // negative
        assertThatThrownBy(() -> jdbc.update("UPDATE account SET balance = -0.01 WHERE id = :id", new MapSqlParameterSource("id", a)))
                .isInstanceOf(DataAccessException.class); // overdraft
        assertThatThrownBy(() -> jdbc.update("UPDATE ledger_transaction SET amount = 1.00 WHERE false", new MapSqlParameterSource()))
                .isInstanceOf(DataAccessException.class); // ledger rows are never edited
    }
}
