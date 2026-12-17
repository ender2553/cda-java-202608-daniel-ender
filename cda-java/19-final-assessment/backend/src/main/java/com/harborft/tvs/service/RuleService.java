package com.harborft.tvs.service;

import com.harborft.tvs.persistence.RuleConfig;
import com.harborft.tvs.persistence.RuleConfigRepository;
import com.harborft.tvs.rules.ValidationRule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Manages the enable/disable state of validation rules for {@code /api/rules}.
 * Reconciles the registered {@link ValidationRule} beans with their persisted config.
 *
 * <p>The constructor wiring (sorted rule list + repository) is provided.
 * TODO (apprentice): implement {@link #listRules()} and {@link #setEnabled(String, boolean)}.</p>
 */
@Service
public class RuleService {

    private final RuleConfigRepository repository;
    private final List<ValidationRule> rules;

    public RuleService(RuleConfigRepository repository, List<ValidationRule> rules) {
        this.repository = repository;
        this.rules = rules.stream()
                .sorted(Comparator.comparingInt(ValidationRule::order))
                .toList();
    }

    /**
     * COMPLETE (apprentice): return the persisted {@link RuleConfig} for every registered
     * rule in rule order, backfilling a default (enabled) config for any rule that has
     * no row yet.
     *
     * Implementation note: Missing configurations are created as enabled and saved.
     * The transaction is writable because this method may insert configuration rows.
     */
    @Transactional
    public List<RuleConfig> listRules() {
        return rules.stream()
                .map(rule -> repository.findById(rule.id())
                        .orElseGet(() -> repository.save(
                                new RuleConfig(rule.id(), rule.name(), true)
                        )))
                .toList();
    }

    /**
     * SECURITY: only a known, registered rule id may be toggled — an arbitrary id from
     * the client must be rejected (e.g. {@code NoSuchElementException}) rather than
     * silently creating a phantom rule.
     *
     * <p>COMPLETE (apprentice): look up the registered rule by id, load-or-create its
     * {@link RuleConfig}, set the enabled flag, and save it.</p>
     *
     * Implementation note: Unknown rule IDs are rejected. A known rule without an
     * existing configuration is created enabled before applying the requested state.
     */
    @Transactional
    public RuleConfig setEnabled(String id, boolean enabled) {
        ValidationRule registeredRule = rules.stream()
                .filter(rule -> rule.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Unknown rule id"));

        RuleConfig config = repository.findById(registeredRule.id())
                .orElseGet(() -> new RuleConfig(
                        registeredRule.id(),
                        registeredRule.name(),
                        true
                ));

        config.setEnabled(enabled);
        return repository.save(config);
    }
}
