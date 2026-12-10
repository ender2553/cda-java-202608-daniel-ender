package com.peerpay.domain;

/** Every action the audit log can record. All 12 are allowed by the Day 1 CHECK constraint. */
public enum AuditAction {
    REGISTER,
    LOGIN_SUCCESS,
    LOGIN_FAILURE,
    LOCKOUT,
    TOPUP,
    TRANSFER,
    REQUEST_CREATED,
    REQUEST_ACCEPTED,
    REQUEST_DECLINED,
    REQUEST_CANCELLED,
    FREEZE,
    UNFREEZE
}
