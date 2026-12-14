package com.peerpay.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.Role;
import com.peerpay.dto.RegisterRequest;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.UserRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Real PostgreSQL (peerpay_test), connected as peerpay_app. Proves the database refuses bad
 * data on its own, even if the Java validation were bypassed (FR-01, T-last-line-of-defence).
 */
@SpringBootTest
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class DatabaseConstraintsIntegrationTest {

    @Autowired NamedParameterJdbcTemplate jdbc;
    @Autowired UserRepository userRepository;
    @Autowired AccountRepository accountRepository;

    private void insertRawUser(String handle, String email, String hash, String role, boolean frozen) {
        jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role, frozen)
                VALUES (:handle, 'Test', 'User', :email, :hash, :role, :frozen)
                """, new MapSqlParameterSource()
                .addValue("handle", handle).addValue("email", email).addValue("hash", hash)
                .addValue("role", role).addValue("frozen", frozen));
    }

    private void insertValidRawUser(String handle) {
        insertRawUser(handle, TestData.emailFor(handle), TestData.BCRYPT_SHAPED_HASH, "USER", false);
    }

    // ---- CHECK constraints ----

    @Test
    void refusesAHandleWithBadCharactersOrLength() {
        String ok = TestData.uniqueHandle();
        assertThatThrownBy(() -> insertRawUser("bad handle!", TestData.emailFor(ok), TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_handle_format");
        assertThatThrownBy(() -> insertRawUser("ab", TestData.emailFor(ok), TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_handle_format");
    }

    @Test
    void refusesAnEmailWithoutAnAtSign() {
        assertThatThrownBy(() -> insertRawUser(TestData.uniqueHandle(), "no-at-sign", TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_email_shape");
    }

    @Test
    void refusesAPlainTextPasswordBecauseOnlyBcryptShapedHashesFit() {
        assertThatThrownBy(() -> insertRawUser(TestData.uniqueHandle(), TestData.emailFor(TestData.uniqueHandle()),
                "plain-text-password", "USER", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_password_hash_bcrypt");
    }

    @Test
    void refusesABcryptHashWithTheWrongCostBecauseTheCostIsPinnedToTen() {
        String cost4 = "$2a$04$" + "a".repeat(53); // right shape, weaker work factor than the app and the seed use (T7)
        assertThatThrownBy(() -> insertRawUser(TestData.uniqueHandle(), TestData.emailFor(TestData.uniqueHandle()),
                cost4, "USER", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_password_hash_bcrypt");
    }

    @Test
    void refusesAnUnknownRole() {
        String handle = TestData.uniqueHandle();
        assertThatThrownBy(() -> insertRawUser(handle, TestData.emailFor(handle), TestData.BCRYPT_SHAPED_HASH, "GUEST", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_role_valid");
    }

    @Test
    void refusesAFrozenAdmin() {
        String handle = TestData.uniqueHandle();
        assertThatThrownBy(() -> insertRawUser(handle, TestData.emailFor(handle), TestData.BCRYPT_SHAPED_HASH, "ADMIN", true))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_admin_not_frozen");
    }

    @Test
    void refusesANegativeBalance() {
        AppUser user = userRepository.insert(TestData.uniqueHandle(), "Test", "User",
                TestData.emailFor(TestData.uniqueHandle()), TestData.BCRYPT_SHAPED_HASH);

        assertThatThrownBy(() -> jdbc.update("INSERT INTO account (user_id, balance) VALUES (:id, -0.01)",
                new MapSqlParameterSource("id", user.id())))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_account_balance_nonneg");
    }

    @Test
    void refusesAnAuditRowWithAnUnknownActionOrOutcome() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO audit_event (action, outcome) VALUES ('HACK', 'SUCCESS')",
                new MapSqlParameterSource()))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_audit_action_valid");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO audit_event (action, outcome) VALUES ('REGISTER', 'MAYBE')",
                new MapSqlParameterSource()))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_audit_outcome_valid");
    }

    // ---- the Java rules and the CHECKs agree (a CHECK that fires in production is a 500) ----

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private boolean javaRefuses(String handle, String email) {
        return !validator.validate(new RegisterRequest(handle, "Test", "User", email, "x".repeat(12))).isEmpty();
    }

    @ParameterizedTest(name = "email [{0}]")
    @ValueSource(strings = {"no-at-sign", "a b@example.test", "\"a b\"@example.test", "a@b@example.test",
            "@example.test", "alice@", "a\ta@example.test", "a\nb@example.test"})
    void bothJavaAndTheDatabaseRefuseABadEmail(String email) {
        assertThat(javaRefuses("abc", email)).isTrue();
        assertThatThrownBy(() -> insertRawUser(TestData.uniqueHandle(), email, TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_email_shape");
    }

    @ParameterizedTest(name = "handle [{0}]")
    @ValueSource(strings = {"ab", "bad handle", "has-dash", "semi;colon", "tab\there"})
    void bothJavaAndTheDatabaseRefuseABadHandle(String handle) {
        assertThat(javaRefuses(handle, "a@b.test")).isTrue();
        assertThatThrownBy(() -> insertRawUser(handle, TestData.emailFor(TestData.uniqueHandle()), TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_handle_format");
    }

    @Test
    void bothJavaAndTheDatabaseRefuseAnEmptyName() {
        assertThat(validator.validate(new RegisterRequest("abc", "", "User", "a@b.test", "x".repeat(12)))).isNotEmpty();
        assertThat(validator.validate(new RegisterRequest("abc", "Test", "", "a@b.test", "x".repeat(12)))).isNotEmpty();
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash)
                VALUES (:h, '', 'User', :e, :p)
                """, new MapSqlParameterSource().addValue("h", TestData.uniqueHandle())
                .addValue("e", "x" + TestData.uniqueHandle() + "@example.test").addValue("p", TestData.BCRYPT_SHAPED_HASH)))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("ck_user_first_name_nonempty");
    }

    // ---- unique indexes and foreign keys ----

    @Test
    void handlesAreUniqueIgnoringCase() {
        String handle = "Mix_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        insertValidRawUser(handle);

        assertThatThrownBy(() -> insertRawUser(handle.toLowerCase(), TestData.emailFor(TestData.uniqueHandle()),
                TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DuplicateKeyException.class).hasMessageContaining("ux_user_handle_lower");
        assertThatThrownBy(() -> insertRawUser(handle.toUpperCase(), TestData.emailFor(TestData.uniqueHandle()),
                TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DuplicateKeyException.class).hasMessageContaining("ux_user_handle_lower");
    }

    @Test
    void emailsAreUniqueIgnoringCase() {
        String email = "Case." + UUID.randomUUID().toString().replace("-", "").substring(0, 8) + "@Example.Test";
        insertRawUser(TestData.uniqueHandle(), email, TestData.BCRYPT_SHAPED_HASH, "USER", false);

        assertThatThrownBy(() -> insertRawUser(TestData.uniqueHandle(), email.toLowerCase(), TestData.BCRYPT_SHAPED_HASH, "USER", false))
                .isInstanceOf(DuplicateKeyException.class).hasMessageContaining("ux_user_email_lower");
    }

    @Test
    void anAccountNeedsARealUserAndEachUserHasAtMostOne() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO account (user_id) VALUES (:id)",
                new MapSqlParameterSource("id", Long.MAX_VALUE)))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("foreign key");

        AppUser user = userRepository.insert(TestData.uniqueHandle(), "Test", "User",
                TestData.emailFor(TestData.uniqueHandle()), TestData.BCRYPT_SHAPED_HASH);
        accountRepository.insertForUser(user.id());
        assertThatThrownBy(() -> accountRepository.insertForUser(user.id()))
                .isInstanceOf(DuplicateKeyException.class);
    }

    // ---- the repositories themselves ----

    @Test
    void userInsertReturnsTheRowAndAlwaysAssignsRoleUserAndNotFrozen() {
        String handle = TestData.uniqueHandle();

        AppUser user = userRepository.insert(handle, "Ana", "Smith", TestData.emailFor(handle), TestData.BCRYPT_SHAPED_HASH);

        assertThat(user.id()).isPositive();
        assertThat(user.handle()).isEqualTo(handle);
        assertThat(user.role()).isEqualTo(Role.USER);
        assertThat(user.frozen()).isFalse();
        assertThat(user.createdAt()).isNotNull();
        String storedRole = jdbc.queryForObject("SELECT role FROM app_user WHERE id = :id",
                new MapSqlParameterSource("id", user.id()), String.class);
        assertThat(storedRole).isEqualTo("USER");
    }

    @Test
    void accountInsertStartsAtZeroWithTwoDecimals() {
        AppUser user = userRepository.insert(TestData.uniqueHandle(), "Test", "User",
                TestData.emailFor(TestData.uniqueHandle()), TestData.BCRYPT_SHAPED_HASH);

        var account = accountRepository.insertForUser(user.id());

        assertThat(account.userId()).isEqualTo(user.id());
        assertThat(account.balance()).isEqualTo(new java.math.BigDecimal("0.00"));
        assertThat(account.balance().scale()).isEqualTo(2);
    }

    @Test
    void sqlMetaCharactersInValuesAreStoredAsPlainDataNotExecuted() {
        // Bypasses the Java validation on purpose: the bind parameter alone must keep this harmless (T5).
        String handle = TestData.uniqueHandle();
        String sneaky = "Robert'); DROP TABLE app_user;--";

        AppUser user = userRepository.insert(handle, sneaky, "User", TestData.emailFor(handle), TestData.BCRYPT_SHAPED_HASH);

        assertThat(user.firstName()).isEqualTo(sneaky);
        Integer tableStillThere = jdbc.queryForObject("SELECT count(*)::int FROM app_user WHERE handle = :h",
                new MapSqlParameterSource("h", handle), Integer.class);
        assertThat(tableStillThere).isEqualTo(1);
    }
}
