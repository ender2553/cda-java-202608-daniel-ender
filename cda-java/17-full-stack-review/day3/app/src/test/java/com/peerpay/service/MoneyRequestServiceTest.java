package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.domain.MoneyRequest;
import com.peerpay.domain.RequestStatus;
import com.peerpay.domain.Role;
import com.peerpay.dto.MoneyRequestView;
import com.peerpay.dto.PageResponse;
import com.peerpay.error.ApiException;
import com.peerpay.repository.MoneyRequestRepository;
import com.peerpay.repository.UserRepository;
import java.math.BigDecimal;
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
class MoneyRequestServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");

    @Mock MoneyRequestRepository moneyRequestRepository;
    @Mock UserRepository userRepository;
    @Mock AuditService auditService;
    @InjectMocks MoneyRequestService service;

    private static AppUser user(long id, String handle, boolean frozen) {
        return new AppUser(id, handle, "F", "L", handle + "@example.test", Role.USER, frozen, NOW);
    }

    private static MoneyRequestView view(long id) {
        return new MoneyRequestView(id, "OUTGOING", "bob", new BigDecimal("20.00"), "lunch", "PENDING", NOW);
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
    void createInsertsAPendingRequestForTheTokenUserAndAudits() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice", false)));
        when(userRepository.findUserByHandle("bob")).thenReturn(Optional.of(user(2, "bob", false)));
        when(moneyRequestRepository.insert(1, 2, new BigDecimal("20.00"), "lunch"))
                .thenReturn(new MoneyRequest(9, 1, 2, new BigDecimal("20.00"), "lunch", RequestStatus.PENDING, NOW, NOW));
        when(moneyRequestRepository.findViewById(9, 1)).thenReturn(Optional.of(view(9)));

        assertThat(service.create(1, "bob", new BigDecimal("20"), "lunch")).isEqualTo(view(9));

        verify(auditService).success(AuditAction.REQUEST_CREATED, 1, "alice", "REQUEST", 9);
    }

    @Test
    void createRefusesAFrozenRequesterAnUnknownPayerYourselfAndAFrozenPayer() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice", true)));
        assertThat(thrown(() -> service.create(1, "bob", BigDecimal.TEN, null)).code()).isEqualTo("ACCOUNT_FROZEN");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice", false)));
        when(userRepository.findUserByHandle("nobody")).thenReturn(Optional.empty());
        assertThat(thrown(() -> service.create(1, "nobody", BigDecimal.TEN, null)).status().value()).isEqualTo(404);

        when(userRepository.findUserByHandle("alice")).thenReturn(Optional.of(user(1, "alice", false)));
        assertThat(thrown(() -> service.create(1, "alice", BigDecimal.TEN, null)).code()).isEqualTo("SELF_TRANSFER");

        when(userRepository.findUserByHandle("dave")).thenReturn(Optional.of(user(4, "dave", true)));
        assertThat(thrown(() -> service.create(1, "dave", BigDecimal.TEN, null)).code()).isEqualTo("RECIPIENT_FROZEN");

        verify(moneyRequestRepository, never()).insert(anyLong(), anyLong(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(auditService);
    }

    @Test
    void createForATokenUserThatNoLongerExistsIs401() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThat(thrown(() -> service.create(1, "bob", BigDecimal.TEN, null)).status().value()).isEqualTo(401);
    }

    @Test
    void declineByThePayerSucceedsAndAudits() {
        when(moneyRequestRepository.decline(9, 1)).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1, "alice", false)));
        when(moneyRequestRepository.findViewById(9, 1)).thenReturn(Optional.of(view(9)));

        assertThat(service.decline(1, 9)).isEqualTo(view(9));
        verify(auditService).success(AuditAction.REQUEST_DECLINED, 1, "alice", "REQUEST", 9);
    }

    @Test
    void declineWhenNotYoursIs404AndWhenAlreadyAnsweredIs409() {
        when(moneyRequestRepository.decline(9, 1)).thenReturn(false);
        when(moneyRequestRepository.existsForPayer(9, 1)).thenReturn(false);
        assertThat(thrown(() -> service.decline(1, 9)).status().value()).isEqualTo(404);

        when(moneyRequestRepository.existsForPayer(9, 1)).thenReturn(true);
        ApiException conflict = thrown(() -> service.decline(1, 9));
        assertThat(conflict.status().value()).isEqualTo(409);
        assertThat(conflict.code()).isEqualTo("REQUEST_NOT_PENDING");
        verifyNoInteractions(auditService);
    }

    @Test
    void cancelByTheRequesterSucceedsAndOthersGet404Or409() {
        when(moneyRequestRepository.cancel(9, 2)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2, "bob", false)));
        when(moneyRequestRepository.findViewById(9, 2)).thenReturn(Optional.of(view(9)));
        assertThat(service.cancel(2, 9)).isEqualTo(view(9));
        verify(auditService).success(AuditAction.REQUEST_CANCELLED, 2, "bob", "REQUEST", 9);

        when(moneyRequestRepository.cancel(9, 3)).thenReturn(false);
        when(moneyRequestRepository.existsForRequester(9, 3)).thenReturn(false);
        assertThat(thrown(() -> service.cancel(3, 9)).status().value()).isEqualTo(404);

        when(moneyRequestRepository.cancel(9, 5)).thenReturn(false);
        when(moneyRequestRepository.existsForRequester(9, 5)).thenReturn(true);
        assertThat(thrown(() -> service.cancel(5, 9)).code()).isEqualTo("REQUEST_NOT_PENDING");
    }

    @Test
    void listMapsTheBoxToFlagsClampsThePageAndReportsHasNext() {
        List<MoneyRequestView> rows = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            rows.add(view(i));
        }
        when(moneyRequestRepository.findPage(1, true, false, 21, 20)).thenReturn(rows);

        PageResponse<MoneyRequestView> page = service.list(1, "incoming", 1);

        assertThat(page.items()).hasSize(20);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.page()).isEqualTo(1);
    }

    @Test
    void listAcceptsAllAndOutgoingAndRejectsAnythingElse() {
        when(moneyRequestRepository.findPage(1, true, true, 21, 0)).thenReturn(List.of());
        when(moneyRequestRepository.findPage(1, false, true, 21, 0)).thenReturn(List.of());

        assertThat(service.list(1, "all", -5).page()).isZero();
        assertThat(service.list(1, "outgoing", 0).hasNext()).isFalse();
        ApiException bad = thrown(() -> service.list(1, "everyone", 0));
        assertThat(bad.status().value()).isEqualTo(400);
        assertThatThrownBy(() -> service.list(1, null, 0)).isInstanceOf(ApiException.class);
    }
}
