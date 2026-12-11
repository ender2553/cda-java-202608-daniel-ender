package com.peerpay.domain;

import java.time.Instant;

/**
 * What login needs from app_user, including the password hash. Used ONLY by AuthService.
 * toString is overridden so the hash can never reach a log line by accident (FR-06, T7).
 */
public record UserCredentials(
        long id,
        String handle,
        String passwordHash,
        Role role,
        boolean frozen,
        Instant lockedUntil) {

    /** True while the lock set by too many failed logins is still running (FR-13). */
    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    @Override
    public String toString() {
        return "UserCredentials[id=" + id + ", handle=" + handle + ", passwordHash=****, role=" + role
                + ", frozen=" + frozen + ", lockedUntil=" + lockedUntil + "]";
    }
}
