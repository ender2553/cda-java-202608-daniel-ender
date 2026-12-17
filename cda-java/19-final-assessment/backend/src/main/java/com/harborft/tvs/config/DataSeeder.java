package com.harborft.tvs.config;

import com.harborft.tvs.persistence.Account;
import com.harborft.tvs.persistence.AccountRepository;
import com.harborft.tvs.persistence.Merchant;
import com.harborft.tvs.persistence.MerchantRepository;
import com.harborft.tvs.persistence.RuleConfig;
import com.harborft.tvs.persistence.RuleConfigRepository;
import com.harborft.tvs.rules.ValidationRule;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Seeds account, merchant, and rule config for dev/demo runs.
 * Excluded from the "test" profile so tests control their own fixtures.
 *
 * <p>COMPLETE (apprentice): seed enough data to demo the service end-to-end — at least one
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
        // COMPLETE: seed accounts, merchants, and one RuleConfig per registered rule.
        // Left as a no-op stub so the app starts; the service will reject everything
        // fail-closed until you both implement the rules and seed their config.

        // Implementation: seed each account only if its ID does not already exist.
        seedAccount(new Account(
                "ACC-ACTIVE",
                new BigDecimal("1000.00"),
                true,
                false
        ));

        seedAccount(new Account(
                "ACC-HOLD",
                new BigDecimal("1000.00"),
                true,
                true
        ));

        seedAccount(new Account(
                "ACC-INACTIVE",
                new BigDecimal("1000.00"),
                false,
                false
        ));

        seedAccount(new Account(
                "ACC-LOW",
                new BigDecimal("100.00"),
                true,
                false
        ));

        // Implementation: seed merchants with their permitted currencies.
        seedMerchant(new Merchant(
                "MERCHANT-GLOBAL",
                Set.of("USD", "EUR", "GBP")
        ));

        seedMerchant(new Merchant(
                "MERCHANT-US",
                Set.of("USD")
        ));

        // Implementation: create an enabled configuration for every registered rule.
        rules.stream()
                .sorted(Comparator.comparingInt(ValidationRule::order))
                .forEach(rule -> {
                    if (!ruleConfigRepository.existsById(rule.id())) {
                        ruleConfigRepository.save(
                                new RuleConfig(rule.id(), rule.name(), true)
                        );
                    }
                });
    }

    private void seedAccount(Account account) {
        if (!accountRepository.existsById(account.getAccountId())) {
            accountRepository.save(account);
        }
    }

    private void seedMerchant(Merchant merchant) {
        if (!merchantRepository.existsById(merchant.getMerchantId())) {
            merchantRepository.save(merchant);
        }
    }
}
