package com.harborft.tvs.rules;

import com.harborft.tvs.TestData;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AmountBoundsRuleTest {

    private final AmountBoundsRule rule = new AmountBoundsRule();

    @Test
    void passesWhenAmountWithinLimit() {
        Transaction t = TestData.validTransaction();
        t.setAmount(new BigDecimal("100.00"));
        RuleContext ctx = new RuleContext(t, TestData.account(), TestData.merchant());
        assertThat(rule.evaluate(ctx).isPassed()).isTrue();
    }

    @Test
    void failsWhenAmountOverLimit() {
        Transaction t = TestData.validTransaction();
        t.setAmount(new BigDecimal("99999.00"));
        RuleContext ctx = new RuleContext(t, TestData.lowLimitAccount(), TestData.merchant());
        RuleResult r = rule.evaluate(ctx);
        assertThat(r.isPassed()).isFalse();
        assertThat(r.getReasonCode()).isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);
    }

    @Test
    void failsWhenAmountZeroOrNegative() {
        Transaction t = TestData.validTransaction();
        t.setAmount(new BigDecimal("0.00"));
        RuleContext ctx = new RuleContext(t, TestData.account(), TestData.merchant());
        assertThat(rule.evaluate(ctx).getReasonCode()).isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);

        t.setAmount(new BigDecimal("-5.00"));
        assertThat(rule.evaluate(ctx).getReasonCode()).isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);
    }

    @Test
    void failsClosedWhenAmountNull() {
        Transaction t = TestData.validTransaction();
        t.setAmount(null);
        RuleContext ctx = new RuleContext(t, TestData.account(), TestData.merchant());
        assertThat(rule.evaluate(ctx).getReasonCode()).isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);
    }

    @Test
    void failsClosedWhenAccountUnknown() {
        Transaction t = TestData.validTransaction();
        RuleContext ctx = new RuleContext(t, null, TestData.merchant());
        assertThat(rule.evaluate(ctx).getReasonCode()).isEqualTo(ReasonCode.AMOUNT_OVER_LIMIT);
    }

    @Test
    void metadataIsStable() {
        assertThat(rule.id()).isEqualTo(AmountBoundsRule.ID);
        assertThat(rule.name()).isNotBlank();
        assertThat(rule.order()).isEqualTo(10);
    }
}
