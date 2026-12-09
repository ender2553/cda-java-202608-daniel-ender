package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Rule 3: the account must exist, be active, and not be on hold.
 * Fails with {@link ReasonCode#ACCOUNT_ON_HOLD}.
 *
 * <p>SECURITY: this rule must be fail-closed — an unknown or inactive account is
 * rejected. Account status is authoritative server-side state resolved into the
 * {@link RuleContext}; the client cannot assert it.</p>
 *
 * <p>TODO (apprentice): implement {@link #evaluate(RuleContext)} using
 * {@code context.getAccount()} ({@code isActive()} / {@code isOnHold()}). See
 * {@code AmountBoundsRule} for the pattern.</p>
 */
@Component
@Order(30)
public class AccountStatusRule implements ValidationRule {

    public static final String ID = "ACCOUNT_STATUS";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Account status";
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public RuleResult evaluate(RuleContext context) {
        // TODO: implement per docs/threat-model.md and the rule spec.
        // Until implemented, fail closed: reject rather than default-allow.
        return RuleResult.fail(ReasonCode.ACCOUNT_ON_HOLD);
    }
}
