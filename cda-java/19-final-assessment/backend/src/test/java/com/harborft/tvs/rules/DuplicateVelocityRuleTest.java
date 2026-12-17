package com.harborft.tvs.rules;

import com.harborft.tvs.TestData;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.persistence.AuditDecisionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DuplicateVelocityRuleTest {

    private AuditDecisionRepository auditRepository;
    private MutableClock clock;
    private DuplicateVelocityRule rule;

    @BeforeEach
    void setUp() {
        auditRepository = mock(AuditDecisionRepository.class);
        clock = new MutableClock(Instant.parse("2026-01-01T12:00:00Z"));
        rule = new DuplicateVelocityRule(auditRepository, clock, 60, 2);
        when(auditRepository.countByTransactionId(
                org.mockito.ArgumentMatchers.anyString()
        )).thenReturn(0L);
    }

    @Test
    void passesWhenTransactionIsNewAndVelocityIsBelowLimit() {
        RuleResult result = rule.evaluate(context(
                TestData.validTransaction()
        ));

        assertThat(result.isPassed()).isTrue();
    }

    @Test
    void rejectsWhenTransactionIdAlreadyExistsInAuditTrail() {
        Transaction transaction = TestData.validTransaction();

        when(auditRepository.countByTransactionId(
                transaction.getTransactionId()
        )).thenReturn(1L);

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void rejectsWhenAccountExceedsVelocityLimit() {
        assertThat(rule.evaluate(context(transaction("txn-1", "acct-1")))
                .isPassed()).isTrue();

        assertThat(rule.evaluate(context(transaction("txn-2", "acct-1")))
                .isPassed()).isTrue();

        assertRejected(rule.evaluate(
                context(transaction("txn-3", "acct-1"))
        ));
    }

    @Test
    void tracksVelocitySeparatelyForEachAccount() {
        rule.evaluate(context(transaction("txn-1", "acct-1")));
        rule.evaluate(context(transaction("txn-2", "acct-1")));

        RuleResult otherAccount = rule.evaluate(
                context(transaction("txn-3", "acct-2"))
        );

        assertThat(otherAccount.isPassed()).isTrue();
    }

    @Test
    void allowsTransactionAfterVelocityWindowExpires() {
        rule.evaluate(context(transaction("txn-1", "acct-1")));
        rule.evaluate(context(transaction("txn-2", "acct-1")));

        assertRejected(rule.evaluate(
                context(transaction("txn-3", "acct-1"))
        ));

        clock.advanceSeconds(61);

        RuleResult result = rule.evaluate(
                context(transaction("txn-4", "acct-1"))
        );

        assertThat(result.isPassed()).isTrue();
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
    void rejectsWhenTransactionIdIsBlank() {
        Transaction transaction = transaction(" ", "acct-1");

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void rejectsWhenAccountIdIsBlank() {
        Transaction transaction = transaction("txn-1", " ");

        assertRejected(rule.evaluate(context(transaction)));
    }

    @Test
    void rejectsZeroWindowConfiguration() {
        assertThatThrownBy(() ->
                new DuplicateVelocityRule(auditRepository, clock, 0, 2)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsZeroMaximumVelocityConfiguration() {
        assertThatThrownBy(() ->
                new DuplicateVelocityRule(auditRepository, clock, 60, 0)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void metadataIsStable() {
        assertThat(rule.id()).isEqualTo(DuplicateVelocityRule.ID);
        assertThat(rule.name()).isNotBlank();
        assertThat(rule.order()).isEqualTo(40);
    }

    private RuleContext context(Transaction transaction) {
        return new RuleContext(
                transaction,
                TestData.account(),
                TestData.merchant()
        );
    }

    private Transaction transaction(String transactionId, String accountId) {
        Transaction transaction = TestData.validTransaction();
        transaction.setTransactionId(transactionId);
        transaction.setAccountId(accountId);
        return transaction;
    }

    private void assertRejected(RuleResult result) {
        assertThat(result.isPassed()).isFalse();
        assertThat(result.getReasonCode())
                .isEqualTo(ReasonCode.DUPLICATE_TXN);
    }

    private static class MutableClock extends Clock {

        private Instant currentInstant;

        private MutableClock(Instant initialInstant) {
            this.currentInstant = initialInstant;
        }

        void advanceSeconds(long seconds) {
            currentInstant = currentInstant.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return currentInstant;
        }
    }
}
