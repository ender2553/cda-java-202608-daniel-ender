package com.peerpay.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.peerpay.config.AppProperties.Jwt;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Base64;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class AppPropertiesTest {

    private static final String GOOD_SECRET = Base64.getEncoder().encodeToString(new byte[32]);

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static AppProperties withSecret(String secret) {
        return new AppProperties("s3cret-value", new Jwt(secret, "peerpay", 15));
    }

    private String messages(AppProperties properties) {
        Set<ConstraintViolation<AppProperties>> violations = validator.validate(properties);
        return violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining(" | "));
    }

    // ---- database password (Day 1) ----

    @Test
    void acceptsARealPasswordAndASecret() {
        assertThat(validator.validate(withSecret(GOOD_SECRET))).isEmpty();
    }

    @Test
    void rejectsMissingBlankAndUnresolvedPlaceholder() {
        Jwt jwt = new Jwt(GOOD_SECRET, "peerpay", 15);
        assertThat(validator.validate(new AppProperties(null, jwt))).isNotEmpty();
        assertThat(validator.validate(new AppProperties("  ", jwt))).isNotEmpty();
        assertThat(validator.validate(new AppProperties("${PEERPAY_DB_PASSWORD}", jwt))).isNotEmpty();
    }

    @Test
    void toStringNeverShowsThePasswordOrTheSecret() {
        String text = withSecret(GOOD_SECRET).toString();

        assertThat(text).doesNotContain("s3cret-value").doesNotContain(GOOD_SECRET);
        assertThat(new Jwt(GOOD_SECRET, "peerpay", 15).toString()).doesNotContain(GOOD_SECRET);
    }

    // ---- JWT secret (Day 2, T16): missing, not Base64, too short each fail fast with a clear message ----

    @Test
    void aMissingSecretIsRefusedWithAMessageThatNamesTheVariable() {
        assertThat(messages(withSecret(null))).contains("PEERPAY_JWT_SECRET is not set");
        assertThat(messages(withSecret("   "))).contains("PEERPAY_JWT_SECRET is not set");
    }

    @Test
    void anUnresolvedPlaceholderIsTreatedAsMissingNotAsASecret() {
        String text = messages(withSecret("${PEERPAY_JWT_SECRET}"));

        assertThat(text).contains("unresolved placeholder");
        assertThat(text).doesNotContain("not valid Base64"); // one clear message, not three
    }

    @Test
    void aSecretThatIsNotBase64IsRefused() {
        String text = messages(withSecret("this-is-a-plain-word-not-base64!!"));

        assertThat(text).contains("not valid Base64");
        assertThat(text).doesNotContain("this-is-a-plain-word");
    }

    @Test
    void aSecretThatDecodesToFewerThan32BytesIsRefused() {
        String thirtyOneBytes = Base64.getEncoder().encodeToString(new byte[31]);

        assertThat(messages(withSecret(thirtyOneBytes))).contains("at least 32 bytes");
        assertThat(messages(withSecret(GOOD_SECRET))).isEmpty(); // exactly 32 is enough
    }

    @Test
    void theExampleFilePlaceholderCannotRun() {
        // .env.example ships a placeholder that is deliberately not Base64 and too short.
        assertThat(messages(withSecret("REPLACE-ME"))).isNotEmpty();
    }

    @Test
    void missingJwtSettingsAndBadLifetimesAreRefused() {
        assertThat(validator.validate(new AppProperties("s3cret-value", null))).isNotEmpty();
        assertThat(messages(new AppProperties("s3cret-value", new Jwt(GOOD_SECRET, "peerpay", 0)))).contains("at least 1");
        assertThat(messages(new AppProperties("s3cret-value", new Jwt(GOOD_SECRET, "peerpay", 61)))).contains("at most 60");
        assertThat(messages(new AppProperties("s3cret-value", new Jwt(GOOD_SECRET, " ", 15)))).contains("issuer");
    }
}
