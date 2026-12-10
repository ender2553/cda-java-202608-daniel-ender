package com.peerpay.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

/** BCrypt reads only the first 72 BYTES, so a length counted in characters is not enough (FR-06). */
public class MaxUtf8BytesValidator implements ConstraintValidator<MaxUtf8Bytes, String> {

    private int max;

    @Override
    public void initialize(MaxUtf8Bytes constraint) {
        max = constraint.value();
    }

    @Override
    public boolean isValid(String text, ConstraintValidatorContext context) {
        return text == null || text.getBytes(StandardCharsets.UTF_8).length <= max; // null: @NotNull reports it
    }
}
