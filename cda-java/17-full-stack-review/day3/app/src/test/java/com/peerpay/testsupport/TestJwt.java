package com.peerpay.testsupport;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Forges tokens for tests (Architecture 7.5). Every method makes ONE kind of token, so each security
 * test says exactly which attack it plays. Nothing here is used by the application.
 */
public final class TestJwt {

    public static final String ISSUER = "peerpay";

    private TestJwt() {
    }

    /** The claims of a good token for the given user; individual tests then break one thing. */
    public static JWTClaimsSet.Builder goodClaims(long userId, String role) {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(String.valueOf(userId))
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(900)))
                .claim("roles", List.of(role))
                .claim("handle", "test_user");
    }

    /** A token the application must accept: right key, HS256, right issuer, not expired. */
    public static String valid(long userId, String role) {
        return sign(goodClaims(userId, role).build(), JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    public static String sign(JWTClaimsSet claims, JWSAlgorithm algorithm, byte[] key) {
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(algorithm), claims);
            jwt.sign(new MACSigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Signed with a key the application does not know. */
    public static String signedByAnotherKey(long userId, String role) {
        return sign(goodClaims(userId, role).build(), JWSAlgorithm.HS256, TestKeys.OTHER_KEY);
    }

    /**
     * Right key, but HS512: built by hand with a raw HMAC, because the signing library refuses HS512 with a
     * 32-byte key. The signature is genuine; the decoder is pinned to HS256, so the ALGORITHM itself is refused.
     */
    public static String hs512(long userId, String role) {
        Base64.Encoder url = Base64.getUrlEncoder().withoutPadding();
        String header = url.encodeToString("{\"alg\":\"HS512\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = url.encodeToString(goodClaims(userId, role).build().toString().getBytes(StandardCharsets.UTF_8));
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(TestKeys.APP_KEY, "HmacSHA512"));
            byte[] signature = mac.doFinal((header + "." + payload).getBytes(StandardCharsets.US_ASCII));
            return header + "." + payload + "." + url.encodeToString(signature);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * An RS256 header (the classic algorithm-confusion attempt) over a good payload, with a random signature.
     * The decoder is pinned to HS256, so it must refuse on the ALGORITHM before it looks at the signature.
     */
    public static String rs256HeaderRandomSignature(long userId, String role) {
        Base64.Encoder url = Base64.getUrlEncoder().withoutPadding();
        String header = url.encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = url.encodeToString(goodClaims(userId, role).build().toString().getBytes(StandardCharsets.UTF_8));
        byte[] signature = new byte[256];
        new java.security.SecureRandom().nextBytes(signature);
        return header + "." + payload + "." + url.encodeToString(signature);
    }

    public static String wrongIssuer(long userId, String role) {
        return sign(goodClaims(userId, role).issuer("someone-else").build(), JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    public static String noIssuer(long userId, String role) {
        return sign(goodClaims(userId, role).issuer(null).build(), JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    /** Expired by the given number of seconds. A few seconds is enough: the default 60 s of clock skew is NOT allowed. */
    public static String expiredSecondsAgo(long userId, String role, long seconds) {
        Instant now = Instant.now();
        JWTClaimsSet claims = goodClaims(userId, role)
                .issueTime(Date.from(now.minusSeconds(seconds + 900)))
                .expirationTime(Date.from(now.minusSeconds(seconds)))
                .build();
        return sign(claims, JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    public static String withoutSubject(String role) {
        return sign(goodClaims(1, role).subject(null).build(), JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    public static String withoutRoles(long userId) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER).subject(String.valueOf(userId))
                .issueTime(new Date()).expirationTime(Date.from(Instant.now().plusSeconds(900))).build();
        return sign(claims, JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    public static String withEmptyRoles(long userId) {
        return sign(goodClaims(userId, "USER").claim("roles", List.of()).build(), JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    /** No `exp` at all: the library would accept it forever, so our validator must not. */
    public static String withoutExpiry(long userId, String role) {
        return sign(goodClaims(userId, role).expirationTime(null).build(), JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    public static String withNonNumericSubject(String role) {
        return sign(goodClaims(1, role).subject("not-a-number").build(), JWSAlgorithm.HS256, TestKeys.APP_KEY);
    }

    /** Built by hand: header {"alg":"none"}, a payload, and an empty signature. */
    public static String algNone(long userId, String role) {
        Base64.Encoder url = Base64.getUrlEncoder().withoutPadding();
        String header = url.encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = url.encodeToString(goodClaims(userId, role).build().toString().getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".";
    }

    /** A valid USER token whose payload was edited to ADMIN afterwards, with the ORIGINAL signature kept. */
    public static String payloadSwappedToAdmin(long userId) {
        String[] parts = valid(userId, "USER").split("\\.");
        Base64.Encoder url = Base64.getUrlEncoder().withoutPadding();
        String forged = url.encodeToString(goodClaims(userId, "ADMIN").build().toString().getBytes(StandardCharsets.UTF_8));
        return parts[0] + "." + forged + "." + parts[2];
    }
}
