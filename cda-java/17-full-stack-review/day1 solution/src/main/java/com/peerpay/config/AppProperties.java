package com.peerpay.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Our own settings, validated at startup (fail fast, FR-03).
 * Day 1 holds only the database password; later days add the JWT settings.
 * The password value is never printed: toString hides it.
 *
 * "${" is rejected so an unresolved placeholder (the .env file or the
 * PEERPAY_DB_PASSWORD variable is missing) cannot slip through as text.
 */
@ConfigurationProperties(prefix = "peerpay")
@Validated
public record AppProperties(
        @NotBlank(message = "PEERPAY_DB_PASSWORD is not set. Copy .env.example to .env next to pom.xml (README, Setup) and fill it in (or set the environment variable).")
        @Pattern(regexp = "^(?!\\$\\{).*$",
                message = "PEERPAY_DB_PASSWORD is not set (unresolved placeholder). Copy .env.example to .env next to pom.xml (README, Setup) and fill it in (or set the environment variable).")
        String dbPassword) {

    @Override
    public String toString() {
        return "AppProperties[dbPassword=****]";
    }
}
