package com.peerpay.dto;

import com.peerpay.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * What a client may send to register (FR-05, Architecture 7.2).
 * There is no "role" component on purpose: Jackson ignores unknown JSON
 * fields, so a client-sent role never reaches our code (FR-07, mass assignment).
 * Every rule that mirrors a database CHECK says so: the DB is the last line of defence,
 * but a CHECK that fires means a 500, so Java must refuse the same input first.
 */
public record RegisterRequest(
        // TODO D1-L06: registration rules
        String handle, String firstName, String lastName, String email, String password
) {

    /** Keeps the password out of any log line that prints this record, and masks the email. */
    @Override
    public String toString() {
        return "RegisterRequest[handle=" + handle + ", email=" + maskEmail(email) + ", password=****]";
    }

    private static String maskEmail(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        return at < 1 ? "***" : email.charAt(0) + "***" + email.substring(at);
    }
}
