package com.peerpay.error;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * One JSON error shape for the whole API (RFC 7807 ProblemDetail, Architecture 1.7).
 * The client only ever sees a fixed title, a safe sentence and a stable code.
 * Details (stack traces, SQL) go to the server log, never to the response (FR-09, T11).
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** An error we raised on purpose, with its own status, code and safe message. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApiException(ApiException ex) {
        return problem(ex.status(), ex.code(), ex.getMessage(), null);
    }

    /** Starter stubs throw this, so unfinished features answer 501 instead of crashing. */
    @ExceptionHandler(UnsupportedOperationException.class)
    public ResponseEntity<Object> handleNotImplemented(UnsupportedOperationException ex) {
        return notImplemented();
    }

    /** Bean Validation failed: report each field once, using our own message. Never echo the rejected value. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // TODO D1-L10: validation errors
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "The request could not be read.", null);
    }

    /** The unique index refused a duplicate: generic 409, same text whichever column collided (T12). */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Object> handleDuplicate(DuplicateKeyException ex) {
        // TODO D1-L11: duplicate key
        return notImplemented();
    }

    /** Anything unexpected: full detail to the log only, generic sentence to the client (T11). */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        // TODO D1-L12: catch-all 500 log line
        // (the log line is not written yet)
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Something went wrong on our side.", null);
    }

    /** Spring's own web errors (bad JSON, 404, 405, 415 ...) come through here: same shape, fixed text. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        log.info("Request rejected by the framework: {} ({})", status.value(), ex.getClass().getSimpleName());
        ProblemDetail problem = buildProblem(status, codeFor(status), detailFor(status), null);
        return ResponseEntity.status(status).headers(headers).body(problem);
    }

    /** What a not-yet-built feature answers (starter stubs): 501 with a safe sentence, never a crash. */
    static ResponseEntity<Object> notImplemented() {
        return problem(HttpStatus.NOT_IMPLEMENTED, "NOT_IMPLEMENTED", "This feature isn't built yet.", null);
    }

    private static String codeFor(HttpStatus status) {
        if (status == HttpStatus.BAD_REQUEST) {
            return "VALIDATION_FAILED";
        }
        if (status == HttpStatus.NOT_FOUND) {
            return "NOT_FOUND";
        }
        return status.is5xxServerError() ? "INTERNAL_ERROR" : "REQUEST_REJECTED";
    }

    private static String detailFor(HttpStatus status) {
        if (status == HttpStatus.BAD_REQUEST) {
            return "The request could not be read.";
        }
        if (status == HttpStatus.NOT_FOUND) {
            return "Not found.";
        }
        return status.is5xxServerError() ? "Something went wrong on our side." : "That kind of request isn't supported.";
    }

    /** Logs one line, then builds the one error shape (see buildProblem). */
    static ResponseEntity<Object> problem(HttpStatus status, String code, String detail,
                                          Map<String, String> errors) {
        log.info("Responding {} {}", status.value(), code);
        return ResponseEntity.status(status).body(buildProblem(status, code, detail, errors));
    }

    /** Builds the one error shape: status, title, detail, code, correlationId, optional errors. No logging. */
    private static ProblemDetail buildProblem(HttpStatus status, String code, String detail,
                                              Map<String, String> errors) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setTitle(status.getReasonPhrase());
        body.setProperty("code", code);
        UUID correlationId = CorrelationIdFilter.currentId();
        if (correlationId != null) {
            body.setProperty("correlationId", correlationId.toString());
        }
        if (errors != null) {
            body.setProperty("errors", errors);
        }
        return body;
    }
}
