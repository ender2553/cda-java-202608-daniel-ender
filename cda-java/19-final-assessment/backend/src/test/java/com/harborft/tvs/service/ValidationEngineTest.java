package com.harborft.tvs.service;

import com.harborft.tvs.TestData;
import com.harborft.tvs.domain.Decision;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.domain.ValidationResponse;
import com.harborft.tvs.persistence.AccountRepository;
import com.harborft.tvs.persistence.MerchantRepository;
import com.harborft.tvs.persistence.RuleConfig;
import com.harborft.tvs.persistence.RuleConfigRepository;
import com.harborft.tvs.rules.RuleResult;
import com.harborft.tvs.rules.ValidationRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ValidationEngineTest {

    private AccountRepository accountRepository;
    private MerchantRepository merchantRepository;
    private RuleConfigRepository ruleConfigRepository;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        merchantRepository = mock(MerchantRepository.class);
        ruleConfigRepository = mock(RuleConfigRepository.class);

        when(accountRepository.findByAccountId(anyString()))
                .thenReturn(Optional.empty());

        when(merchantRepository.findByMerchantId(anyString()))
                .thenReturn(Optional.empty());

        when(ruleConfigRepository.findById(anyString()))
                .thenReturn(Optional.empty());
    }

    @Test
    void acceptsWhenAllEnabledRulesPass() {
        ValidationRule rule = rule("RULE_ONE", 10, RuleResult.pass());

        enableRule("RULE_ONE", true);

        ValidationEngine engine = engine(rule);

        ValidationResponse response = engine.evaluate(TestData.validTransaction());

        assertThat(response.getDecision()).isEqualTo(Decision.ACCEPTED);
        assertThat(response.getReasonCode()).isNull();
    }

    @Test
    void rejectsWhenRuleFails() {
        ValidationRule rule = rule(
                "RULE_ONE",
                10,
                RuleResult.fail(ReasonCode.AMOUNT_OVER_LIMIT)
        );

        enableRule("RULE_ONE", true);

        ValidationEngine engine = engine(rule);

        ValidationResponse response = engine.evaluate(TestData.validTransaction());

        assertThat(response.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(response.getReasonCode())
                .isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);
    }

    @Test
    void evaluatesRulesInDeclaredOrder() {
        ValidationRule laterRule = rule("RULE_LATE", 20, RuleResult.pass());
        ValidationRule earlierRule = rule("RULE_EARLY", 10, RuleResult.pass());

        enableRule("RULE_LATE", true);
        enableRule("RULE_EARLY", true);

        ValidationEngine engine = engine(laterRule, earlierRule);

        engine.evaluate(TestData.validTransaction());

        verify(earlierRule).evaluate(any());
        verify(laterRule).evaluate(any());

        assertThat(engine.getRules())
                .containsExactly(earlierRule, laterRule);
    }

    @Test
    void stopsAfterFirstFailingRule() {
        ValidationRule firstRule = rule(
                "RULE_FIRST",
                10,
                RuleResult.fail(ReasonCode.AMOUNT_OVER_LIMIT)
        );

        ValidationRule secondRule = rule(
                "RULE_SECOND",
                20,
                RuleResult.fail(ReasonCode.CURRENCY_NOT_ALLOWED)
        );

        enableRule("RULE_FIRST", true);
        enableRule("RULE_SECOND", true);

        ValidationEngine engine = engine(firstRule, secondRule);

        ValidationResponse response = engine.evaluate(TestData.validTransaction());

        assertThat(response.getReasonCode())
                .isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);

        verify(firstRule).evaluate(any());
        verify(secondRule, never()).evaluate(any());
    }

    @Test
    void skipsExplicitlyDisabledRules() {
        ValidationRule disabledRule = rule(
                "RULE_DISABLED",
                10,
                RuleResult.fail(ReasonCode.AMOUNT_OVER_LIMIT)
        );

        ValidationRule enabledRule = rule(
                "RULE_ENABLED",
                20,
                RuleResult.pass()
        );

        enableRule("RULE_DISABLED", false);
        enableRule("RULE_ENABLED", true);

        ValidationEngine engine = engine(disabledRule, enabledRule);

        ValidationResponse response = engine.evaluate(TestData.validTransaction());

        assertThat(response.getDecision()).isEqualTo(Decision.ACCEPTED);

        verify(disabledRule, never()).evaluate(any());
        verify(enabledRule).evaluate(any());
    }

    @Test
    void treatsMissingRuleConfigurationAsEnabled() {
        ValidationRule rule = rule(
                "RULE_MISSING_CONFIG",
                10,
                RuleResult.fail(ReasonCode.ACCOUNT_ON_HOLD)
        );

        when(ruleConfigRepository.findById("RULE_MISSING_CONFIG"))
                .thenReturn(Optional.empty());

        ValidationEngine engine = engine(rule);

        ValidationResponse response = engine.evaluate(TestData.validTransaction());

        assertThat(response.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(response.getReasonCode())
                .isEqualTo(ReasonCode.ACCOUNT_ON_HOLD);

        verify(rule).evaluate(any());
    }

    @Test
    void rejectsWhenRuleThrowsRuntimeException() {
        ValidationRule failingRule = mock(ValidationRule.class);

        when(failingRule.id()).thenReturn("RULE_EXCEPTION");
        when(failingRule.order()).thenReturn(10);
        when(failingRule.evaluate(any()))
                .thenThrow(new IllegalStateException("Internal rule failure"));

        enableRule("RULE_EXCEPTION", true);

        ValidationEngine engine = engine(failingRule);

        Transaction transaction = TestData.validTransaction();
        ValidationResponse response = engine.evaluate(transaction);

        assertThat(response.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(response.getReasonCode()).isEqualTo(ReasonCode.SCHEMA_INVALID);
        assertThat(response.getTransactionId()).isEqualTo(transaction.getTransactionId());
    }

    @Test
    void rejectsWhenRuleReturnsNullResult() {
        ValidationRule nullRule = mock(ValidationRule.class);

        when(nullRule.id()).thenReturn("RULE_NULL");
        when(nullRule.order()).thenReturn(10);
        when(nullRule.evaluate(any())).thenReturn(null);

        enableRule("RULE_NULL", true);

        ValidationEngine engine = engine(nullRule);

        ValidationResponse response = engine.evaluate(TestData.validTransaction());

        assertThat(response.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(response.getReasonCode()).isEqualTo(ReasonCode.SCHEMA_INVALID);
    }

    @Test
    void rejectsWhenFailedRuleHasNullReasonCode() {
        ValidationRule rule = mock(ValidationRule.class);

        when(rule.id()).thenReturn("RULE_NULL_REASON");
        when(rule.order()).thenReturn(10);
        when(rule.evaluate(any())).thenReturn(RuleResult.fail(null));

        enableRule("RULE_NULL_REASON", true);

        ValidationEngine engine = engine(rule);

        ValidationResponse response = engine.evaluate(TestData.validTransaction());

        assertThat(response.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(response.getReasonCode()).isEqualTo(ReasonCode.SCHEMA_INVALID);
    }

    @Test
    void rejectsNullTransaction() {
        ValidationEngine engine = engine();

        ValidationResponse response = engine.evaluate(null);

        assertThat(response.getDecision()).isEqualTo(Decision.REJECTED);
        assertThat(response.getReasonCode()).isEqualTo(ReasonCode.SCHEMA_INVALID);
        assertThat(response.getTransactionId()).isNull();

        verifyNoInteractions(accountRepository, merchantRepository);
    }

    @Test
    void resolvesAccountAndMerchantFromRepositories() {
        ValidationRule rule = rule("RULE_ONE", 10, RuleResult.pass());

        enableRule("RULE_ONE", true);

        when(accountRepository.findByAccountId("acct-001"))
                .thenReturn(Optional.of(TestData.account()));

        when(merchantRepository.findByMerchantId("merch-001"))
                .thenReturn(Optional.of(TestData.merchant()));

        ValidationEngine engine = engine(rule);

        engine.evaluate(TestData.validTransaction());

        verify(accountRepository).findByAccountId("acct-001");
        verify(merchantRepository).findByMerchantId("merch-001");
    }

    @Test
    void returnsRegisteredRules() {
        ValidationRule first = rule("RULE_ONE", 10, RuleResult.pass());
        ValidationRule second = rule("RULE_TWO", 20, RuleResult.pass());

        ValidationEngine engine = engine(first, second);

        assertThat(engine.getRules()).containsExactly(first, second);
    }

    private ValidationEngine engine(ValidationRule... rules) {
        return new ValidationEngine(
                List.of(rules),
                accountRepository,
                merchantRepository,
                ruleConfigRepository
        );
    }

    private ValidationRule rule(String id, int order, RuleResult result) {
        ValidationRule rule = mock(ValidationRule.class);

        when(rule.id()).thenReturn(id);
        when(rule.order()).thenReturn(order);
        when(rule.evaluate(any())).thenReturn(result);

        return rule;
    }

    private void enableRule(String id, boolean enabled) {
        when(ruleConfigRepository.findById(id))
                .thenReturn(Optional.of(new RuleConfig(id, id, enabled)));
    }
}
