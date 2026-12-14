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
        // A "handle" that cannot be a handle (a pasted password, a NUL character) is treated as unknown without
        // touching the database.
        boolean wellFormed = handle != null && HANDLE_SHAPE.matcher(handle).matches();
        Optional<UserCredentials> found = wellFormed ? userRepository.findCredentials(handle) : Optional.empty();

        if (found.isEmpty()) {
            // Run BCrypt anyway: if "no such user" skipped it, the response time would tell attackers which handles exist (T20).
            matches(password, dummyPasswordHash.value());
            // The typed text is NEVER stored for a failure we cannot tie to a real user: people paste passwords into
            // the handle box, and a well-formed unknown handle could be a password too (T41). Only a row that
            // matched an existing user gets a handle in the audit log, and that is the stored one (user.handle() below).
            auditService.failure(AuditAction.LOGIN_FAILURE, null, wellFormed ? "UNKNOWN_HANDLE" : "BAD_HANDLE_FORMAT");
            throw invalidCredentials();
        }

        UserCredentials user = found.get();
        boolean passwordOk = matches(password, user.passwordHash());

        if (user.isLockedAt(Instant.now())) {
            // Locked: BCrypt still ran (same timing) but the answer is ignored, even when the password is right.
            // The counter does not move while locked.
            auditService.failure(AuditAction.LOGIN_FAILURE, user.id(), user.handle(), "LOCKED");
            throw invalidCredentials();
        }

        if (!passwordOk) {
            boolean lockedNow = userRepository.recordFailure(user.id()); // one atomic UPDATE: count, maybe lock (T21)
            auditService.failure(AuditAction.LOGIN_FAILURE, user.id(), user.handle(), "BAD_PASSWORD");
            if (lockedNow) {
                auditService.failure(AuditAction.LOCKOUT, user.id(), user.handle(), "TOO_MANY_FAILURES");
            }
            throw invalidCredentials();
        }

        userRepository.resetFailures(user.id()); // success clears the counter and any expired lock
        TokenResponse token = jwtService.issue(user);
        auditService.success(AuditAction.LOGIN_SUCCESS, user.id(), user.handle(), "USER", user.id());
        return token; // a lock set later does not revoke this token; see Architecture 1.2 (known limit)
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
