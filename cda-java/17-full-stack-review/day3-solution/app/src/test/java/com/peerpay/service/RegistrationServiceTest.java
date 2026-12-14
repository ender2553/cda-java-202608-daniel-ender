package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.Role;
import com.peerpay.dto.RegisterRequest;
import com.peerpay.error.ApiException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    private static final String PASSWORD = "correct-horse-battery";
    private static final String HASH = "$2a$10$" + "a".repeat(53);
    private static final RegisterRequest REQUEST =
            new RegisterRequest("alice_01", "Alice", "Smith", "alice@example.test", PASSWORD);
    private static final AppUser SAVED =
            new AppUser(7, "alice_01", "Alice", "Smith", "alice@example.test", Role.USER, false, Instant.EPOCH);

    @Mock RegistrationWorker worker;
    @Mock AuditService auditService;
    @Mock PasswordEncoder passwordEncoder;

    private RegistrationService service() {
        return new RegistrationService(worker, auditService, passwordEncoder);
    }

    @Test
    void successReturnsTheWorkersUserAndWritesNoFailureAudit() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
        when(worker.register(REQUEST, HASH)).thenReturn(SAVED);

        assertThat(service().register(REQUEST)).isSameAs(SAVED);

        verifyNoInteractions(auditService);
    }

    @Test
    void thePasswordIsHashedBeforeTheTransactionalWorkerIsCalled() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
        when(worker.register(REQUEST, HASH)).thenReturn(SAVED);

        service().register(REQUEST);

        InOrder order = inOrder(passwordEncoder, worker);
        order.verify(passwordEncoder).encode(PASSWORD);
        order.verify(worker).register(REQUEST, HASH);
    }

    @Test
    void aDuplicateBecomesAGeneric409AndTheFailureIsAuditedAfterTheWorkerReturns() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
        when(worker.register(REQUEST, HASH)).thenThrow(new DuplicateKeyException("ux_user_email_lower"));

        assertThatThrownBy(() -> service().register(REQUEST))
                .isInstanceOfSatisfying(ApiException.class, ex -> {
                    assertThat(ex.status()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.code()).isEqualTo("CONFLICT");
                    assertThat(ex.getMessage()).isEqualTo("That handle or email is already registered.");
                    assertThat(ex.getMessage()).doesNotContain("ux_user");
                });

        InOrder order = inOrder(worker, auditService);
        order.verify(worker).register(REQUEST, HASH);
        order.verify(auditService).failure(AuditAction.REGISTER, "alice_01", "DUPLICATE");
    }

    @Test
    void otherFailuresAreNotSwallowedOrAuditedAsDuplicates() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
        when(worker.register(REQUEST, HASH)).thenThrow(new IllegalStateException("boom"));

        assertThatThrownBy(() -> service().register(REQUEST)).isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(auditService);
    }
}
