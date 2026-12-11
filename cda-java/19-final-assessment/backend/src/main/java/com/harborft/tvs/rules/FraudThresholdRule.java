package com.harborft.tvs.rules;

import com.harborft.tvs.domain.ReasonCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Rule 6: a composite risk score must be below a configured threshold.
 * Fails with {@link ReasonCode#RISK_THRESHOLD}.
 *
 * <p>Design intent: build a transparent, deterministic risk score from signals you
 * can read off the {@link RuleContext} — e.g. how close the amount is to the account's
 * per-transaction limit, the payment method, and a flagged-keyword scan of the
 * free-text reference. In a real system this would call a model service; here keep it
 * a documented heuristic so it is self-contained and testable.</p>
 *
 * <p>SECURITY: the reference free-text may only be scanned for risk keywords in-memory;
 * it must NEVER be used to build a query. Fail-closed when the account limit is unknown
 * (treat an unresolvable limit as a risk signal).</p>
 *
 * <p>The configured {@code threshold} is injected for you. TODO (apprentice): implement
 * {@link #evaluate(RuleContext)} (and a private {@code riskScore} helper if you like).
 * See {@code docs/threat-model.md} and {@code AmountBoundsRule} for the pattern.</p>
 */
@Component
@Order(60)
public class FraudThresholdRule implements ValidationRule {

    public static final String ID = "FRAUD_THRESHOLD";

    private final int threshold;

    public FraudThresholdRule(@Value("${tvs.fraud.threshold:80}") int threshold) {
        this.threshold = threshold;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Fraud threshold";
    }

    @Override
    public int order() {
        return 60;
    }

    @Override
    public RuleResult evaluate(RuleContext context) {
        // TODO: implement per docs/threat-model.md and the rule spec.
        //  Compute a composite risk score and fail with RISK_THRESHOLD when
        //  score >= threshold. Until implemented, fail closed: reject rather than
        //  default-allow.
        return RuleResult.fail(ReasonCode.RISK_THRESHOLD);
    }
}
