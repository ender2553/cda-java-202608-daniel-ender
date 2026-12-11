package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.peerpay.error.ApiException;
import com.peerpay.integration.MoneyTestSupport.TestUser;
import com.peerpay.service.TransferOutcome;
import com.peerpay.service.TransferService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * The races (NFR-08, T29, T30, T33, T28), against real PostgreSQL as peerpay_app. Fixed N (six threads), and every
 * assertion is an INVARIANT (no overdraft, money conserved, one transfer per key), never a timing. The threads call
 * TransferService directly, so each one is a real transaction on its own pooled connection.
 */
@SpringBootTest
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class MoneyConcurrencyIntegrationTest {

    private static final int THREADS = 6;

    @Autowired TransferService transferService;
    @Autowired NamedParameterJdbcTemplate jdbc;

    /** Runs all tasks at the same moment (a start gate) and returns each one's result or thrown exception. */
    private <T> List<Object> race(List<Callable<T>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            CountDownLatch ready = new CountDownLatch(tasks.size());
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    try {
                        return task.call();
                    } catch (Exception e) {
                        return e;
                    }
                }));
            }
            assertThat(ready.await(30, TimeUnit.SECONDS)).isTrue();
            go.countDown();
            List<Object> results = new ArrayList<>();
            for (Future<Object> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    private TestUser funded(String amount) {
        TestUser user = MoneyTestSupport.newUser(jdbc, "USER");
        BigDecimal remaining = new BigDecimal(amount);
        BigDecimal chunk = new BigDecimal("1000.00");
        while (remaining.signum() > 0) { // top-ups are at most 1,000 each
            BigDecimal part = remaining.min(chunk);
            transferService.topUp(user.id(), UUID.randomUUID(), part);
            remaining = remaining.subtract(part);
        }
        return user;
    }

    private BigDecimal balance(TestUser user) {
        return MoneyTestSupport.balanceOf(jdbc, user.id());
    }

    private static boolean isInsufficientFunds(Object result) {
        return result instanceof ApiException e && e.code().equals("INSUFFICIENT_FUNDS");
    }

    @Test
    void sixParallelSendsFromOneSenderNeverOverdrawAndExactlyTheAffordableOnesSucceed() throws Exception {
        TestUser sender = funded("1000.00");
        List<TestUser> recipients = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            recipients.add(MoneyTestSupport.newUser(jdbc, "USER"));
        }
        List<Callable<TransferOutcome>> tasks = new ArrayList<>();
        for (TestUser recipient : recipients) { // six different keys, 300.00 each: only three fit in 1,000.00
            tasks.add(() -> transferService.transfer(sender.id(), UUID.randomUUID(), recipient.handle(), new BigDecimal("300.00"), null));
        }

        List<Object> results = race(tasks);

        long succeeded = results.stream().filter(r -> r instanceof TransferOutcome).count();
        long refused = results.stream().filter(MoneyConcurrencyIntegrationTest::isInsufficientFunds).count();
        assertThat(succeeded).isEqualTo(3);
        assertThat(refused).isEqualTo(3);
        assertThat(balance(sender)).isEqualByComparingTo("100.00"); // never negative
        assertThat(MoneyTestSupport.ledgerBalanceOf(jdbc, sender.id())).isEqualByComparingTo("100.00");
        BigDecimal received = BigDecimal.ZERO;
        for (TestUser recipient : recipients) {
            received = received.add(balance(recipient));
        }
        assertThat(received).isEqualByComparingTo("900.00"); // money conserved
    }

    @Test
    void twoSendsTogetherOverTheBalanceLetExactlyOneSucceed() throws Exception {
        TestUser sender = funded("100.00");
        TestUser recipient = MoneyTestSupport.newUser(jdbc, "USER");
        List<Callable<TransferOutcome>> tasks = List.of(
                () -> transferService.transfer(sender.id(), UUID.randomUUID(), recipient.handle(), new BigDecimal("80.00"), null),
                () -> transferService.transfer(sender.id(), UUID.randomUUID(), recipient.handle(), new BigDecimal("80.00"), null));

        List<Object> results = race(tasks);

        assertThat(results.stream().filter(r -> r instanceof TransferOutcome).count()).isEqualTo(1);
        assertThat(results.stream().filter(MoneyConcurrencyIntegrationTest::isInsufficientFunds).count()).isEqualTo(1);
        assertThat(balance(sender)).isEqualByComparingTo("20.00");
        assertThat(balance(recipient)).isEqualByComparingTo("80.00");
    }

    @Test
    void oppositeDirectionTransfersNeverDeadlockAndConserveMoney() throws Exception {
        TestUser a = funded("500.00");
        TestUser b = funded("500.00");
        List<Callable<TransferOutcome>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS * 4; i++) { // 24 transfers, alternating direction, all at once
            boolean forward = i % 2 == 0;
            TestUser from = forward ? a : b;
            TestUser to = forward ? b : a;
            tasks.add(() -> transferService.transfer(from.id(), UUID.randomUUID(), to.handle(), new BigDecimal("1.00"), null));
        }

        List<Object> results = race(tasks);

        // A deadlock would surface as a DataAccessException (SQLSTATE 40P01), never as success or an ApiException.
        assertThat(results).allSatisfy(r -> assertThat(r).isInstanceOf(TransferOutcome.class));
        assertThat(balance(a)).isEqualByComparingTo("500.00"); // 12 sent, 12 received
        assertThat(balance(b)).isEqualByComparingTo("500.00");
        assertThat(balance(a).add(balance(b))).isEqualByComparingTo("1000.00");
    }

    @Test
    void theSameKeySubmittedTwiceInParallelMovesMoneyOnce() throws Exception {
        TestUser sender = funded("100.00");
        TestUser recipient = MoneyTestSupport.newUser(jdbc, "USER");
        UUID key = UUID.randomUUID();
        List<Callable<TransferOutcome>> tasks = List.of(
                () -> transferService.transfer(sender.id(), key, recipient.handle(), new BigDecimal("25.00"), "double click"),
                () -> transferService.transfer(sender.id(), key, recipient.handle(), new BigDecimal("25.00"), "double click"));

        List<Object> results = race(tasks);

        assertThat(results).allSatisfy(r -> assertThat(r).isInstanceOf(TransferOutcome.class));
        List<TransferOutcome> outcomes = results.stream().map(r -> (TransferOutcome) r).toList();
        assertThat(outcomes.stream().filter(TransferOutcome::replay).count()).isEqualTo(1); // one real, one replay
        assertThat(outcomes.get(0).view().id()).isEqualTo(outcomes.get(1).view().id());      // the same transaction
        assertThat(balance(sender)).isEqualByComparingTo("75.00");
        assertThat(balance(recipient)).isEqualByComparingTo("25.00");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ledger_transaction WHERE sender_account_id = (SELECT id FROM account WHERE user_id = :id)",
                new MapSqlParameterSource("id", sender.id()), Long.class)).isEqualTo(1L);
    }

    @Test
    void theSameKeyInParallelAfterAFailureLetsTheWaiterRunItsOwnChecks() throws Exception {
        TestUser sender = funded("10.00");
        TestUser recipient = MoneyTestSupport.newUser(jdbc, "USER");
        UUID key = UUID.randomUUID();
        List<Callable<TransferOutcome>> tasks = List.of( // 50.00 is unaffordable: the first fails, its claim rolls back, the second tries
                () -> transferService.transfer(sender.id(), key, recipient.handle(), new BigDecimal("50.00"), null),
                () -> transferService.transfer(sender.id(), key, recipient.handle(), new BigDecimal("50.00"), null));

        List<Object> results = race(tasks);

        assertThat(results).allSatisfy(r -> assertThat(isInsufficientFunds(r)).isTrue()); // no replay of a failure, no 500
        assertThat(balance(sender)).isEqualByComparingTo("10.00");
    }

    @Test
    void twoTopUpsOverTheDailyCapLetExactlyOneWin() throws Exception {
        TestUser user = MoneyTestSupport.newUser(jdbc, "USER");
        transferService.topUp(user.id(), UUID.randomUUID(), new BigDecimal("1000.00"));
        List<Callable<TransferOutcome>> tasks = List.of( // 1,000 + 600 fits under 2,000; 1,000 + 600 + 600 does not
                () -> transferService.topUp(user.id(), UUID.randomUUID(), new BigDecimal("600.00")),
                () -> transferService.topUp(user.id(), UUID.randomUUID(), new BigDecimal("600.00")));

        List<Object> results = race(tasks);

        assertThat(results.stream().filter(r -> r instanceof TransferOutcome).count()).isEqualTo(1);
        assertThat(results.stream().filter(r -> r instanceof ApiException e && e.code().equals("TOPUP_LIMIT_EXCEEDED")).count()).isEqualTo(1);
        assertThat(balance(user)).isEqualByComparingTo("1600.00");
        assertThat(MoneyTestSupport.ledgerBalanceOf(jdbc, user.id())).isEqualByComparingTo("1600.00");
    }

    @Test
    void twoAcceptsOfOneRequestInParallelPayOnce() throws Exception {
        TestUser requester = MoneyTestSupport.newUser(jdbc, "USER");
        TestUser payer = funded("100.00");
        Long requestId = jdbc.queryForObject("""
                INSERT INTO money_request (requester_id, payer_id, amount) VALUES (:r, :p, 30.00) RETURNING id
                """, new MapSqlParameterSource().addValue("r", requester.id()).addValue("p", payer.id()), Long.class);
        List<Callable<TransferOutcome>> tasks = List.of(
                () -> transferService.acceptRequest(payer.id(), requestId, UUID.randomUUID()),
                () -> transferService.acceptRequest(payer.id(), requestId, UUID.randomUUID()));

        List<Object> results = race(tasks);

        assertThat(results.stream().filter(r -> r instanceof TransferOutcome).count()).isEqualTo(1);
        assertThat(results.stream().filter(r -> r instanceof ApiException e && e.code().equals("REQUEST_NOT_PENDING")).count()).isEqualTo(1);
        assertThat(balance(payer)).isEqualByComparingTo("70.00");
        assertThat(balance(requester)).isEqualByComparingTo("30.00");
    }
}
