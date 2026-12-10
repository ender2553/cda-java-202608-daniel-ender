package com.peerpay.dto;

/** What the client gets back after registering: id and handle only. No password data (FR-06). */
public record RegisterResponse(long id, String handle) {
}
