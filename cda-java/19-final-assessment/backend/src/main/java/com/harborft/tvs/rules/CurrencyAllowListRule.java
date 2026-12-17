package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.persistence.Merchant;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Rule 2: the transaction currency must be in the merchant's configured allow-list.
 * Fails with {@link ReasonCode#CURRENCY_NOT_ALLOWED}.
 *
 * <p>SECURITY: this rule must be fail-closed — an unknown merchant or an empty
 * allow-list must reject all currencies rather than allowing them. The allow-list
 * is server-side config resolved into the {@link RuleContext} by the engine; never
 * trust a client-supplied currency without checking it against that list.</p>
 *
 * <p>TODO (apprentice): implement {@link #evaluate(RuleContext)}. Read the currency
 * from {@code context.getTransaction()} and the allow-list from
 * {@code context.getMerchant()}. See {@code AmountBoundsRule} for the pattern and
 * {@code docs/threat-model.md} for the validation-bypass risk this rule mitigates.</p>
 */
@Component
@Order(20)
public class CurrencyAllowListRule implements ValidationRule {

    public static final String ID = "CURRENCY_ALLOW_LIST";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Currency allow-list";
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public RuleResult evaluate(RuleContext context) {
        // COMPLETE: implement per docs/threat-model.md and the rule spec.
        // Original starter instruction: Until implemented, fail closed:
        // reject rather than default-allow.

        if (context == null || context.getTransaction() == null) {
            return RuleResult.fail(ReasonCode.CURRENCY_NOT_ALLOWED);
        }

        Transaction transaction = context.getTransaction();

        if (transaction.getCurrency() == null
                || transaction.getCurrency().isBlank()) {
            return RuleResult.fail(ReasonCode.CURRENCY_NOT_ALLOWED);
        }

        Merchant merchant = context.getMerchant().orElse(null);

        if (merchant == null
                || merchant.getAllowedCurrencies() == null
                || merchant.getAllowedCurrencies().isEmpty()) {
            return RuleResult.fail(ReasonCode.CURRENCY_NOT_ALLOWED);
        }

        if (!merchant.getAllowedCurrencies().contains(transaction.getCurrency())) {
            return RuleResult.fail(ReasonCode.CURRENCY_NOT_ALLOWED);
        }

        return RuleResult.pass();
    }
}
