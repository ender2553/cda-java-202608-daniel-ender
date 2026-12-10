package com.peerpay.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordConfigTest {

    private final PasswordConfig config = new PasswordConfig();
    private final PasswordEncoder encoder = config.passwordEncoder();

    @Test
    void hashesWithBcryptWorkFactor10() {
        String hash = encoder.encode("a-long-enough-password");

        assertThat(hash).startsWith("$2a$10$").isNotEqualTo("a-long-enough-password");
        assertThat(encoder.matches("a-long-enough-password", hash)).isTrue();
        assertThat(encoder.matches("another-password-here", hash)).isFalse();
    }

    @Test
    void sameInputGivesDifferentHashesBecauseOfTheSalt() {
        assertThat(encoder.encode("a-long-enough-password")).isNotEqualTo(encoder.encode("a-long-enough-password"));
    }

    @Test
    void dummyHashIsARealBcryptHashInANamedType() {
        DummyPasswordHash dummy = config.dummyPasswordHash(encoder);

        assertThat(dummy.value()).matches("^\\$2a\\$10\\$[./A-Za-z0-9]{53}$");
        assertThat(encoder.matches("not-a-real-password", dummy.value())).isTrue();
    }
}
