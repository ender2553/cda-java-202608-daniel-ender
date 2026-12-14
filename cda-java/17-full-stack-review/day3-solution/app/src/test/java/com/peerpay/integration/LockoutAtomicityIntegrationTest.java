package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.peerpay.repository.UserRepository;
import com.peerpay.service.AuthService;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** The lockout UPDATE is ONE statement, so simultaneous wrong guesses cannot lose a count (T21). Real PostgreSQL. */
@SpringBootTest
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class LockoutAtomicityIntegrationTest {

    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired UserRepository userRepository;
    @Autowired AuthService authService;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired Environment environment;

    private long newUser() {
        String handle = TestData.uniqueHandle();
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash)
                VALUES (:h, 'Test', 'User', :e, :hash)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", TestData.BCRYPT_SHAPED_HASH));
        return jdbc.queryForObject("SELECT id FROM app_user WHERE handle = :h", new MapSqlParameterSource("h", handle), Long.class);
    }

    private int count(long id) {
        return jdbc.queryForObject("SELECT failed_login_count FROM app_user WHERE id = :id", new MapSqlParameterSource("id", id), Integer.class);
    }

    private boolean isLocked(long id) {
        return jdbc.queryForObject("SELECT locked_until > now() FROM app_user WHERE id = :id", new MapSqlParameterSource("id", id), Boolean.class);
    }

    @Test
    void failuresOneToFourCountAndTheFifthLocksForFiveMinutes() {
        long id = newUser();

        for (int attempt = 1; attempt <= 4; attempt++) {
            assertThat(userRepository.recordFailure(id)).isFalse();
            assertThat(count(id)).isEqualTo(attempt);
        }
        assertThat(userRepository.recordFailure(id)).isTrue(); // the 5th

        assertThat(count(id)).isZero();
        assertThat(isLocked(id)).isTrue();
        Long secondsLeft = jdbc.queryForObject(
                "SELECT extract(epoch FROM (locked_until - now()))::bigint FROM app_user WHERE id = :id",
                new MapSqlParameterSource("id", id), Long.class);
        assertThat(secondsLeft).isBetween(290L, 300L);
        // The app role may WRITE last_failed_at but not read it (02-grants.sql), so look at it as the owner.
        assertThat(OwnerAccess.jdbc(environment).queryForObject("SELECT last_failed_at IS NOT NULL FROM app_user WHERE id = :id",
                new MapSqlParameterSource("id", id), Boolean.class)).isTrue();
    }

    @Test
    void tenSimultaneousFailuresLoseNoCountAndLockExactlyTwice() throws Exception {
        long id = newUser();
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return userRepository.recordFailure(id);
                }));
            }
            ready.await();
            go.countDown();
            int locks = 0;
            for (Future<Boolean> result : results) {
                if (result.get()) {
                    locks++;
                }
            }

            // 10 failures, one atomic statement each: 5th and 10th lock, whatever the interleaving.
            // (A read-then-write version would lose counts and lock fewer times.)
            assertThat(locks).isEqualTo(2);
            assertThat(count(id)).isZero();
            assertThat(isLocked(id)).isTrue();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentWrongLoginsAtCountFourWriteExactlyOneLockoutAuditRow() throws Exception {
        String handle = TestData.uniqueHandle();
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash)
                VALUES (:h, 'Test', 'User', :e, :hash)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", passwordEncoder.encode("the-real-password-1")));
        long id = jdbc.queryForObject("SELECT id FROM app_user WHERE handle = :h", new MapSqlParameterSource("h", handle), Long.class);
        for (int i = 0; i < 4; i++) {
            userRepository.recordFailure(id); // count is now 4: the next failure locks
        }
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<?>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    try {
                        authService.login(handle, "a-wrong-password-1");
                    } catch (com.peerpay.error.ApiException expected) {
                        // 401 every time: that is the point
                    }
                    return null;
                }));
            }
            ready.await();
            go.countDown();
            for (Future<?> result : results) {
                result.get();
            }

            // Whichever failure set the lock wrote the LOCKOUT row. A failure that merely waited on the row lock
            // must not write a second one (it would if the code tested "locked_until is in the future").
            Long lockouts = jdbc.queryForObject("SELECT count(*) FROM audit_event WHERE actor_user_id = :id AND action = 'LOCKOUT'",
                    new MapSqlParameterSource("id", id), Long.class);
            assertThat(lockouts).isEqualTo(1L);
            assertThat(isLocked(id)).isTrue();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void resetFailuresClearsTheCounterAndAnyLock() {
        long id = newUser();
        for (int i = 0; i < 5; i++) {
            userRepository.recordFailure(id);
        }
        userRepository.recordFailure(id);
        assertThat(isLocked(id)).isTrue();
        assertThat(count(id)).isEqualTo(1);

        userRepository.resetFailures(id);

        assertThat(count(id)).isZero();
        assertThat(jdbc.queryForObject("SELECT locked_until IS NULL FROM app_user WHERE id = :id",
                new MapSqlParameterSource("id", id), Boolean.class)).isTrue();
    }

    @Test
    void findCredentialsIsCaseInsensitiveAndCarriesTheLockState() {
        long id = newUser();
        String handle = jdbc.queryForObject("SELECT handle FROM app_user WHERE id = :id", new MapSqlParameterSource("id", id), String.class);
        for (int i = 0; i < 5; i++) {
            userRepository.recordFailure(id);
        }

        var found = userRepository.findCredentials(handle.toUpperCase()).orElseThrow();

        assertThat(found.id()).isEqualTo(id);
        assertThat(found.handle()).isEqualTo(handle); // as stored, not as typed
        assertThat(found.isLockedAt(java.time.Instant.now())).isTrue();
        assertThat(found.passwordHash()).isEqualTo(TestData.BCRYPT_SHAPED_HASH);
        assertThat(userRepository.findCredentials(TestData.uniqueHandle())).isEmpty();
    }
}
