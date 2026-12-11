package com.peerpay.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * The filter chain: who may reach what (Architecture 1.9). Every request passes through it before
 * any controller runs. @EnableMethodSecurity turns on the second lock, @PreAuthorize.
 * There is no CORS configuration on purpose: the pages and the API share one origin (T42).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** The whole policy (Architecture 1.8). frame-ancestors 'none' stops clickjacking; object-src and base-uri close two old holes. */
    static final String CONTENT_SECURITY_POLICY = "default-src 'self'; script-src 'self'; style-src 'self'; "
            + "img-src 'self' data:; object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationConverter jwtAuthenticationConverter,
                                                   RestAuthenticationEntryPoint entryPoint,
                                                   RestAccessDeniedHandler accessDeniedHandler) throws Exception {
        // Day 3 (FR-31): response headers on every response, see securityHeaders below. Kept outside the D2-L03 block.
        http.headers(SecurityConfig::securityHeaders);
        http
                // No server session: nothing to steal, nothing to fix. Every request must carry its own token.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // CSRF protection is OFF, and here is why (T19). CSRF works because browsers attach cookies by
                // themselves to cross-site requests. This app sets no auth or session cookie. The Authorization
                // header is added only by our own JavaScript, and another site cannot make the browser add it,
                // so a forged cross-site request arrives with no credential and gets 401.
                // This holds ONLY while the token stays out of cookies. If it ever moves to a cookie, turn CSRF back on.
                .csrf(csrf -> csrf.disable())
                // We use one mechanism only: the bearer token. No login form, no basic auth, no /logout endpoint.
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(auth -> auth
                        // Pages and scripts hold no secrets: the data they show comes from the protected API.
                        .requestMatchers(HttpMethod.GET, "/", "/*.html", "/js/**", "/css/**", "/favicon.ico", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        // Any signed-in user, either role.
                        .requestMatchers(HttpMethod.GET, "/api/me").authenticated()
                        // Money and account routes are for USERs only: an ADMIN has no account (FR-27).
                        .requestMatchers("/api/me/**", "/api/users/search", "/api/transfers", "/api/topups",
                                "/api/requests/**").hasRole("USER")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Deny by default: a route nobody listed (or added later and forgotten) is closed (T22).
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().denyAll())
                // Verify the Authorization: Bearer token on every request (the decoder bean, JwtConfig).
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    /**
     * Security headers on EVERY response, pages and API alike (FR-31, T38, T39). Spring Security already sends
     * X-Content-Type-Options: nosniff, X-Frame-Options: DENY and Cache-Control: no-cache, no-store. We add the
     * Content-Security-Policy and Referrer-Policy. No HSTS: the app serves plain HTTP on 127.0.0.1.
     */
    static void securityHeaders(HeadersConfigurer<HttpSecurity> headers) {
        // Only our own files may run or load: no inline script, no inline style, no other origin (so an injected
        // <script> or onerror= handler is blocked by the browser even if it got into the page).
        headers.contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY));
        headers.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER));
    }
}
