package com.peerpay.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Base64;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Our own settings, validated at startup (fail fast, FR-03).
 * Day 1 held only the database password; Day 2 adds the JWT settings (T16).
 * Secret values are never printed: toString hides them, and every message below names the
 * variable, never the value.
 *
 * "${" is rejected so an unresolved placeholder (the .env file or the variable is missing)
 * cannot slip through as text.
 */
@ConfigurationProperties(prefix = "peerpay")
@Validated
public record AppProperties(
        @NotBlank(message = "PEERPAY_DB_PASSWORD is not set. Copy .env.example to .env next to the app and view folders (README, Setup) and fill it in (or set the environment variable).")
        @Pattern(regexp = "^(?!\\$\\{).*$",
                message = "PEERPAY_DB_PASSWORD is not set (unresolved placeholder). Copy .env.example to .env next to the app and view folders (README, Setup) and fill it in (or set the environment variable).")
        String dbPassword,

        @NotNull(message = "The peerpay.jwt.* settings are missing from application.properties.")
        @Valid
        Jwt jwt) {

    @Override
    public String toString() {
        return "AppProperties[dbPassword=****, jwt=" + jwt + "]";
    }

    /** JWT settings (Architecture 1.2). The secret is the HMAC key that signs and verifies every token. */
    public record Jwt(
            @NotBlank(message = "PEERPAY_JWT_SECRET is not set. Follow the README step 'Generate the JWT secret' and paste the result into the .env file next to the app and view folders (or set the environment variable).")
            @Pattern(regexp = "^(?!\\$\\{).*$",
                    message = "PEERPAY_JWT_SECRET is not set (unresolved placeholder). Follow the README step 'Generate the JWT secret' and paste the result into the .env file next to the app and view folders (or set the environment variable).")
            String secret,

            @NotBlank(message = "peerpay.jwt.issuer must not be empty.")
            String issuer,

            @Min(value = 1, message = "peerpay.jwt.ttl-minutes must be at least 1.")
            @Max(value = 60, message = "peerpay.jwt.ttl-minutes must be at most 60 (tokens cannot be revoked, so keep them short).")
            int ttlMinutes) {

        /** True for "no value to check": the not-set messages above already report that case. */
        private boolean nothingToCheck() {
            return secret == null || secret.isBlank() || secret.startsWith("${");
        }

        /** Not Base64 means someone pasted a plain word: a guessable key (T16). */
        @AssertTrue(message = "PEERPAY_JWT_SECRET is not valid Base64. Generate one with the README step 'Generate the JWT secret'.")
        public boolean isSecretBase64() {
            if (nothingToCheck()) {
                return true;
            }
            try {
                Base64.getDecoder().decode(secret);
                return true;
            } catch (IllegalArgumentException e) {
                return false;
            }
        }

        /** HS256 needs a 256-bit key; shorter keys are brute-forceable. */
        @AssertTrue(message = "PEERPAY_JWT_SECRET is too short: it must decode to at least 32 bytes. Generate one with the README step 'Generate the JWT secret'.")
        public boolean isSecretLongEnough() {
            if (nothingToCheck() || !isSecretBase64()) {
                return true;
            }
            return Base64.getDecoder().decode(secret).length >= 32;
        }

        @Override
        public String toString() {
            return "Jwt[secret=****, issuer=" + issuer + ", ttlMinutes=" + ttlMinutes + "]";
        }
    }
}
