package com.peerpay.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.peerpay.config.AppProperties;
import java.time.Duration;
import java.util.Base64;
import java.util.Collection;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

/**
 * Token plumbing (Architecture 1.2). Signing key and encoder are plumbing; how a token is VERIFIED
 * is the security-critical part, so the decoder is written live; the role mapping is walked through.
 */
@Configuration
public class JwtConfig {

    /** The HMAC key, decoded from the Base64 secret that AppProperties already checked (at least 32 bytes). */
    @Bean
    public SecretKey jwtSecretKey(AppProperties properties) {
        byte[] bytes = Base64.getDecoder().decode(properties.jwt().secret());
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    /** Verifies every incoming bearer token. Anything wrong with it is a BadJwtException, which the chain turns into 401. */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, AppProperties properties) {
        // TODO D2-L02: JwtDecoder (pinned HS256, validators, zero skew)
        return token -> { throw new org.springframework.security.oauth2.jwt.BadJwtException("Token verification is not built yet."); }; // stub: rejects EVERY token, so the app boots and protected routes answer 401
    }

    /** Turns the `roles` claim ["USER"] into the authority ROLE_USER that hasRole("USER") checks. */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles"); // the default claim is "scope", which we never issue
        authorities.setAuthorityPrefix("ROLE_");      // hasRole("USER") looks for ROLE_USER
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
