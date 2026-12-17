package com.harborft.tvs.service;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * TEST SCAFFOLD — apprentice work (engine + service/persistence).
 *
 * <p>COMPLETE (apprentice): author real tests for:
 * <ul>
 *   <li>{@code ValidationEngineTest} — rule ordering, first-failure-wins, and the
 *       disabled-rule skip (a disabled business rule must NOT bypass boundary
 *       validation — fail-closed).</li>
 *   <li>{@code ValidationServiceIntegrationTest} — an audit record is written for every
 *       decision; duplicate/replay detection; and the AUDIT IMMUTABILITY guarantee
 *       (a persisted {@code AuditDecision} cannot be mutated).</li>
 *   <li>{@code RuleServiceIntegrationTest} — list backfills missing config; toggling a
 *       known rule persists; an unknown rule id is rejected.</li>
 * </ul>
 * Use {@code @SpringBootTest} + {@code @ActiveProfiles("test")} for the integration
 * tests (see {@code ApplicationContextTest}). The 80% coverage gate fails until these
 * exist.</p>
 */
class ServiceTestScaffold {

    @Test
    @Disabled("TODO: replace with ValidationEngineTest / ValidationServiceIntegrationTest / RuleServiceIntegrationTest.")
    void todoWriteServiceTests() {
        // TODO: implement engine + service + persistence tests.
    }
}
