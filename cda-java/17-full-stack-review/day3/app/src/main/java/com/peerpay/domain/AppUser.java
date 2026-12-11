package com.peerpay.domain;

import java.time.Instant;

/** One row of app_user. There is deliberately NO password hash here, so it can never leak from this record. */
public record AppUser(
        long id,
        String handle,
        String firstName,
        String lastName,
        String email,
        Role role,
        boolean frozen,
        Instant createdAt) {
}
