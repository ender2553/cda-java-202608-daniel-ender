package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.peerpay.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * The seed hashes the demo users with pgcrypto, which writes $2a$ BCrypt hashes (03-seed.sql). The app must verify
 * them with Spring's BCrypt (Architecture 3.5). This test uses a published $2a$ vector from the crypt_blowfish
 * test suite, which no Java library produced. Day 2 also pins the cost to 10 in the table's CHECK.
 */
@SpringBootTest
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class SeedHashCompatibilityIntegrationTest {

    private static final String PGCRYPTO_STYLE_HASH = "$2a$05$CCCCCCCCCCCCCCCCCCCCC.E5YPO9kmyuRGyh0XouQYb4YMJKvyOeW";
    private static final String ITS_PASSWORD = "U*U";

    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void anOutsideDollar2aHashVerifiesWithTheAppsEncoder() {
        // Written by crypt_blowfish, not by any Java library, so this proves the two implementations interoperate.
        assertThat(passwordEncoder.matches(ITS_PASSWORD, PGCRYPTO_STYLE_HASH)).isTrue();
        assertThat(passwordEncoder.matches("not-the-password", PGCRYPTO_STYLE_HASH)).isFalse();
    }

    @Test
    void theTableRefusesAHashWhoseCostIsNotTenEvenWhenItIsValidBcrypt() {
        // The vector above is cost 5. The seed (pgcrypto bf,10) and the app (strength 10) both write cost 10 (T7).
        String handle = TestData.uniqueHandle();
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash)
                VALUES (:h, 'Seed', 'Like', :e, :hash)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", PGCRYPTO_STYLE_HASH)))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_password_hash_bcrypt");
    }

    @Test
    void aCostTenDollar2aHashIsStoredAndFoundByLogin() {
        // Shaped exactly like a pgcrypto bf,10 hash. (The live smoke test also logs in as a really seeded user.)
        String handle = TestData.uniqueHandle();
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash)
                VALUES (:h, 'Seed', 'Like', :e, :hash)
                """, new MapSqlParameterSource().addValue("h", handle).addValue("e", TestData.emailFor(handle))
                .addValue("hash", TestData.BCRYPT_SHAPED_HASH));

        assertThat(userRepository.findCredentials(handle).orElseThrow().passwordHash()).startsWith("$2a$10$");
    }

    @Test
    void theAppsOwnEncoderWritesHashesThatTheSameCheckAccepts() {
        assertThat(new BCryptPasswordEncoder(10).encode("whatever-password")).startsWith("$2a$10$").hasSize(60);
    }
}
