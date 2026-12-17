import com.harborft.tvs.TestData;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.persistence.Merchant;
import com.harborft.tvs.rules.CurrencyAllowListRule;
import com.harborft.tvs.rules.RuleContext;
import com.harborft.tvs.rules.RuleResult;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CurrencyAllowListRuleTest {

    private final CurrencyAllowListRule rule = new CurrencyAllowListRule();

    @Test
    void passesWhenCurrencyIsAllowed() {
        Transaction transaction = TestData.validTransaction();

        RuleContext context = new RuleContext(
                transaction,
                TestData.account(),
                TestData.merchant()
        );

        assertThat(rule.evaluate(context).isPassed()).isTrue();
    }

    @Test
    void failsWhenCurrencyIsNotAllowed() {
        Transaction transaction = TestData.validTransaction();
        transaction.setCurrency("JPY");

        RuleContext context = new RuleContext(
                transaction,
                TestData.account(),
                TestData.merchant()
        );

        RuleResult result = rule.evaluate(context);

        assertThat(result.isPassed()).isFalse();
        assertThat(result.getReasonCode())
                .isEqualTo(ReasonCode.CURRENCY_NOT_ALLOWED);
    }

    @Test
    void failsWhenMerchantIsUnknown() {
        Transaction transaction = TestData.validTransaction();

        RuleContext context = new RuleContext(
                transaction,
                TestData.account(),
                null
        );

        assertRejected(context);
    }

    @Test
    void failsWhenMerchantAllowListIsEmpty() {
        Transaction transaction = TestData.validTransaction();

        Merchant merchant = new Merchant("empty-merchant", Set.of());

        RuleContext context = new RuleContext(
                transaction,
                TestData.account(),
                merchant
        );

        assertRejected(context);
    }

    @Test
    void failsWhenCurrencyIsNull() {
        Transaction transaction = TestData.validTransaction();
        transaction.setCurrency(null);

        RuleContext context = new RuleContext(
                transaction,
                TestData.account(),
                TestData.merchant()
        );

        assertRejected(context);
    }

    @Test
    void failsWhenCurrencyIsBlank() {
        Transaction transaction = TestData.validTransaction();
        transaction.setCurrency(" ");

        RuleContext context = new RuleContext(
                transaction,
                TestData.account(),
                TestData.merchant()
        );

        assertRejected(context);
    }

    @Test
    void failsWhenContextIsNull() {
        assertRejected(null);
    }

    @Test
    void failsWhenTransactionIsNull() {
        RuleContext context = new RuleContext(
                null,
                TestData.account(),
                TestData.merchant()
        );

        assertRejected(context);
    }

    @Test
    void metadataIsStable() {
        assertThat(rule.id())
                .isEqualTo(CurrencyAllowListRule.ID);
        assertThat(rule.name()).isNotBlank();
        assertThat(rule.order()).isEqualTo(20);
    }

    private void assertRejected(RuleContext context) {
        RuleResult result = rule.evaluate(context);

        assertThat(result.isPassed()).isFalse();
        assertThat(result.getReasonCode())
                .isEqualTo(ReasonCode.CURRENCY_NOT_ALLOWED);
    }
}
