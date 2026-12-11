package com.harborft.tvs.web;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * TEST SCAFFOLD — apprentice work (web layer).
 *
 * <p>TODO (apprentice): author {@code ApiControllerTest} covering all four endpoints:
 * <ul>
 *   <li>{@code POST /api/validate} — accepted + rejected paths, and a 400 for input
 *       that fails Bean Validation (the boundary gate).</li>
 *   <li>{@code GET /api/decisions} — returns the audit trail.</li>
 *   <li>{@code GET /api/rules} and {@code PUT /api/rules/{id}} — list + toggle, plus a
 *       404/40x for an unknown rule id.</li>
 * </ul>
 * Include the security cases from the brief: a SQL-injection-style {@code reference} /
 * {@code transactionId} is handled safely and never reaches a query; hostile input is
 * never reflected back in error messages. Prefer {@code @SpringBootTest} +
 * {@code MockMvc}. The 80% coverage gate fails until these exist.</p>
 */
class WebTestScaffold {

    @Test
    @Disabled("TODO: replace with ApiControllerTest covering all four endpoints + security cases.")
    void todoWriteControllerTests() {
        // TODO: implement controller tests (MockMvc).
    }
}
