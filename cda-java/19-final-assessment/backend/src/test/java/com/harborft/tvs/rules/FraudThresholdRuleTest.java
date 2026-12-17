package com.harborft.tvs.rules;

import com.harborft.tvs.TestData;
import com.harborft.tvs.domain.PaymentMethod;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class FraudThresholdRuleTest {

    private final FraudThresholdRule rule = new FraudThresholdRule(80);

    @Test
    void passesWhenTransactionHasLowRiskScore() {
        assertThat(rule.evaluate(context(validTransaction())).isPassed())
                .isTrue();
    }

    @Test
    void rejectsWhenHighAmountAndFlaggedReferenceCombine() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("9000.00"));
        transaction.setReference("urgent payment");

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void addsRiskForAmountAtLeastNinetyPercentOfLimit() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("9000.00"));
        transaction.setPaymentMethod(PaymentMethod.WALLET);

        // 50 amount points + 15 wallet points = 65.
        assertThat(rule.evaluate(context(transaction)).isPassed()).isTrue();
    }

    @Test
    void addsRiskForAmountAtLeastSeventyFivePercentOfLimit() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("7500.00"));
        transaction.setPaymentMethod(PaymentMethod.WALLET);

        // 30 amount points + 15 wallet points = 45.
        assertThat(rule.evaluate(context(transaction)).isPassed()).isTrue();
    }

    @Test
    void addsRiskForAmountAtLeastFiftyPercentOfLimit() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("5000.00"));
        transaction.setPaymentMethod(PaymentMethod.WALLET);

        // 15 amount points + 15 wallet points = 30.
        assertThat(rule.evaluate(context(transaction)).isPassed()).isTrue();
    }

    @Test
    void rejectsWhenConfiguredThresholdIsReached() {
        FraudThresholdRule lowThresholdRule = new FraudThresholdRule(10);

        Transaction transaction = validTransaction();
        transaction.setPaymentMethod(PaymentMethod.CARD);

        // CARD contributes exactly 10 points.
        assertRejected(lowThresholdRule.evaluate(context(transaction)));
    }

    @Test
    void addsRiskForCardPaymentMethod() {
        FraudThresholdRule lowThresholdRule = new FraudThresholdRule(10);

        Transaction transaction = validTransaction();
        transaction.setPaymentMethod(PaymentMethod.CARD);

        assertRejected(lowThresholdRule.evaluate(context(transaction)));
    }

    @Test
    void addsRiskForAchPaymentMethod() {
        FraudThresholdRule lowThresholdRule = new FraudThresholdRule(5);

        Transaction transaction = validTransaction();
        transaction.setPaymentMethod(PaymentMethod.ACH);

        assertRejected(lowThresholdRule.evaluate(context(transaction)));
    }

    @Test
    void addsRiskForWalletPaymentMethod() {
        FraudThresholdRule lowThresholdRule = new FraudThresholdRule(15);

        Transaction transaction = validTransaction();
        transaction.setPaymentMethod(PaymentMethod.WALLET);

        assertRejected(lowThresholdRule.evaluate(context(transaction)));
    }

    @Test
    void rejectsWhenReferenceContainsFlaggedKeyword() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("9000.00"));
        transaction.setReference("urgent");

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void detectsFlaggedKeywordsWithoutCaseSensitivity() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("9000.00"));
        transaction.setReference("URGENT PAYMENT");

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void passesWhenReferenceDoesNotContainFlaggedKeywords() {
        Transaction transaction = validTransaction();
        transaction.setReference("regular invoice payment");

        assertThat(rule.evaluate(context(transaction)).isPassed())
                .isTrue();
    }

    @Test
    void passesWhenReferenceIsNull() {
        Transaction transaction = validTransaction();
        transaction.setReference(null);

        assertThat(rule.evaluate(context(transaction)).isPassed())
                .isTrue();
    }

    @Test
    void rejectsWhenAccountIsUnknown() {
        RuleContext context = new RuleContext(
                validTransaction(),
                null,
                TestData.merchant()
        );

        assertRejected(rule.evaluate(context));
    }

    @Test
    void rejectsWhenAccountLimitIsInvalid() {
        com.harborft.tvs.persistence.Account account =
                new com.harborft.tvs.persistence.Account(
                        "acct-invalid",
                        BigDecimal.ZERO,
                        true,
                        false
                );

        RuleContext context = new RuleContext(
                validTransaction(),
                account,
                TestData.merchant()
        );

        assertRejected(rule.evaluate(context));
    }

    @Test
    void rejectsWhenAmountIsNull() {
        Transaction transaction = validTransaction();
        transaction.setAmount(null);

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void rejectsWhenPaymentMethodIsNull() {
        Transaction transaction = validTransaction();
        transaction.setPaymentMethod(null);

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void rejectsWhenContextIsNull() {
        assertRejected(rule.evaluate(null));
    }

    @Test
    void rejectsWhenTransactionIsNull() {
        assertRejected(rule.evaluate(new RuleContext(null, null, null)));
    }

    @Test
    void metadataIsStable() {
        assertThat(rule.id()).isEqualTo(FraudThresholdRule.ID);
        assertThat(rule.name()).isNotBlank();
        assertThat(rule.order()).isEqualTo(60);
    }

    private Transaction validTransaction() {
        return TestData.validTransaction();
    }

    private RuleContext context(Transaction transaction) {
        return new RuleContext(
                transaction,
                TestData.account(),
                TestData.merchant()
        );
    }

    private void assertRejected(RuleResult result) {
        assertThat(result.isPassed()).isFalse();
        assertThat(result.getReasonCode())
                .isEqualTo(ReasonCode.RISK_THRESHOLD);
    }
}
