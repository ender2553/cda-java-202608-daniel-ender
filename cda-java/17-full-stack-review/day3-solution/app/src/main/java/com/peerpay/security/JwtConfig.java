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
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256) // pinned: alg none, RS256 and HS512 tokens are rejected (T17)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),           // zero clock skew: expired means expired (the default allows 60 s) (T18)
                new JwtIssuerValidator(properties.jwt().issuer()),  // only tokens WE signed for this app (T18)
                // The library does not require these claims, so we do. A token missing one is refused, not guessed at.
                new JwtClaimValidator<Object>("exp", exp -> exp != null),
                new JwtClaimValidator<Object>("sub", sub -> sub instanceof String s && s.matches("[0-9]{1,18}")),
                new JwtClaimValidator<Object>("roles", roles -> roles instanceof Collection<?> c && !c.isEmpty())));
        return decoder;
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
