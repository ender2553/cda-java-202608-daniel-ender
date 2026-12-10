package com.peerpay.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What a client sends to sign in (FR-13, Architecture 7.2). The handle gets no pattern rule here, only a
 * length cap: a bad shape and an unknown handle must look the same to the caller. AuthService treats
 * anything that cannot be a handle as unknown. Max 72 only.
 */
public record LoginRequest(
        @NotBlank(message = "This field is required.")
        @Size(max = 72, message = "Use at most 72 characters.")
        String handle,

        @NotBlank(message = "This field is required.")
        @Size(max = 72, message = "Use at most 72 characters.")
        String password) {

    /** Keeps the password out of any log line that prints this record. */
    @Override
    public String toString() {
        return "LoginRequest[handle=" + handle + ", password=****]";
    }
}
