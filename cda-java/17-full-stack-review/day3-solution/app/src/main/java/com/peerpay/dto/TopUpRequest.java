package com.peerpay.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Add money from the one fake source (FR-20). No balance field exists, so a client-sent balance is never bound. */
public record TopUpRequest(
        @NotNull(message = "This field is required.")
        @Digits(integer = 7, fraction = 2, message = "Use dollars and cents, like 25.00.")
        @DecimalMin(value = "1.00", message = "The amount must be at least 1.00.")
        @DecimalMax(value = "1000.00", message = "The amount must be at most 1000.00.")
        BigDecimal amount) {
}
