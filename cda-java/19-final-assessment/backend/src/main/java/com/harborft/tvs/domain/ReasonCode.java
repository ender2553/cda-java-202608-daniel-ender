package com.harborft.tvs.domain;

/**
 * Machine-readable reason a transaction was rejected. Part of the shared API contract.
 * Each value maps to exactly one validation rule.
 */
public enum ReasonCode {
    AMOUNT_OVER_LIMIT,
    CURRENCY_NOT_ALLOWED,
    ACCOUNT_ON_HOLD,
    DUPLICATE_TXN,
    SCHEMA_INVALID,
    RISK_THRESHOLD
}
