package com.peerpay.testsupport;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * A permit-all filter chain for controller tests that are about something other than security
 * (validation, error shapes). It lets those tests run without the real SecurityConfig.
 */
@TestConfiguration
public class TestOpenSecurity {

    @Bean
    public SecurityFilterChain openChain(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable()).authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build();
    }
}
