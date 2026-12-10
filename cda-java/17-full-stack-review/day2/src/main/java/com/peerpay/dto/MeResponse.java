package com.peerpay.dto;

import com.peerpay.domain.Role;

/** Who the caller is (FR-19). No email, no last name, no hash. */
public record MeResponse(long id, String handle, String firstName, Role role, boolean frozen) {
}
