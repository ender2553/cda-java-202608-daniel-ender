package com.peerpay.service;

import com.peerpay.config.DummyPasswordHash;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.UserCredentials;
import com.peerpay.dto.TokenResponse;
import com.peerpay.error.ApiException;
import com.peerpay.repository.UserRepository;
import com.peerpay.security.JwtService;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Login and lockout (FR-11, FR-13, Architecture 4.4).
 *
 * This class is deliberately NOT @Transactional. A failed login has no business work to roll back:
 * the failure record (counter, lock, audit row) IS the work. If login were transactional, throwing
 * the 401 would roll back the counter and the audit row, and lockout would never happen (T21).
 * Each repository call and each audit insert below commits on its own.
 */
@Service
public class AuthService {

    private static final Pattern HANDLE_SHAPE = Pattern.compile("^[A-Za-z0-9_]{3,20}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DummyPasswordHash dummyPasswordHash;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       DummyPasswordHash dummyPasswordHash, JwtService jwtService, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyPasswordHash = dummyPasswordHash;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    /** Checks the password and returns a token. Every failure throws the SAME 401 (see invalidCredentials). */
    public TokenResponse login(String handle, String password) {
        // TODO D2-L05: AuthService.login (generic error, dummy hash, lockout, audit)
        throw new UnsupportedOperationException("TODO D2-L05");
    }

    /** The one error for every login failure: unknown handle, wrong password, locked. Same status, code and text (T20). */
    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials.");
    }

    /** BCrypt compare that never throws: a password the encoder cannot process (too long in bytes) is simply wrong. */
    private boolean matches(String rawPassword, String hash) {
        try {
            return passwordEncoder.matches(rawPassword, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
