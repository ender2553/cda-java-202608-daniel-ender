package com.peerpay.security;

import com.peerpay.config.AppProperties;
import com.peerpay.domain.UserCredentials;
import com.peerpay.dto.TokenResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues tokens (and nothing else: verifying is the decoder's job, in JwtConfig). Architecture 1.2. */
@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final AppProperties properties;

    public JwtService(JwtEncoder encoder, AppProperties properties) {
        this.encoder = encoder;
        this.properties = properties;
    }

    /** Signs a 15-minute token for a user who has just proved their password. */
    public TokenResponse issue(UserCredentials user) {
        Instant now = Instant.now();
        Duration lifetime = Duration.ofMinutes(properties.jwt().ttlMinutes());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.jwt().issuer())
                .subject(String.valueOf(user.id()))          // who: the id, never the password or email
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))               // tokens cannot be revoked, so they expire (T18)
                .claim("roles", List.of(user.role().name()))
                .claim("handle", user.handle())              // for display only; the server never trusts it
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build(); // the header names the one algorithm we use (T17)
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", lifetime.toSeconds());
    }
}
