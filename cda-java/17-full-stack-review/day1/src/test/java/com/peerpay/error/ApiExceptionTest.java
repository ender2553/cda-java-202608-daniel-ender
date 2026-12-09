package com.peerpay.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ApiExceptionTest {

    @Test
    void carriesStatusCodeAndSafeMessage() {
        ApiException ex = new ApiException(HttpStatus.CONFLICT, "CONFLICT", "Taken.");

        assertThat(ex.status()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(ex.code()).isEqualTo("CONFLICT");
        assertThat(ex.getMessage()).isEqualTo("Taken.");
    }
}
