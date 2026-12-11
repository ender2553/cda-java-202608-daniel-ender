package com.peerpay.dto;

/**
 * One handle-search result (FR-17, T24): handle, first name and the first LETTER of the last name.
 * Nothing else exists on this record, so nothing else can leak. No email, no id.
 */
public record UserSummary(String handle, String firstName, String lastInitial) {
}
