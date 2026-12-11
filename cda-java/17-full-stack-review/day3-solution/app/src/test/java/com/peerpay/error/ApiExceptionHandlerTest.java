package com.peerpay.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/**
 * Pins the shape of the fallbacks the STARTER relies on. In the starter the live-coded handler
 * bodies are stubs that answer with exactly these two helpers (a generic 400 or a 501), so they
 * must always be clean: fixed text, a stable code, no internals.
 */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    private static ProblemDetail body(ResponseEntity<Object> response) {
        return (ProblemDetail) response.getBody();
    }

    @Test
    void notImplementedIsACleanProblemWithNoInternals() {
        ResponseEntity<Object> response = ApiExceptionHandler.notImplemented();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_IMPLEMENTED);
        ProblemDetail body = body(response);
        assertThat(body.getTitle()).isEqualTo("Not Implemented");
        assertThat(body.getDetail()).isEqualTo("This feature isn't built yet.");
        assertThat(body.getProperties()).containsEntry("code", "NOT_IMPLEMENTED").doesNotContainKey("errors");
    }

    @Test
    void anUnsupportedOperationAnswersWithTheSameProblemAndNeverItsMessage() {
        ResponseEntity<Object> response = handler.handleNotImplemented(new UnsupportedOperationException("TODO D1-L09"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_IMPLEMENTED);
        assertThat(body(response).getDetail()).doesNotContain("TODO");
    }

    @Test
    void theGeneric400FallbackHasACodeAndNoErrorsMap() {
        ResponseEntity<Object> response = ApiExceptionHandler.problem(
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "The request could not be read.", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(body(response).getProperties()).containsEntry("code", "VALIDATION_FAILED").doesNotContainKey("errors");
    }

    @Test
    void anErrorsMapIsIncludedWhenGiven() {
        ResponseEntity<Object> response = ApiExceptionHandler.problem(
                HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Please fix the highlighted fields.", Map.of("handle", "x"));

        assertThat(body(response).getProperties()).containsEntry("errors", Map.of("handle", "x"));
    }

    @Test
    void theCorrelationIdIsAddedWhenThereIsARequestId() {
        UUID id = UUID.randomUUID();
        MDC.put("correlationId", id.toString());

        ResponseEntity<Object> response = ApiExceptionHandler.notImplemented();

        assertThat(body(response).getProperties()).containsEntry("correlationId", id.toString());
    }

    @Test
    void aDuplicateAndAnUnexpectedErrorAreGenericWhateverTheCause() {
        ResponseEntity<Object> duplicate = handler.handleDuplicate(new DuplicateKeyException("ux_user_email_lower"));
        ResponseEntity<Object> unexpected = handler.handleUnexpected(new IllegalStateException("SELECT secret"));

        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(body(duplicate).getDetail()).isEqualTo("That handle or email is already registered.");
        assertThat(unexpected.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(body(unexpected).getDetail()).isEqualTo("Something went wrong on our side.").doesNotContain("SELECT");
    }

    @Test
    void anApiExceptionKeepsItsOwnStatusCodeAndMessage() {
        ResponseEntity<Object> response = handler.handleApiException(
                new ApiException(HttpStatus.CONFLICT, "CONFLICT", "That handle or email is already registered."));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(body(response).getProperties()).containsEntry("code", "CONFLICT");
    }

    @Test
    void aMethodSecurityRefusalIsA403NotA500() {
        ResponseEntity<Object> response = handler.handleAccessDenied(
                new org.springframework.security.access.AccessDeniedException("Access Denied"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(body(response).getProperties()).containsEntry("code", "FORBIDDEN");
        assertThat(body(response).getDetail()).isEqualTo("You don't have permission to do that.").doesNotContain("Denied");
    }
}
