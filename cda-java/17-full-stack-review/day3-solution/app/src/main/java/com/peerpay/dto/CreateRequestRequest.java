package com.peerpay.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Ask a named payer for money (FR-23). The requester is the token's user, never a field. */
public record CreateRequestRequest(
        @NotNull(message = "This field is required.")
        @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$", message = "Use 3 to 20 letters, numbers, or underscores.")
        String payerHandle,

        @NotNull(message = "This field is required.")
        @Digits(integer = 7, fraction = 2, message = "Use dollars and cents, like 25.00.")
        @DecimalMin(value = "0.01", message = "The amount must be at least 0.01.")
        @DecimalMax(value = "5000.00", message = "The amount must be at most 5000.00.")
        BigDecimal amount,

        @Size(max = 280, message = "Use at most 280 characters.")
        @Pattern(regexp = "^[^\\x00]*$", message = "That character is not allowed.")
        String memo) {
}
