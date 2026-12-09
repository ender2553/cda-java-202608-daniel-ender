package com.harborft.tvs.rules;

/**
 * Common interface for all validation rules. Each rule is fail-closed: when it cannot
 * positively confirm the transaction is safe (missing config, bad input, etc.) it must
 * return a failure, never a pass.
 */
public interface ValidationRule {

    /**
     * Stable identifier for this rule. Matches the {@code id} of its persisted
     * {@link com.harborft.tvs.persistence.RuleConfig} and is exposed via {@code /api/rules}.
     */
    String id();

    /** Human-readable name for the admin UI. */
    String name();

    /**
     * Order in which the engine evaluates rules. Lower runs first; the first failure wins.
     */
    int order();

    /**
     * Evaluate the transaction in its context.
     *
     * @return {@link RuleResult#pass()} if safe, otherwise a failure carrying the reason code.
     */
    RuleResult evaluate(RuleContext context);
}
