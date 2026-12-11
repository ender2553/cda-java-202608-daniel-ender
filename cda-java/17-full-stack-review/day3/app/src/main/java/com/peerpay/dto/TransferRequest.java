package com.peerpay.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * What a client may send to pay someone (FR-21). There is no sender and no balance here: who is paying
 * comes from the token. Every rule mirrors a database CHECK, so the DB never has to be the one to say no (T31, T43).
 */
public record TransferRequest(
        @NotNull(message = "This field is required.")
        @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$", message = "Use 3 to 20 letters, numbers, or underscores.")
        String recipientHandle,

        // Mirrors ck_tx_shape (0.01 to 5000.00) and NUMERIC(12,2): at most 2 decimals, never a double.
        @NotNull(message = "This field is required.")
        @Digits(integer = 7, fraction = 2, message = "Use dollars and cents, like 25.00.")
        @DecimalMin(value = "0.01", message = "The amount must be at least 0.01.")
        @DecimalMax(value = "5000.00", message = "The amount must be at most 5000.00.")
        BigDecimal amount,

        // Characters (UTF-16 units here; the database counts code points, so Java is slightly stricter). No NUL.
        @Size(max = 280, message = "Use at most 280 characters.")
        @Pattern(regexp = "^[^\\x00]*$", message = "That character is not allowed.")
        String memo) {
}
