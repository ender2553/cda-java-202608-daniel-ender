package com.harborft.tvs.rules;

import com.harborft.tvs.domain.PaymentMethod;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.persistence.Account;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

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
 *
 * <p>Implementation note: the original TODO is retained as starter documentation.
 * This implementation uses a deterministic heuristic and performs no external calls.</p>
 */
@Component
@Order(60)
public class FraudThresholdRule implements ValidationRule {

    public static final String ID = "FRAUD_THRESHOLD";

    private final int threshold;

    private static final Set<String> FLAGGED_KEYWORDS = Set.of(
            "urgent",
            "gift",
            "wire",
            "crypto",
            "password",
            "verify",
            "override",
            "cash"
    );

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

        // Fail closed if the required request information is unavailable.
        if (context == null || context.getTransaction() == null) {
            return RuleResult.fail(ReasonCode.RISK_THRESHOLD);
        }

        int score = riskScore(context);

        // Reject when the composite risk score reaches the configured threshold.
        if (score >= threshold) {
            return RuleResult.fail(ReasonCode.RISK_THRESHOLD);
        }

        return RuleResult.pass();
    }

    /**
     * Computes a deterministic risk score from account limit, payment method,
     * and reference text.
     *
     * Unknown or invalid account limits fail closed by returning the threshold.
     */
    private int riskScore(RuleContext context) {

        Transaction transaction = context.getTransaction();
        Account account = context.getAccount().orElse(null);

        // An unknown account or limit is a fail-closed risk condition.
        if (account == null
                || account.getPerTransactionLimit() == null
                || account.getPerTransactionLimit().compareTo(BigDecimal.ZERO) <= 0) {
            return threshold;
        }

        BigDecimal amount = transaction.getAmount();
        BigDecimal limit = account.getPerTransactionLimit();

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return threshold;
        }

        int score = 0;

        // Signal 1: transaction amount relative to the account limit.
        // Higher utilization receives more risk points.
        BigDecimal utilization = amount.multiply(BigDecimal.valueOf(100));

        if (utilization.compareTo(limit.multiply(BigDecimal.valueOf(90))) >= 0) {
            score += 50;
        } else if (utilization.compareTo(limit.multiply(BigDecimal.valueOf(75))) >= 0) {
            score += 30;
        } else if (utilization.compareTo(limit.multiply(BigDecimal.valueOf(50))) >= 0) {
            score += 15;
        }

        // Signal 2: payment method risk weighting.
        PaymentMethod paymentMethod = transaction.getPaymentMethod();

        if (paymentMethod == null) {
            return threshold;
        }

        switch (paymentMethod) {
            case CARD:
                score += 10;
                break;
            case ACH:
                score += 5;
                break;
            case WALLET:
                score += 15;
                break;
            default:
                return threshold;
        }

        // Signal 3: scan reference text in memory only.
        // Reference text is never used in a database query.
        String reference = transaction.getReference();

        if (reference != null && !reference.isBlank()) {
            String normalizedReference = reference.toLowerCase(Locale.ROOT);

            for (String keyword : FLAGGED_KEYWORDS) {
                if (normalizedReference.contains(keyword)) {
                    score += 50;
                    break;
                }
            }
        }

        return score;
    }
}
