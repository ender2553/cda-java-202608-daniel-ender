package com.peerpay.integration;

import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Test setup that the application role is NOT allowed to do (for example setting a balance, which only
 * Day 3 ledger code will do) is done here as peerpay_owner, against the same test database. The owner
 * password comes from the environment variable PEERPAY_OWNER_PASSWORD only (never from a file);
 * it is never written into the repo.
 */
final class OwnerAccess {

    private OwnerAccess() {
    }

    static NamedParameterJdbcTemplate jdbc(Environment environment) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                environment.getRequiredProperty("spring.datasource.url"), "peerpay_owner", ownerPassword());
        return new NamedParameterJdbcTemplate(dataSource);
    }

    private static String ownerPassword() {
        String fromEnvironment = System.getenv("PEERPAY_OWNER_PASSWORD");
        if (fromEnvironment == null || fromEnvironment.isBlank()) {
            throw new IllegalStateException(
                    "Set the environment variable PEERPAY_OWNER_PASSWORD: this test sets up data as the owner role.");
        }
        return fromEnvironment;
    }
}
