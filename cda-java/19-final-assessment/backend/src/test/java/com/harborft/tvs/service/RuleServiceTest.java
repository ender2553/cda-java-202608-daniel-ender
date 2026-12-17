package com.harborft.tvs.service;

import com.harborft.tvs.persistence.RuleConfig;
import com.harborft.tvs.persistence.RuleConfigRepository;
import com.harborft.tvs.rules.ValidationRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RuleServiceTest {

    private RuleConfigRepository repository;
    private ValidationRule firstRule;
    private ValidationRule secondRule;
    private RuleService service;

    @BeforeEach
    void setUp() {
        repository = mock(RuleConfigRepository.class);

        firstRule = rule("RULE_FIRST", "First rule", 10);
        secondRule = rule("RULE_SECOND", "Second rule", 20);

        service = new RuleService(
                repository,
                List.of(secondRule, firstRule)
        );

        when(repository.findById(anyString()))
                .thenReturn(Optional.empty());

        when(repository.save(any(RuleConfig.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void listsRegisteredRulesInOrder() {
        List<RuleConfig> result = service.listRules();

        assertThat(result).extracting(RuleConfig::getId)
                .containsExactly("RULE_FIRST", "RULE_SECOND");
    }

    @Test
    void createsMissingConfigurationsAsEnabled() {
        List<RuleConfig> result = service.listRules();

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(RuleConfig::isEnabled);

        verify(repository).save(argThat(config ->
                config.getId().equals("RULE_FIRST")
                        && config.getName().equals("First rule")
                        && config.isEnabled()
        ));

        verify(repository).save(argThat(config ->
                config.getId().equals("RULE_SECOND")
                        && config.getName().equals("Second rule")
                        && config.isEnabled()
        ));
    }

    @Test
    void returnsExistingConfigurationsWithoutReplacingThem() {
        RuleConfig existing = new RuleConfig(
                "RULE_FIRST",
                "Existing first rule",
                false
        );

        when(repository.findById("RULE_FIRST"))
                .thenReturn(Optional.of(existing));

        List<RuleConfig> result = service.listRules();

        assertThat(result.get(0)).isSameAs(existing);
        assertThat(result.get(0).isEnabled()).isFalse();

        verify(repository, never()).save(existing);
    }

    @Test
    void disablesExistingRule() {
        RuleConfig existing = new RuleConfig(
                "RULE_FIRST",
                "First rule",
                true
        );

        when(repository.findById("RULE_FIRST"))
                .thenReturn(Optional.of(existing));

        RuleConfig result = service.setEnabled("RULE_FIRST", false);

        assertThat(result.isEnabled()).isFalse();
        assertThat(result.getId()).isEqualTo("RULE_FIRST");

        verify(repository).save(existing);
    }

    @Test
    void enablesExistingRule() {
        RuleConfig existing = new RuleConfig(
                "RULE_FIRST",
                "First rule",
                false
        );

        when(repository.findById("RULE_FIRST"))
                .thenReturn(Optional.of(existing));

        RuleConfig result = service.setEnabled("RULE_FIRST", true);

        assertThat(result.isEnabled()).isTrue();

        verify(repository).save(existing);
    }

    @Test
    void createsMissingConfigurationWhenEnablingRule() {
        RuleConfig result = service.setEnabled("RULE_FIRST", true);

        assertThat(result.getId()).isEqualTo("RULE_FIRST");
        assertThat(result.getName()).isEqualTo("First rule");
        assertThat(result.isEnabled()).isTrue();

        verify(repository).save(any(RuleConfig.class));
    }

    @Test
    void createsMissingConfigurationWhenDisablingRule() {
        RuleConfig result = service.setEnabled("RULE_FIRST", false);

        assertThat(result.getId()).isEqualTo("RULE_FIRST");
        assertThat(result.isEnabled()).isFalse();

        verify(repository).save(any(RuleConfig.class));
    }

    @Test
    void rejectsUnknownRuleId() {
        assertThatThrownBy(() -> service.setEnabled("UNKNOWN_RULE", false))
                .isInstanceOf(NoSuchElementException.class);

        verify(repository, never()).save(any(RuleConfig.class));
    }

    @Test
    void returnsRegisteredRuleMetadata() {
        List<RuleConfig> result = service.listRules();

        assertThat(result.get(0).getId()).isEqualTo("RULE_FIRST");
        assertThat(result.get(0).getName()).isEqualTo("First rule");
        assertThat(result.get(1).getId()).isEqualTo("RULE_SECOND");
        assertThat(result.get(1).getName()).isEqualTo("Second rule");
    }

    private ValidationRule rule(String id, String name, int order) {
        ValidationRule rule = mock(ValidationRule.class);

        when(rule.id()).thenReturn(id);
        when(rule.name()).thenReturn(name);
        when(rule.order()).thenReturn(order);

        return rule;
    }
}
