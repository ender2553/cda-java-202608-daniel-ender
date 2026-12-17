package com.harborft.tvs.rules;

import com.harborft.tvs.TestData;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccountStatusRuleTest {

    private final AccountStatusRule rule = new AccountStatusRule();

    @Test
    void passesWhenAccountIsActiveAndNotOnHold() {
        Transaction transaction = TestData.validTransaction();

        RuleContext context = new RuleContext(
                transaction,
                TestData.account(),
                TestData.merchant()
        );

        assertThat(rule.evaluate(context).isPassed()).isTrue();
    }

    @Test
    void failsWhenAccountIsOnHold() {
        Transaction transaction = TestData.validTransaction();

        RuleContext context = new RuleContext(
                transaction,
                TestData.heldAccount(),
                TestData.merchant()
        );

        assertRejected(context);
    }

    @Test
    void failsWhenAccountIsInactive() {
        Transaction transaction = TestData.validTransaction();

        RuleContext context = new RuleContext(
                transaction,
                TestData.closedAccount(),
                TestData.merchant()
        );

        assertRejected(context);
    }

    @Test
    void failsWhenAccountIsUnknown() {
        Transaction transaction = TestData.validTransaction();

        RuleContext context = new RuleContext(
                transaction,
                null,
                TestData.merchant()
        );

        assertRejected(context);
    }

    @Test
    void failsWhenContextIsNull() {
        assertRejected(null);
    }

    @Test
    void metadataIsStable() {
        assertThat(rule.id()).isEqualTo(AccountStatusRule.ID);
        assertThat(rule.name()).isNotBlank();
        assertThat(rule.order()).isEqualTo(30);
    }

    private void assertRejected(RuleContext context) {
        RuleResult result = rule.evaluate(context);

        assertThat(result.isPassed()).isFalse();
        assertThat(result.getReasonCode())
                .isEqualTo(ReasonCode.ACCOUNT_ON_HOLD);
    }
}

