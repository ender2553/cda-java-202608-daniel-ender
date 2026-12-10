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
        // Mirrors ck_user_handle_format.
        @NotNull(message = "This field is required.")
        @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$", message = "Use 3 to 20 letters, numbers, or underscores.")
        String handle,

        // Letters first, so "<img onerror=...>" and the NUL character fail here (XSS, NUL -> 500).
        // Mirrors ck_user_first_name_nonempty and the column length.
        @NotNull(message = "This field is required.")
        @Size(min = 1, max = 50, message = "Use 1 to 50 characters.")
        @Pattern(regexp = "^\\p{L}[\\p{L} '’-]*$", message = "Use letters, spaces, hyphens, and apostrophes.")
        String firstName,

        // Mirrors ck_user_last_name_nonempty and the column length.
        @NotNull(message = "This field is required.")
        @Size(min = 1, max = 50, message = "Use 1 to 50 characters.")
        @Pattern(regexp = "^\\p{L}[\\p{L} '’-]*$", message = "Use letters, spaces, hyphens, and apostrophes.")
        String lastName,

        // Mirrors ck_user_email_shape exactly (one @, no spaces), plus the NUL character the database cannot store.
        // (?U) makes \s match every Unicode space, so Java is never more lenient than the database.
        @NotBlank(message = "This field is required.")
        @Size(max = 254, message = "Use at most 254 characters.")
        @Pattern(regexp = "(?U)^[^@\\s\\x00]+@[^@\\s\\x00]+$", message = "Enter a valid email address.")
        String email,

        // @Size counts characters; BCrypt only reads the first 72 BYTES (FR-06), so the maximum is in bytes.
        // No composition rules.
        @NotNull(message = "This field is required.")
        @Size(min = 12, message = "Use at least 12 characters.")
        @MaxUtf8Bytes(value = 72, message = "Use at most 72 bytes. Accented or non-Latin characters take more than one byte.")
        String password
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
