package com.peerpay.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Password hashing: BCrypt, work factor 10 (FR-06). Only the crypto library, no filter chain yet. */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    /**
     * A real BCrypt hash of a throwaway value. From Day 2 login checks it when the handle is
     * unknown, so "no such user" takes as long as "wrong password" (no timing leak; used by Day 2 login, T20).
     */
    @Bean
    public DummyPasswordHash dummyPasswordHash(PasswordEncoder passwordEncoder) {
        return new DummyPasswordHash(passwordEncoder.encode("not-a-real-password"));
    }
}
