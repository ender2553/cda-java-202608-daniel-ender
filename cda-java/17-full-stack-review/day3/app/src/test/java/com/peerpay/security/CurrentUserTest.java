package com.peerpay.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.peerpay.error.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CurrentUserTest {

    private final CurrentUser currentUser = new CurrentUser();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static Jwt jwtWithSubject(String subject) {
        return new Jwt("t", Instant.now(), Instant.now().plusSeconds(60), Map.of("alg", "HS256"),
                Map.of("sub", subject, "roles", List.of("USER")));
    }

    @Test
    void theIdIsTheSubjectOfTheVerifiedToken() {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwtWithSubject("42")));

        assertThat(currentUser.id()).isEqualTo(42L);
    }

    @Test
    void noAuthenticationIs401() {
        assertThatThrownBy(currentUser::id).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.status().value()).isEqualTo(401));
    }

    @Test
    void anAuthenticationThatIsNotAJwtIsNeverTrusted() {
        // For example a username/password style principal: only a verified token may identify the caller.
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("42", "pw", "ROLE_USER"));

        assertThatThrownBy(currentUser::id).isInstanceOf(ApiException.class);
    }
}
