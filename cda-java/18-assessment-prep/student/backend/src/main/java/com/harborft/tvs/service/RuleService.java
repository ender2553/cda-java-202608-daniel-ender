package com.harborft.tvs.service;

import com.harborft.tvs.persistence.RuleConfig;
import com.harborft.tvs.persistence.RuleConfigRepository;
import com.harborft.tvs.rules.ValidationRule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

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
     * TODO (apprentice): return the persisted {@link RuleConfig} for every registered
     * rule in rule order, backfilling a default (enabled) config for any rule that has
     * no row yet.
     */
    @Transactional(readOnly = true)
    public List<RuleConfig> listRules() {
        // TODO: implement. Until then return an empty list so callers compile.
        return List.of();
    }

    /**
     * SECURITY: only a known, registered rule id may be toggled — an arbitrary id from
     * the client must be rejected (e.g. {@code NoSuchElementException}) rather than
     * silently creating a phantom rule.
     *
     * <p>TODO (apprentice): look up the registered rule by id, load-or-create its
     * {@link RuleConfig}, set the enabled flag, and save it.</p>
     */
    @Transactional
    public RuleConfig setEnabled(String id, boolean enabled) {
        // TODO: implement per the rule spec (reject unknown ids; persist the new state).
        throw new UnsupportedOperationException("setEnabled not implemented");
    }
}
