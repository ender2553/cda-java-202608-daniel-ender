package com.peerpay.error;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Where the servlet container sends errors that never reached a controller (a 404 for an unmapped path,
 * a failure inside a filter, a bad request line). Without this, Spring Boot's default /error would answer
 * with its own JSON ({timestamp, status, error, path}), a second error shape (Architecture 1.7).
 * Only the STATUS is read from the request. The exception and its message are never read, so nothing
 * internal can leak (T11).
 */
@RestController
public class ProblemErrorController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<ProblemDetail> error(HttpServletRequest request, HttpServletResponse response) {
        Object attribute = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        // Someone asked for /error directly: there is no error to report, so it is simply "not found".
        HttpStatus status = attribute instanceof Integer code && HttpStatus.resolve(code) != null
                ? HttpStatus.resolve(code) : HttpStatus.NOT_FOUND;
        ProblemDetail body = ApiExceptionHandler.buildProblem(status, ApiExceptionHandler.codeFor(status),
                ApiExceptionHandler.detailFor(status), null);
        // The correlation id lives in a thread-local that is already cleared on an error dispatch, but the
        // response header was set earlier in the same request, so read it back from there.
        String correlationId = response.getHeader(CorrelationIdFilter.HEADER);
        if (body.getProperties() == null || !body.getProperties().containsKey("correlationId")) {
            if (correlationId != null) {
                body.setProperty("correlationId", correlationId);
            }
        }
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body);
    }
}
