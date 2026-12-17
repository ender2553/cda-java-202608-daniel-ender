package com.harborft.tvs.rules;

import com.harborft.tvs.TestData;
import com.harborft.tvs.domain.PaymentMethod;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaFormatRuleTest {

    private final SchemaFormatRule rule = new SchemaFormatRule();

    @Test
    void passesWhenAllRequiredFieldsAreValid() {
        assertThat(rule.evaluate(context(TestData.validTransaction())).isPassed())
                .isTrue();
    }

    @Test
    void rejectsNullContext() {
        assertRejected(null);
    }

    @Test
    void rejectsNullTransaction() {
        assertRejected(new RuleContext(null, null, null));
    }

    @Test
    void rejectsBlankTransactionId() {
        Transaction transaction = validTransaction();
        transaction.setTransactionId(" ");

        assertRejected(context(transaction));
    }

    @Test
    void rejectsMalformedTransactionId() {
        Transaction transaction = validTransaction();
        transaction.setTransactionId("not-a-uuid");

        assertRejected(context(transaction));
    }

    @Test
    void rejectsBlankAccountId() {
        Transaction transaction = validTransaction();
        transaction.setAccountId(" ");

        assertRejected(context(transaction));
    }

    @Test
    void rejectsNullAmount() {
        Transaction transaction = validTransaction();
        transaction.setAmount(null);

        assertRejected(context(transaction));
    }

    @Test
    void rejectsZeroAmount() {
        Transaction transaction = validTransaction();
        transaction.setAmount(BigDecimal.ZERO);

        assertRejected(context(transaction));
    }

    @Test
    void rejectsNegativeAmount() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("-10.00"));

        assertRejected(context(transaction));
    }

    @Test
    void rejectsAmountWithMoreThanTwoDecimalPlaces() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("10.001"));

        assertRejected(context(transaction));
    }

    @Test
    void rejectsAmountWithMoreThanFifteenIntegerDigits() {
        Transaction transaction = validTransaction();
        transaction.setAmount(new BigDecimal("1000000000000000"));

        assertRejected(context(transaction));
    }

    @Test
    void rejectsBlankCurrency() {
        Transaction transaction = validTransaction();
        transaction.setCurrency(" ");

        assertRejected(context(transaction));
    }

    @Test
    void rejectsLowercaseCurrency() {
        Transaction transaction = validTransaction();
        transaction.setCurrency("usd");

        assertRejected(context(transaction));
    }

    @Test
    void rejectsCurrencyWithIncorrectLength() {
        Transaction transaction = validTransaction();
        transaction.setCurrency("US");

        assertRejected(context(transaction));
    }

    @Test
    void rejectsBlankMerchantId() {
        Transaction transaction = validTransaction();
        transaction.setMerchantId(" ");

        assertRejected(context(transaction));
    }

    @Test
    void rejectsNullPaymentMethod() {
        Transaction transaction = validTransaction();
        transaction.setPaymentMethod(null);

        assertRejected(context(transaction));
    }

    @Test
    void rejectsNullTimestamp() {
        Transaction transaction = validTransaction();
        transaction.setTimestamp(null);

        assertRejected(context(transaction));
    }

    @Test
    void metadataIsStable() {
        assertThat(rule.id()).isEqualTo(SchemaFormatRule.ID);
        assertThat(rule.name()).isNotBlank();
        assertThat(rule.order()).isEqualTo(50);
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

    private void assertRejected(RuleContext context) {
        RuleResult result = rule.evaluate(context);

        assertThat(result.isPassed()).isFalse();
        assertThat(result.getReasonCode())
                .isEqualTo(ReasonCode.SCHEMA_INVALID);
    }
}

