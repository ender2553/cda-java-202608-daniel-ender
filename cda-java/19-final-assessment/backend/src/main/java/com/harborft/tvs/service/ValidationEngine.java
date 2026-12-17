package com.harborft.tvs.service;

import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.domain.ValidationResponse;
import com.harborft.tvs.persistence.Account;
import com.harborft.tvs.persistence.AccountRepository;
import com.harborft.tvs.persistence.Merchant;
import com.harborft.tvs.persistence.MerchantRepository;
import com.harborft.tvs.persistence.RuleConfig;
import com.harborft.tvs.persistence.RuleConfigRepository;
import com.harborft.tvs.rules.RuleContext;
import com.harborft.tvs.rules.RuleResult;
import com.harborft.tvs.rules.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Evaluates a transaction against all enabled rules, in order, returning the FIRST
 * failing reason code. ACCEPTED only if every enabled rule passes.
 *
 * <p>SECURITY: the engine is the authority. It must resolve account/merchant config
 * from the trusted datastore (never the client) and evaluate rules fail-closed. A rule
 * that has been disabled via {@code /api/rules} is skipped — but the schema rule and the
 * controller's Bean Validation remain, so disabling a single business rule can never
 * bypass boundary input validation.</p>
 *
 * <p>The wiring (constructor, rule ordering, the enabled/disabled lookup) is provided.
 * TODO (apprentice): implement the per-rule evaluation loop in {@link #evaluate}.</p>
 *
 * <p>Implementation note: the original TODO is retained as starter documentation.
 * The engine resolves configuration once and shares it with every enabled rule.</p>
 */
@Component
public class ValidationEngine {

    private final List<ValidationRule> rules;
    private final AccountRepository accountRepository;
    private final MerchantRepository merchantRepository;
    private final RuleConfigRepository ruleConfigRepository;

    public ValidationEngine(List<ValidationRule> rules,
                            AccountRepository accountRepository,
                            MerchantRepository merchantRepository,
                            RuleConfigRepository ruleConfigRepository) {

        // Defensive copy, sorted by declared order so evaluation order is deterministic.
        this.rules = rules.stream()
                .sorted(Comparator.comparingInt(ValidationRule::order))
                .toList();

        this.accountRepository = accountRepository;
        this.merchantRepository = merchantRepository;
        this.ruleConfigRepository = ruleConfigRepository;
    }

    /**
     * Evaluate the transaction. Does not persist — see {@link ValidationService}.
     *
     * <p>COMPLETE (apprentice): build a {@code RuleContext} from the transaction plus the
     * account/merchant resolved from the repositories, then run each ENABLED rule (use
     * {@link #isEnabled(ValidationRule)}) in order. Return the first failure's reason
     * code via {@code ValidationResponse.rejected(...)}; return
     * {@code ValidationResponse.accepted(...)} only if every enabled rule passes.</p>
     */
    public ValidationResponse evaluate(Transaction transaction) {

        // Fail closed when the transaction itself is missing.
        if (transaction == null) {
            return ValidationResponse.rejected(
                    ReasonCode.SCHEMA_INVALID,
                    null
            );
        }

        // Resolve account and merchant from trusted persistence.
        Account account = null;
        Merchant merchant = null;

        if (transaction.getAccountId() != null
                && !transaction.getAccountId().isBlank()) {
            account = accountRepository
                    .findByAccountId(transaction.getAccountId())
                    .orElse(null);
        }

        if (transaction.getMerchantId() != null
                && !transaction.getMerchantId().isBlank()) {
            merchant = merchantRepository
                    .findByMerchantId(transaction.getMerchantId())
                    .orElse(null);
        }

        // Share the trusted configuration with every rule.
        RuleContext context = new RuleContext(transaction, account, merchant);

        // COMPLETE: iterate the enabled rules in order, returning the first failure.
        // Each rule is expected to fail closed when required context is unavailable.
        for (ValidationRule rule : rules) {

            if (!isEnabled(rule)) {
                continue;
            }

            RuleResult result;

            try {
                result = rule.evaluate(context);
            } catch (RuntimeException exception) {
                // SECURITY: unexpected rule failures must never result in acceptance.
                return ValidationResponse.rejected(
                        ReasonCode.SCHEMA_INVALID,
                        transaction.getTransactionId()
                );
            }

            // A null result is also treated as a failure.
            if (result == null || !result.isPassed()) {

                ReasonCode reasonCode = result == null
                        || result.getReasonCode() == null
                        ? ReasonCode.SCHEMA_INVALID
                        : result.getReasonCode();

                return ValidationResponse.rejected(
                        reasonCode,
                        transaction.getTransactionId()
                );
            }
        }

        // Every enabled rule passed.
        return ValidationResponse.accepted(transaction.getTransactionId());
    }

    private boolean isEnabled(ValidationRule rule) {

        // SECURITY: default to ENABLED (fail-closed) when no config row exists — a rule
        // is only skipped when an admin has explicitly disabled it.
        return ruleConfigRepository.findById(rule.id())
                .map(RuleConfig::isEnabled)
                .orElse(true);
    }

    public List<ValidationRule> getRules() {
        return rules;
    }
}
