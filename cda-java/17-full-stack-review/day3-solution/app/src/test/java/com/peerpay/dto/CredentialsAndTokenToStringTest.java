package com.peerpay.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.peerpay.domain.Role;
import com.peerpay.domain.UserCredentials;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Secrets must not leak through toString (T7), and the login DTO has no format rules that could help an attacker. */
class CredentialsAndTokenToStringTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void userCredentialsHidesTheHash() {
        String hash = "$2a$10$" + "a".repeat(53);

        String text = new UserCredentials(1, "alice_01", hash, Role.USER, false, null).toString();

        assertThat(text).doesNotContain(hash).doesNotContain("$2a$").contains("alice_01").contains("****");
    }

    @Test
    void lockedMeansLockedUntilInTheFuture() {
        Instant now = Instant.now();

        assertThat(new UserCredentials(1, "a", "h", Role.USER, false, null).isLockedAt(now)).isFalse();
        assertThat(new UserCredentials(1, "a", "h", Role.USER, false, now.minusSeconds(1)).isLockedAt(now)).isFalse();
        assertThat(new UserCredentials(1, "a", "h", Role.USER, false, now).isLockedAt(now)).isFalse();
        assertThat(new UserCredentials(1, "a", "h", Role.USER, false, now.plusSeconds(1)).isLockedAt(now)).isTrue();
    }

    @Test
    void theTokenResponseAndLoginRequestHideTheirSecrets() {
        assertThat(new TokenResponse("abc.def.ghi", "Bearer", 900).toString()).doesNotContain("abc.def.ghi");
        assertThat(new LoginRequest("alice_01", "correct-horse-battery").toString()).doesNotContain("correct-horse").contains("alice_01");
    }

    @Test
    void loginRequestRequiresBothFieldsAndAllowsAtMost72CharactersWithNoFormatRules() {
        assertThat(validator.validate(new LoginRequest("not a handle!", "pw"))).isEmpty(); // no shape hints
        assertThat(validator.validate(new LoginRequest("", "pw"))).isNotEmpty();
        assertThat(validator.validate(new LoginRequest("a", "  "))).isNotEmpty();
        assertThat(validator.validate(new LoginRequest(null, null))).hasSize(2);
        assertThat(validator.validate(new LoginRequest("a".repeat(72), "p".repeat(72)))).isEmpty();
        assertThat(validator.validate(new LoginRequest("a".repeat(73), "p"))).isNotEmpty();
        assertThat(validator.validate(new LoginRequest("a", "p".repeat(73)))).isNotEmpty();
    }

    @Test
    void searchAndAdminRecordsHaveNoSecretOrExtraComponents() {
        assertThat(UserSummary.class.getRecordComponents()).extracting(c -> c.getName())
                .containsExactly("handle", "firstName", "lastInitial"); // no id, no email, no full last name
        assertThat(AdminUserView.class.getRecordComponents()).extracting(c -> c.getName().toLowerCase())
                .noneMatch(name -> name.contains("password") || name.contains("hash"));
        assertThat(MeResponse.class.getRecordComponents()).extracting(c -> c.getName())
                .doesNotContain("email", "lastName");
    }
}
