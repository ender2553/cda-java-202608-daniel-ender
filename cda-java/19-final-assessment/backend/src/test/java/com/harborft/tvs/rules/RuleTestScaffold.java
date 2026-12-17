package com.harborft.tvs.rules;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * TEST SCAFFOLD — apprentice work.
 *
 * <p>{@code AmountBoundsRuleTest} (in this package) is a complete WORKED EXAMPLE: it
 * tests the pass path, the over-limit fail, zero/negative/null amounts, the
 * fail-closed unknown-account path, and the stable-metadata contract. Use it as the
 * template for testing the other five rules you implement.</p>
 *
 * <p>The coverage gate (JaCoCo, 80% line minimum, bound to {@code mvn verify}) will
 * FAIL until you write enough tests. That failing gate is intentional — getting it to
 * pass is part of the capstone (OJL 6.b). Write one focused test class per rule, mirror
 * the shape of {@code AmountBoundsRuleTest}, and remove the {@code @Disabled} markers as
 * you go. You will also need tests for the engine, service/persistence (including audit
 * immutability), and the controllers — see the other {@code TODO}-marked scaffolds.</p>
 *
 * <p>Suggested test classes to author (delete this scaffold once they exist):
 * <ul>
 *   <li>{@code CurrencyAllowListRuleTest}</li>
 *   <li>{@code AccountStatusRuleTest}</li>
 *   <li>{@code DuplicateVelocityRuleTest} — include the parameterized-query / replay
 *       case and a velocity-window case (use a fixed {@code Clock}).</li>
 *   <li>{@code SchemaFormatRuleTest}</li>
 *   <li>{@code FraudThresholdRuleTest}</li>
 * </ul></p>
 */
class RuleTestScaffold {

    @Test
    @Disabled("TODO: replace this scaffold with real per-rule test classes (see AmountBoundsRuleTest).")
    void todoWriteRuleTests() {
        // COMPLETE: implement per-rule tests. See AmountBoundsRuleTest for the pattern.
    }
}
