package com.peerpay.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The filter chain: who may reach what (Architecture 1.9). Every request passes through it before
 * any controller runs. @EnableMethodSecurity turns on the second lock, @PreAuthorize.
 * There is no CORS configuration on purpose: the pages and the API share one origin (T42).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationConverter jwtAuthenticationConverter,
                                                   RestAuthenticationEntryPoint entryPoint,
                                                   RestAccessDeniedHandler accessDeniedHandler) throws Exception {
        // TODO D2-L03: SecurityConfig filter chain
        return http.sessionManagement(s -> s.sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.STATELESS)).csrf(csrf -> csrf.disable()).authorizeHttpRequests(a -> a.requestMatchers(HttpMethod.GET, "/", "/*.html", "/js/**", "/css/**", "/error").permitAll().requestMatchers(HttpMethod.POST, "/api/auth/**").permitAll().anyRequest().denyAll()).exceptionHandling(e -> e.authenticationEntryPoint(entryPoint)).build(); // stub: stateless (no JSESSIONID), static pages and /api/auth/** open, everything else answers 401 (no JWT checks yet)
    }
}
