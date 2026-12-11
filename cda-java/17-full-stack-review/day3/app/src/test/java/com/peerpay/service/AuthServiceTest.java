package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.config.DummyPasswordHash;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.Role;
import com.peerpay.domain.UserCredentials;
import com.peerpay.dto.TokenResponse;
import com.peerpay.error.ApiException;
import com.peerpay.repository.UserRepository;
import com.peerpay.security.JwtService;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/** The login algorithm of Architecture 4.4, branch by branch. Real BCrypt, mocked database and audit. */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String PASSWORD = "correct-horse-battery";
    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4); // cheap cost: speed only
    private static final String HASH = ENCODER.encode(PASSWORD);
    private static final DummyPasswordHash DUMMY = new DummyPasswordHash(ENCODER.encode("not-a-real-password"));
    private static final TokenResponse TOKEN = new TokenResponse("tok", "Bearer", 900);

    @Mock UserRepository userRepository;
    @Mock JwtService jwtService;
    @Mock AuditService auditService;
    PasswordEncoder spyEncoder;
    AuthService service;

    @BeforeEach
    void setUp() {
        spyEncoder = org.mockito.Mockito.spy(ENCODER);
        service = new AuthService(userRepository, spyEncoder, DUMMY, jwtService, auditService);
    }

    private static UserCredentials user(Instant lockedUntil) {
        return new UserCredentials(7, "alice_01", HASH, Role.USER, false, lockedUntil);
    }

    private ApiException failureOf(String handle, String password) {
        Throwable thrown = org.assertj.core.api.Assertions.catchThrowable(() -> service.login(handle, password));
        assertThat(thrown).isInstanceOf(ApiException.class);
        return (ApiException) thrown;
    }

    // ---- success ----

    @Test
    void theRightPasswordResetsTheCounterIssuesATokenAndAuditsSuccess() {
        UserCredentials alice = user(null);
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(alice));
        when(jwtService.issue(alice)).thenReturn(TOKEN);

        TokenResponse result = service.login("alice_01", PASSWORD);

        assertThat(result).isSameAs(TOKEN);
        InOrder order = inOrder(userRepository, jwtService, auditService);
        order.verify(userRepository).resetFailures(7);
        order.verify(jwtService).issue(alice);
        order.verify(auditService).success(AuditAction.LOGIN_SUCCESS, 7, "alice_01", "USER", 7);
        verify(userRepository, never()).recordFailure(anyLong());
    }

    @Test
    void aLoginAfterAnExpiredLockWorksAndClearsTheLock() {
        UserCredentials alice = user(Instant.now().minusSeconds(1));
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(alice));
        when(jwtService.issue(alice)).thenReturn(TOKEN);

        assertThat(service.login("alice_01", PASSWORD)).isSameAs(TOKEN);

        verify(userRepository).resetFailures(7);
    }

    @Test
    void aFrozenUserMayStillLogIn() {
        UserCredentials frozen = new UserCredentials(7, "alice_01", HASH, Role.USER, true, null);
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(frozen));
        when(jwtService.issue(frozen)).thenReturn(TOKEN);

        assertThat(service.login("alice_01", PASSWORD)).isSameAs(TOKEN);
    }

    // ---- unknown handle: generic error, dummy BCrypt, no handle shape leaks (T20, T41) ----

    @Test
    void anUnknownHandleRunsBCryptAgainstTheDummyHashAndAuditsIt() {
        when(userRepository.findCredentials("nobody_1")).thenReturn(Optional.empty());

        ApiException error = failureOf("nobody_1", PASSWORD);

        verify(spyEncoder).matches(PASSWORD, DUMMY.value()); // same work as a real check: no timing leak
        verify(auditService).failure(AuditAction.LOGIN_FAILURE, null, "UNKNOWN_HANDLE"); // the typed text is never stored
        verifyNoInteractions(jwtService);
        verify(userRepository, never()).recordFailure(anyLong());
        assertThat(error.status()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void aWellFormedUnknownHandleThatIsReallyAPastedPasswordIsNeverStored() {
        when(userRepository.findCredentials("Tiger_2024")).thenReturn(Optional.empty());

        failureOf("Tiger_2024", PASSWORD);

        // Shaped like a handle, but it could be somebody's password: no row matched, so nothing typed is stored.
        verify(auditService).failure(AuditAction.LOGIN_FAILURE, null, "UNKNOWN_HANDLE");
        verify(auditService, never()).failure(any(), eq("Tiger_2024"), any());
    }

    @Test
    void aKnownUserIsAuditedWithTheStoredHandleNotTheTypedOne() {
        when(userRepository.findCredentials("ALICE_01")).thenReturn(Optional.of(user(null))); // stored as alice_01
        when(userRepository.recordFailure(7)).thenReturn(false);

        failureOf("ALICE_01", "wrong-password-123");

        verify(auditService).failure(AuditAction.LOGIN_FAILURE, 7, "alice_01", "BAD_PASSWORD");
    }

    @ParameterizedTest(name = "[{0}] is not a handle: no lookup, no handle in the audit row")
    @ValueSource(strings = {"correct horse battery staple", "p@ss", "ab", "aaaaaaaaaaaaaaaaaaaaa", "robert'; DROP TABLE x;--", "nul\u0000char", "é_é_é"})
    void aStringThatCannotBeAHandleIsNeverLookedUpOrStored(String notAHandle) {
        ApiException error = failureOf(notAHandle, PASSWORD);

        verify(spyEncoder).matches(PASSWORD, DUMMY.value());
        verify(auditService).failure(AuditAction.LOGIN_FAILURE, null, "BAD_HANDLE_FORMAT");
        verifyNoInteractions(userRepository, jwtService);
        assertThat(error.code()).isEqualTo("INVALID_CREDENTIALS");
    }

    // ---- wrong password and lockout (T21) ----

    @Test
    void aWrongPasswordCountsOneFailureAndAuditsIt() {
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(user(null)));
        when(userRepository.recordFailure(7)).thenReturn(false);

        failureOf("alice_01", "wrong-password-123");

        verify(userRepository).recordFailure(7);
        verify(auditService).failure(AuditAction.LOGIN_FAILURE, 7, "alice_01", "BAD_PASSWORD");
        verify(auditService, never()).failure(eq(AuditAction.LOCKOUT), anyLong(), any(), any());
        verifyNoInteractions(jwtService);
    }

    @Test
    void theFailureThatSetsTheLockAlsoAuditsLockout() {
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(user(null)));
        when(userRepository.recordFailure(7)).thenReturn(true); // the 5th failure: the UPDATE set the lock

        failureOf("alice_01", "wrong-password-123");

        InOrder order = inOrder(auditService);
        order.verify(auditService).failure(AuditAction.LOGIN_FAILURE, 7, "alice_01", "BAD_PASSWORD");
        order.verify(auditService).failure(AuditAction.LOCKOUT, 7, "alice_01", "TOO_MANY_FAILURES");
    }

    @Test
    void whileLockedEvenTheRightPasswordFailsAndTheCounterDoesNotMove() {
        UserCredentials locked = user(Instant.now().plusSeconds(240));
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(locked));

        ApiException error = failureOf("alice_01", PASSWORD); // the CORRECT password

        verify(spyEncoder).matches(PASSWORD, HASH); // BCrypt still ran: same timing as any other failure
        verify(userRepository, never()).recordFailure(anyLong());
        verify(userRepository, never()).resetFailures(anyLong());
        verify(auditService).failure(AuditAction.LOGIN_FAILURE, 7, "alice_01", "LOCKED");
        verifyNoInteractions(jwtService);
        assertThat(error.code()).isEqualTo("INVALID_CREDENTIALS");
    }

    @Test
    void aLockedAccountWithAWrongPasswordIsAlsoJustLocked() {
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(user(Instant.now().plusSeconds(240))));

        failureOf("alice_01", "wrong-password-123");

        verify(userRepository, never()).recordFailure(anyLong());
        verify(auditService).failure(AuditAction.LOGIN_FAILURE, 7, "alice_01", "LOCKED");
        verifyNoMoreInteractions(auditService);
    }

    // ---- T20: the client cannot tell the failures apart ----

    @Test
    void unknownHandleWrongPasswordAndLockedAreIndistinguishable() {
        when(userRepository.findCredentials("nobody_1")).thenReturn(Optional.empty());
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(user(null)));
        when(userRepository.findCredentials("locked_01")).thenReturn(Optional.of(
                new UserCredentials(8, "locked_01", HASH, Role.USER, false, Instant.now().plusSeconds(100))));

        ApiException unknown = failureOf("nobody_1", PASSWORD);
        ApiException wrong = failureOf("alice_01", "wrong-password-123");
        ApiException locked = failureOf("locked_01", PASSWORD);
        ApiException shapeless = failureOf("not a handle", PASSWORD);

        for (ApiException other : new ApiException[] {wrong, locked, shapeless}) {
            assertThat(other.status()).isEqualTo(unknown.status()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(other.code()).isEqualTo(unknown.code()).isEqualTo("INVALID_CREDENTIALS");
            assertThat(other.getMessage()).isEqualTo(unknown.getMessage()).isEqualTo("Invalid credentials.");
        }
    }

    @Test
    void thePasswordNeverReachesTheAuditService() {
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(user(null)));

        failureOf("alice_01", "wrong-password-123");
        failureOf("a handle with the password pasted in correct-horse-battery", "x");

        org.mockito.Mockito.mockingDetails(auditService).getInvocations().forEach(invocation ->
                assertThat(java.util.Arrays.toString(invocation.getArguments()))
                        .doesNotContain("wrong-password-123").doesNotContain("correct-horse").doesNotContain(HASH));
    }

    @Test
    void aPasswordTheEncoderCannotProcessIsJustWrongNotA500() {
        PasswordEncoder broken = mock(PasswordEncoder.class);
        when(broken.matches(any(), any())).thenThrow(new IllegalArgumentException("password cannot be more than 72 bytes"));
        AuthService strict = new AuthService(userRepository, broken, DUMMY, jwtService, auditService);
        when(userRepository.findCredentials("alice_01")).thenReturn(Optional.of(user(null)));

        assertThatThrownBy(() -> strict.login("alice_01", "x".repeat(70)))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("INVALID_CREDENTIALS"));
        verify(userRepository).recordFailure(7);
    }

    // ---- why login is not transactional (Architecture 4.4) ----

    @Test
    void loginIsNotTransactionalOrTheFailureRecordWouldRollBackWithTheError() {
        assertThat(AuthService.class.isAnnotationPresent(Transactional.class)).isFalse();
        for (Method method : AuthService.class.getDeclaredMethods()) {
            assertThat(method.isAnnotationPresent(Transactional.class)).as(method.getName()).isFalse();
        }
    }
}
