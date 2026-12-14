package com.harborft.tvs.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Inbound payment transaction to validate. This is a request DTO, not a JPA entity:
 * the service never persists raw client input — only the derived, immutable
 * {@link com.harborft.tvs.persistence.AuditDecision}.
 *
 * <p>SECURITY: Bean Validation constraints are the first line of boundary input
 * validation. Combined with the explicit checks in {@code SchemaFormatRule} they
 * enforce a fail-closed contract before any value reaches the persistence layer.</p>
 */
public class Transaction {

    // SECURITY: UUID format enforced at the boundary — rejects injection/overflow payloads in the id.
    @NotBlank
    @Pattern(
            regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
            message = "transactionId must be a UUID"
    )
    private String transactionId;

    @NotBlank
    @Size(max = 64)
    private String accountId;

    // SECURITY: amount must be present and positive; bounds enforced again in AmountBoundsRule (defense in depth).
    @NotNull
    @DecimalMin(value = "0.00", inclusive = false, message = "amount must be positive")
    @Digits(integer = 15, fraction = 2, message = "amount has too many digits")
    private BigDecimal amount;

    // SECURITY: ISO-4217 shape (3 upper-case letters) enforced before allow-list lookup.
    @NotBlank
    @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter ISO-4217 code")
    private String currency;

    @NotBlank
    @Size(max = 64)
    private String merchantId;

    @NotNull
    private PaymentMethod paymentMethod;

    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private OffsetDateTime timestamp;

    // SECURITY: free-text reference is length-capped; it is NEVER concatenated into a query.
    @Size(max = 256)
    private String reference;

    public Transaction() {
    }

    public Transaction(String transactionId, String accountId, BigDecimal amount, String currency,
                       String merchantId, PaymentMethod paymentMethod, OffsetDateTime timestamp, String reference) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.amount = amount;
        this.currency = currency;
        this.merchantId = merchantId;
        this.paymentMethod = paymentMethod;
        this.timestamp = timestamp;
        this.reference = reference;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(OffsetDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }
}
