package com.peerpay.config;

/** A real BCrypt hash of a throwaway value. A named type, so it is injected by type and cannot be confused with any other String bean. */
public record DummyPasswordHash(String value) {
}
