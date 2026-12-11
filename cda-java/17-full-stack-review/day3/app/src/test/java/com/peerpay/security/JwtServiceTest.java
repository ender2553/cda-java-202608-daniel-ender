package com.peerpay.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.peerpay.config.AppProperties;
import com.peerpay.domain.Role;
import com.peerpay.domain.UserCredentials;
import com.peerpay.dto.TokenResponse;
import com.peerpay.testsupport.TestKeys;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Issue with the real encoder, read back with the real decoder: what we sign is exactly what we accept (FR-11). */
class JwtServiceTest {

    private static final AppProperties PROPERTIES =
            new AppProperties("unused", new AppProperties.Jwt(TestKeys.secretBase64(), "peerpay", 15));

    private final JwtConfig config = new JwtConfig();
    private final SecretKey key = config.jwtSecretKey(PROPERTIES);
    private final JwtService service = new JwtService(config.jwtEncoder(key), PROPERTIES);
    private final JwtDecoder decoder = config.jwtDecoder(key, PROPERTIES);

    private static UserCredentials user(Role role) {
        return new UserCredentials(42, "alice_01", "$2a$10$" + "a".repeat(53), role, false, null);
    }

    @Test
    void theTokenHasTheExpectedClaimsAndAFifteenMinuteLifetime() {
        Instant before = Instant.now().minusSeconds(1);

        TokenResponse response = service.issue(user(Role.USER));

        Jwt jwt = decoder.decode(response.accessToken());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("peerpay");
        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("USER");
        assertThat(jwt.getClaimAsString("handle")).isEqualTo("alice_01");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwt.getIssuedAt()).isAfter(before);
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(900);
    }

    @Test
    void theHeaderNamesHs256() {
        Jwt jwt = decoder.decode(service.issue(user(Role.ADMIN)).accessToken());

        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ADMIN");
    }

    @Test
    void theTokenCarriesNoPasswordDataOrEmail() {
        String token = service.issue(user(Role.USER)).accessToken();
        String payload = new String(java.util.Base64.getUrlDecoder().decode(token.split("[.]")[1]));

        assertThat(payload).doesNotContain("$2a$").doesNotContain("password").doesNotContain("email").doesNotContain("frozen");
    }

    @Test
    void theResponseNeverPrintsTheToken() {
        TokenResponse response = service.issue(user(Role.USER));

        assertThat(response.toString()).doesNotContain(response.accessToken());
    }
}
