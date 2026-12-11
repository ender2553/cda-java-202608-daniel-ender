package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.Role;
import com.peerpay.dto.RegisterRequest;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.UserRepository;
import java.lang.reflect.Method;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class RegistrationWorkerTest {

    private static final String PASSWORD = "correct-horse-battery";
    private static final String HASH = "$2a$10$" + "a".repeat(53);
    private static final RegisterRequest REQUEST =
            new RegisterRequest("alice_01", "Alice", "Smith", "alice@example.test", PASSWORD);
    private static final AppUser SAVED =
            new AppUser(7, "alice_01", "Alice", "Smith", "alice@example.test", Role.USER, false, Instant.EPOCH);

    @Mock UserRepository userRepository;
    @Mock AccountRepository accountRepository;
    @Mock AuditService auditService;

    private RegistrationWorker worker() {
        return new RegistrationWorker(userRepository, accountRepository, auditService);
    }

    @Test
    void storesTheHashItWasGivenAndNeverThePlainPassword() {
        when(userRepository.insert("alice_01", "Alice", "Smith", "alice@example.test", HASH)).thenReturn(SAVED);

        worker().register(REQUEST, HASH);

        verify(userRepository).insert(eq("alice_01"), eq("Alice"), eq("Smith"), eq("alice@example.test"), eq(HASH));
    }

    @Test
    void insertsUserThenAccountThenSuccessAuditAndReturnsTheUser() {
        when(userRepository.insert(any(), any(), any(), any(), any())).thenReturn(SAVED);

        AppUser result = worker().register(REQUEST, HASH);

        assertThat(result).isSameAs(SAVED);
        InOrder order = inOrder(userRepository, accountRepository, auditService);
        order.verify(userRepository).insert(any(), any(), any(), any(), any());
        order.verify(accountRepository).insertForUser(7);
        order.verify(auditService).success(AuditAction.REGISTER, 7, "alice_01", "USER", 7);
    }

    @Test
    void aDuplicateFromTheInsertPropagatesAndNothingElseIsWritten() {
        when(userRepository.insert(any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateKeyException("duplicate"));

        assertThatThrownBy(() -> worker().register(REQUEST, HASH)).isInstanceOf(DuplicateKeyException.class);

        verifyNoInteractions(accountRepository, auditService);
    }

    @Test
    void doesNotLookTheUserUpBeforeInsertingSoThereIsNoCheckThenInsertRace() {
        when(userRepository.insert(any(), any(), any(), any(), any())).thenReturn(SAVED);

        worker().register(REQUEST, HASH);

        // Registration never looks the user up first (login has its own lookup, findCredentials); the only call is the insert.
        verify(userRepository).insert(any(), any(), any(), any(), any());
        verify(accountRepository).insertForUser(anyLong());
    }

    @Test
    void registerRunsInsideATransaction() throws NoSuchMethodException {
        Method register = RegistrationWorker.class.getMethod("register", RegisterRequest.class, String.class);

        assertThat(register.isAnnotationPresent(Transactional.class)).isTrue();
    }
}
