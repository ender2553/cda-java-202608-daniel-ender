package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Rule 5: explicit, defense-in-depth schema/format check inside the engine.
 * Bean Validation already runs at the controller boundary; this rule re-verifies the
 * critical fields so the engine is safe even if invoked directly (e.g. from a test or
 * a future internal caller) without the controller's validation.
 * Fails with {@link ReasonCode#SCHEMA_INVALID}.
 *
 * <p>SECURITY: belt-and-suspenders boundary validation — the engine must never assume
 * the caller validated input. Fail-closed on any missing/malformed required field
 * (transactionId as a UUID, accountId, amount, currency as ISO-4217, merchantId,
 * paymentMethod, timestamp).</p>
 *
 * <p>The pre-compiled patterns below are provided to help you. TODO (apprentice):
 * implement {@link #evaluate(RuleContext)} to re-validate each required field.</p>
 */
@Component
@Order(50)
public class SchemaFormatRule implements ValidationRule {

    public static final String ID = "SCHEMA_FORMAT";

    private static final Pattern UUID_PATTERN = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final Pattern CURRENCY_PATTERN = Pattern.compile("^[A-Z]{3}$");

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Schema / format";
    }

    @Override
    public int order() {
        return 50;
    }

    @Override
    public RuleResult evaluate(RuleContext context) {
        // TODO: implement per docs/threat-model.md and the rule spec.
        //  Re-validate the critical Transaction fields (UUID_PATTERN, CURRENCY_PATTERN,
        //  non-blank ids, non-null amount/paymentMethod/timestamp). Fail with
        //  SCHEMA_INVALID on any violation. Until implemented, fail closed.
        return RuleResult.fail(ReasonCode.SCHEMA_INVALID);
    }
}
