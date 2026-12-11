package com.peerpay.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerpay.error.ApiExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * 401 from inside the filter chain, in the same problem JSON as everywhere else (Architecture 1.7).
 * A missing token, a forged token, an expired token and a wrong-issuer token ALL get this exact body:
 * the client must learn nothing about WHY, or it could probe the checks one by one (T17, T18).
 * Only the server log tells them apart (exception class name, never the token).
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(RestAuthenticationEntryPoint.class);

    private final ObjectMapper mapper;

    public RestAuthenticationEntryPoint(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        log.info("Responding 401 UNAUTHENTICATED ({})", exception.getClass().getSimpleName());
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        // Plain "Bearer": no error="invalid_token" hint that would say what was wrong with the token.
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), ApiExceptionHandler.buildProblem(
                HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication is required.", null));
    }
}
