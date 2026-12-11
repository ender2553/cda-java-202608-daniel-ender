package com.harborft.tvs.config;

import com.harborft.tvs.persistence.AccountRepository;
import com.harborft.tvs.persistence.MerchantRepository;
import com.harborft.tvs.persistence.RuleConfigRepository;
import com.harborft.tvs.rules.ValidationRule;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds account, merchant, and rule config for dev/demo runs.
 * Excluded from the "test" profile so tests control their own fixtures.
 *
 * <p>TODO (apprentice): seed enough data to demo the service end-to-end — at least one
 * active account with a per-transaction limit, an on-hold account, an inactive account,
 * a low-limit account; one or more merchants with allowed-currency lists; and a
 * {@code RuleConfig} row (enabled) for every registered rule. Guard each insert so a
 * restart does not duplicate rows (e.g. only seed when the repository is empty).</p>
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final AccountRepository accountRepository;
    private final MerchantRepository merchantRepository;
    private final RuleConfigRepository ruleConfigRepository;
    private final List<ValidationRule> rules;

    public DataSeeder(AccountRepository accountRepository,
                      MerchantRepository merchantRepository,
                      RuleConfigRepository ruleConfigRepository,
                      List<ValidationRule> rules) {
        this.accountRepository = accountRepository;
        this.merchantRepository = merchantRepository;
        this.ruleConfigRepository = ruleConfigRepository;
        this.rules = rules;
    }

    @Override
    public void run(String... args) {
        // TODO: seed accounts, merchants, and one RuleConfig per registered rule.
        //  Left as a no-op stub so the app starts; the service will reject everything
        //  fail-closed until you both implement the rules and seed their config.
    }
}
