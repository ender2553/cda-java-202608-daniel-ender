package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.persistence.Account;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Rule 1: amount must be positive and within the account's per-transaction limit.
 * Fails with {@link ReasonCode#AMOUNT_OVER_LIMIT}.
 *
 * <p>SECURITY: fail-closed — a missing/zero/negative amount or an unknown account
 * (no resolvable limit) is rejected rather than defaulting to allow. The limit is
 * read from the trusted datastore, never from the client.</p>
 */
@Component
@Order(10)
public class AmountBoundsRule implements ValidationRule {

    public static final String ID = "AMOUNT_BOUNDS";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Amount bounds";
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public RuleResult evaluate(RuleContext context) {
        BigDecimal amount = context.getTransaction().getAmount();
        if (amount == null || amount.signum() <= 0) {
            return RuleResult.fail(ReasonCode.AMOUNT_OVER_LIMIT);
        }
        Account account = context.getAccount().orElse(null);
        // SECURITY: no account => no known limit => reject (fail-closed).
        if (account == null) {
            return RuleResult.fail(ReasonCode.AMOUNT_OVER_LIMIT);
        }
        if (amount.compareTo(account.getPerTransactionLimit()) > 0) {
            return RuleResult.fail(ReasonCode.AMOUNT_OVER_LIMIT);
        }
        return RuleResult.pass();
    }
}
