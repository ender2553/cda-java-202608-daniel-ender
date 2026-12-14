package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.AuditEvent;
import com.peerpay.domain.Outcome;
import com.peerpay.domain.Role;
import com.peerpay.dto.AuditView;
import com.peerpay.dto.PageResponse;
import com.peerpay.error.ApiException;
import com.peerpay.repository.AuditRepository;
import com.peerpay.repository.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock UserRepository userRepository;
    @Mock AuditRepository auditRepository;
    @Mock AuditService auditService;
    @InjectMocks AdminService service;

    private static AppUser admin() {
        return new AppUser(99, "demo_admin", "A", "D", "admin@example.test", Role.ADMIN, false, Instant.EPOCH);
    }

    private static ApiException thrown(Runnable call) {
        try {
            call.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("expected an ApiException");
    }

    @Test
    void freezeUpdatesTheUserAndAuditsTheAdminAsActor() {
        when(userRepository.setFrozen(5, true)).thenReturn(true);
        when(userRepository.findById(99L)).thenReturn(Optional.of(admin()));

        service.setFrozen(99, 5, true);

        verify(auditService).success(AuditAction.FREEZE, 99, "demo_admin", "USER", 5);
    }

    @Test
    void unfreezeIsAuditedAsUnfreeze() {
        when(userRepository.setFrozen(5, false)).thenReturn(true);
        when(userRepository.findById(99L)).thenReturn(Optional.of(admin()));

        service.setFrozen(99, 5, false);

        verify(auditService).success(AuditAction.UNFREEZE, 99, "demo_admin", "USER", 5);
    }

    @Test
    void anAdminTargetIs422AndAMissingTargetIs404WithNoAudit() {
        when(userRepository.setFrozen(99, true)).thenReturn(false);
        when(userRepository.findById(99L)).thenReturn(Optional.of(admin()));
        ApiException notFreezable = thrown(() -> service.setFrozen(99, 99, true));
        assertThat(notFreezable.status().value()).isEqualTo(422);
        assertThat(notFreezable.code()).isEqualTo("TARGET_NOT_FREEZABLE");

        when(userRepository.setFrozen(12345, true)).thenReturn(false);
        when(userRepository.findById(12345L)).thenReturn(Optional.empty());
        assertThat(thrown(() -> service.setFrozen(99, 12345, true)).status().value()).isEqualTo(404);

        verifyNoInteractions(auditService);
    }

    @Test
    void theAuditPageMapsRowsWithoutTheCorrelationIdAndReportsHasNext() {
        List<AuditEvent> rows = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            rows.add(new AuditEvent(i, Instant.EPOCH, null, null, AuditAction.LOGIN_FAILURE, null, null,
                    Outcome.FAILURE, "UNKNOWN_HANDLE", java.util.UUID.randomUUID()));
        }
        when(auditRepository.search("LOGIN_FAILURE", "alice", 21, 20)).thenReturn(rows);

        PageResponse<AuditView> page = service.auditPage(" LOGIN_FAILURE ", "alice", 1);

        assertThat(page.items()).hasSize(20);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.items().get(0).action()).isEqualTo("LOGIN_FAILURE");
        assertThat(page.items().get(0).outcome()).isEqualTo("FAILURE");
        assertThat(page.items().get(0).actorHandle()).isNull();
    }

    @Test
    void blankFiltersMeanNoFilterAndTheFilterValuesAreChecked() {
        when(auditRepository.search(null, null, 21, 0)).thenReturn(List.of());

        assertThat(service.auditPage("", "  ", -4).page()).isZero();
        assertThat(service.auditPage(null, null, 0).items()).isEmpty();

        assertThat(thrown(() -> service.auditPage("DROP_TABLE", null, 0)).status().value()).isEqualTo(400);
        assertThat(thrown(() -> service.auditPage(null, "bad handle!", 0)).status().value()).isEqualTo(400);
        assertThat(thrown(() -> service.auditPage(null, "a".repeat(21), 0)).code()).isEqualTo("VALIDATION_FAILED");
    }
}
