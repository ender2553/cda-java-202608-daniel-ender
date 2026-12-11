package com.peerpay.dto;

import com.peerpay.domain.Role;
import java.time.Instant;

/** One row of the admin user list (FR-18). There is no password or hash component, so one cannot be returned (T37). */
public record AdminUserView(
        long id,
        String handle,
        String firstName,
        String lastName,
        String email,
        Role role,
        boolean frozen,
        Instant createdAt) {
}
