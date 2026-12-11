package com.peerpay.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.peerpay.domain.IdempotencyRecord;
import com.peerpay.error.ApiException;
import com.peerpay.repository.IdempotencyRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    private static final UUID KEY = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String FP = IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("25.00"), "hi");

    @Mock IdempotencyRepository repository;
    @InjectMocks IdempotencyService service;

    @Test
    void aNewKeyIsOursAndNothingElseIsRead() {
        when(repository.tryInsert(7, KEY, "TRANSFER", FP)).thenReturn(true);

        assertThat(service.claim(7, KEY, "TRANSFER", FP)).isEqualTo(OptionalLong.empty());
    }

    @Test
    void aKnownKeyWithTheSameRequestIsAReplayOfTheOriginalTransaction() {
        when(repository.tryInsert(7, KEY, "TRANSFER", FP)).thenReturn(false);
        when(repository.find(7, KEY)).thenReturn(Optional.of(new IdempotencyRecord(7, KEY, "TRANSFER", FP, 42L)));

        assertThat(service.claim(7, KEY, "TRANSFER", FP)).hasValue(42L);
    }

    @Test
    void theSameKeyWithADifferentFingerprintIs409() {
        String other = IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("26.00"), "hi");
        when(repository.tryInsert(7, KEY, "TRANSFER", other)).thenReturn(false);
        when(repository.find(7, KEY)).thenReturn(Optional.of(new IdempotencyRecord(7, KEY, "TRANSFER", FP, 42L)));

        assertThatThrownBy(() -> service.claim(7, KEY, "TRANSFER", other)).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.status().value()).isEqualTo(409);
            assertThat(e.code()).isEqualTo("IDEMPOTENCY_KEY_REUSED");
        });
    }

    @Test
    void theSameKeyForAnotherOperationIs409() {
        when(repository.tryInsert(7, KEY, "TOPUP", FP)).thenReturn(false);
        when(repository.find(7, KEY)).thenReturn(Optional.of(new IdempotencyRecord(7, KEY, "TRANSFER", FP, 42L)));

        assertThatThrownBy(() -> service.claim(7, KEY, "TOPUP", FP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void aClaimWithoutATransactionOrThatVanishedIsAnInternalError() {
        when(repository.tryInsert(7, KEY, "TRANSFER", FP)).thenReturn(false);
        when(repository.find(7, KEY)).thenReturn(Optional.of(new IdempotencyRecord(7, KEY, "TRANSFER", FP, null)));
        assertThatThrownBy(() -> service.claim(7, KEY, "TRANSFER", FP)).isInstanceOf(IllegalStateException.class);

        UUID gone = UUID.randomUUID();
        when(repository.tryInsert(7, gone, "TRANSFER", FP)).thenReturn(false);
        when(repository.find(7, gone)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.claim(7, gone, "TRANSFER", FP)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void linkDelegatesToTheRepository() {
        service.link(7, KEY, 42);

        verify(repository).linkTransaction(7, KEY, 42);
    }

    @Test
    void theFingerprintIsStableAndSensitiveToEveryPart() {
        String base = IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("25.00"), "hi");

        assertThat(base).hasSize(64).matches("[0-9a-f]{64}");
        assertThat(IdempotencyService.fingerprint("TRANSFER", "BOB", new BigDecimal("25.00"), "hi")).isEqualTo(base); // handle: any case
        assertThat(IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("25.0"), "hi")).isEqualTo(base); // 2 decimals
        assertThat(IdempotencyService.fingerprint("TOPUP", "bob", new BigDecimal("25.00"), "hi")).isNotEqualTo(base);
        assertThat(IdempotencyService.fingerprint("TRANSFER", "carol", new BigDecimal("25.00"), "hi")).isNotEqualTo(base);
        assertThat(IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("25.01"), "hi")).isNotEqualTo(base);
        assertThat(IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("25.00"), "ho")).isNotEqualTo(base);
        assertThat(IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("25.00"), null))
                .isEqualTo(IdempotencyService.fingerprint("TRANSFER", "bob", new BigDecimal("25.00"), ""));
        assertThat(IdempotencyService.fingerprint("ACCEPT", "9", null, null)).hasSize(64);
    }
}
