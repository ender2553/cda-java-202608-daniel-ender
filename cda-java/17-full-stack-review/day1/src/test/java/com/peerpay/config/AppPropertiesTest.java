package com.peerpay.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class AppPropertiesTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsARealPassword() {
        assertThat(validator.validate(new AppProperties("s3cret-value"))).isEmpty();
    }

    @Test
    void rejectsMissingBlankAndUnresolvedPlaceholder() {
        assertThat(validator.validate(new AppProperties(null))).isNotEmpty();
        assertThat(validator.validate(new AppProperties("  "))).isNotEmpty();
        assertThat(validator.validate(new AppProperties("${PEERPAY_DB_PASSWORD}"))).isNotEmpty();
    }

    @Test
    void toStringNeverShowsThePassword() {
        assertThat(new AppProperties("s3cret-value").toString()).doesNotContain("s3cret-value");
    }
}
