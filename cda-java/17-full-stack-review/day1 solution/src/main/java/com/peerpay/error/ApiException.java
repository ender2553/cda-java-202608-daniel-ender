package com.peerpay.error;

import org.springframework.http.HttpStatus;

/**
 * A failure we chose to report: HTTP status, stable machine code, and a safe sentence
 * for the client (Architecture 1.7). Never put internals in the message.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }
}
