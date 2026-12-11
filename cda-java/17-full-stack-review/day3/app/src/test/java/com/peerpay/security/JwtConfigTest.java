package com.peerpay.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.peerpay.config.AppProperties;
import com.peerpay.testsupport.TestJwt;
import com.peerpay.testsupport.TestKeys;
import java.util.stream.Stream;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The decoder in isolation: what it accepts, and every way a token can be refused (T16, T17, T18). */
class JwtConfigTest {

    private static final AppProperties PROPERTIES =
            new AppProperties("unused", new AppProperties.Jwt(TestKeys.secretBase64(), "peerpay", 15));

    private final JwtConfig config = new JwtConfig();
    private final SecretKey key = config.jwtSecretKey(PROPERTIES);
    private final JwtDecoder decoder = config.jwtDecoder(key, PROPERTIES);

    @Test
    void aGoodTokenIsAcceptedAndItsClaimsAreRead() {
        Jwt jwt = decoder.decode(TestJwt.valid(42, "USER"));

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("peerpay");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("USER");
    }

    static Stream<Arguments> badTokens() {
        return Stream.of(
                Arguments.of("signed with another key", TestJwt.signedByAnotherKey(42, "USER")),
                Arguments.of("alg none", TestJwt.algNone(42, "ADMIN")),
                Arguments.of("HS512 with the right key", TestJwt.hs512(42, "USER")),
                Arguments.of("RS256 header, random signature", TestJwt.rs256HeaderRandomSignature(42, "ADMIN")),
                Arguments.of("payload swapped to ADMIN, old signature", TestJwt.payloadSwappedToAdmin(42)),
                Arguments.of("wrong issuer", TestJwt.wrongIssuer(42, "USER")),
                Arguments.of("no issuer", TestJwt.noIssuer(42, "USER")),
                Arguments.of("expired an hour ago", TestJwt.expiredSecondsAgo(42, "USER", 3600)),
                Arguments.of("expired 5 seconds ago (zero skew)", TestJwt.expiredSecondsAgo(42, "USER", 5)),
                Arguments.of("no exp", TestJwt.withoutExpiry(42, "USER")),
                Arguments.of("no sub", TestJwt.withoutSubject("USER")),
                Arguments.of("sub is not a number", TestJwt.withNonNumericSubject("USER")),
                Arguments.of("no roles", TestJwt.withoutRoles(42)),
                Arguments.of("empty roles", TestJwt.withEmptyRoles(42)),
                Arguments.of("garbage", "not.a.token"),
                Arguments.of("empty-ish", "x"));
    }

    @ParameterizedTest(name = "{0} is refused")
    @MethodSource("badTokens")
    void everyBadTokenIsRefused(String label, String token) {
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void theRefusalMessageNeverContainsTheToken() {
        String token = TestJwt.signedByAnotherKey(42, "USER");

        assertThatThrownBy(() -> decoder.decode(token)).hasMessageNotContaining(token);
    }

    @Test
    void theRolesClaimBecomesRoleAuthorities() {
        Jwt jwt = decoder.decode(TestJwt.valid(1, "ADMIN"));

        JwtAuthenticationToken authentication = (JwtAuthenticationToken) config.jwtAuthenticationConverter().convert(jwt);

        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN"); // not SCOPE_...
    }

    @Test
    void theKeyIsTheDecodedSecretAndHmac() {
        assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
        assertThat(key.getEncoded()).isEqualTo(TestKeys.APP_KEY);
    }
}
