package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;

/**
 * Outcome of a single rule evaluation: either a pass, or a failure carrying its reason code.
 */
public final class RuleResult {

    private static final RuleResult PASS = new RuleResult(true, null);

    private final boolean passed;
    private final ReasonCode reasonCode;

    private RuleResult(boolean passed, ReasonCode reasonCode) {
        this.passed = passed;
        this.reasonCode = reasonCode;
    }

    public static RuleResult pass() {
        return PASS;
    }

    public static RuleResult fail(ReasonCode reasonCode) {
        return new RuleResult(false, reasonCode);
    }

    public boolean isPassed() {
        return passed;
    }

    public ReasonCode getReasonCode() {
        return reasonCode;
    }
}
